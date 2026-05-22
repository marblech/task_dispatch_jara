package com.taskdispatch.service;

import com.taskdispatch.entity.TaskConfig;
import com.taskdispatch.repository.TaskConfigRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.FileAlreadyExistsException;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Stream;

/**
 * 任务清理守护进程
 * 对应 Python 的 cleanup_daemon
 * 
 * 负责：
 * 1. 清理孤立的Docker容器（不在TaskConfig.pid中记录的容器）
 * 2. 清理孤立的任务文件（ini、om模型文件等）
 */
@Slf4j
@Service
public class TaskCleanupDaemon {

    @Autowired
    private TaskConfigRepository taskConfigRepository;

    @Autowired
    private DockerHelper dockerHelper;

    @Autowired
    private TaskStarter taskStarter;

    // 排除的容器名称
    private static final Set<String> EXCLUDED_CONTAINER_NAMES = Set.of("task_condition_docker");
    
    // 目标任务容器镜像
    private static final String TARGET_CONTAINER_IMAGE = "task_condition_docker";
    
    // 扫描目录
    private static final String[] SCAN_DIRS = {
        "/data/video_ar_app",
        "/data/video_ar_app/models"
    };

    // 守护进程运行状态
    private final AtomicBoolean running = new AtomicBoolean(false);
    
    // 清理线程
    private Thread cleanupThread;

    /**
     * 启动清理守护进程
     */
    @PostConstruct
    public void startDaemon() {
        if (running.compareAndSet(false, true)) {
            cleanupThread = new Thread(this::cleanupLoop, "task-cleanup-daemon");
            cleanupThread.setDaemon(true);
            cleanupThread.start();
            log.info("任务清理守护进程已启动");
        }
    }

    /**
     * 停止清理守护进程
     */
    public void stopDaemon() {
        if (running.compareAndSet(true, false)) {
            log.info("任务清理守护进程已停止");
        }
    }

    /**
     * 清理循环
     */
    private void cleanupLoop() {
        while (running.get()) {
            try {
                // 先清理孤立文件
                scanAndCleanupOnce();
                
                // 再清理孤立容器
                try {
                    cleanupOrphanContainersOnce();
                } catch (Exception e) {
                    log.warn("清理孤立容器失败", e);
                }
                
                // 等待60秒
                for (int i = 0; i < 600 && running.get(); i++) {
                    Thread.sleep(100);
                }
            } catch (Exception e) {
                log.warn("清理循环异常", e);
            }
        }
    }

    /**
     * 获取当前活跃的任务容器ID
     */
    private Set<String> getActiveTaskContainerIds() {
        Set<String> ids = new HashSet<>();
        
        try {
            java.util.List<TaskConfig> tasks = taskConfigRepository.findAll();
            for (TaskConfig task : tasks) {
                if (task.getPid() != null && !task.getPid().trim().isEmpty()) {
                    ids.add(task.getPid().trim());
                }
            }
        } catch (Exception e) {
            log.warn("获取活跃任务容器ID失败", e);
        }
        
        return ids;
    }

    /**
     * 检查是否为任务容器
     */
    private boolean isTargetTaskContainer(DockerHelper.ContainerInfo container) {
        if (container == null) {
            return false;
        }
        
        String name = container.getName();
        if (name != null && EXCLUDED_CONTAINER_NAMES.contains(name)) {
            return false;
        }
        
        String image = container.getImage();
        return TARGET_CONTAINER_IMAGE.equals(image);
    }

    /**
     * 清理孤立容器
     */
    public int cleanupOrphanContainersOnce() {
        int stopped = 0;
        
        try {
            Set<String> activeContainerIds = getActiveTaskContainerIds();
            java.util.List<DockerHelper.ContainerInfo> containers = dockerHelper.listContainers(true);
            
            for (DockerHelper.ContainerInfo container : containers) {
                try {
                    String containerId = container.getId();
                    if (containerId == null || containerId.isEmpty()) {
                        continue;
                    }
                    
                    if (!isTargetTaskContainer(container)) {
                        continue;
                    }
                    
                    if (activeContainerIds.contains(containerId)) {
                        continue;
                    }
                    
                    // 停止并移除孤立容器
                    dockerHelper.stopContainer(containerId, 5, true);
                    stopped++;
                    log.info("已清理孤立容器: {}", containerId);
                } catch (Exception e) {
                    log.warn("处理容器失败: {}", container.getId(), e);
                }
            }
        } catch (Exception e) {
            log.warn("清理孤立容器失败", e);
        }
        
        return stopped;
    }

    /**
     * 扫描并清理文件
     */
    public void scanAndCleanupOnce() {
        Set<Path> knownPaths = collectKnownPaths();
        
        for (String scanDir : SCAN_DIRS) {
            Path basePath = Paths.get(scanDir);
            if (!Files.exists(basePath) || !Files.isDirectory(basePath)) {
                continue;
            }
            
            try (Stream<Path> paths = Files.walk(basePath)) {
                paths.filter(Files::isRegularFile)
                     .forEach(file -> {
                         try {
                             processFile(file, knownPaths);
                         } catch (Exception e) {
                             // 忽略单个文件的处理错误
                         }
                     });
            } catch (Exception e) {
                log.warn("扫描目录失败: {}", scanDir, e);
            }
        }
    }

    /**
     * 处理单个文件
     */
    private void processFile(Path filePath, Set<Path> knownPaths) throws Exception {
        if (knownPaths.contains(filePath)) {
            return;
        }
        
        String fileName = filePath.getFileName().toString();
        String lowerName = fileName.toLowerCase();
        
        // 处理.ini文件
        if (lowerName.endsWith(".ini")) {
            // 删除.ini文件
            deleteFileSafely(filePath);
            return;
        }
        
        // 处理.om模型文件
        if (lowerName.endsWith(".om")) {
            // 只删除临时管理的模型文件
            if (isManagedTempModelFile(filePath)) {
                deleteFileSafely(filePath);
            }
            return;
        }
        
        // 其他类型文件跳过
    }

    /**
     * 检查是否为临时管理的模型文件
     */
    public boolean isManagedTempModelFile(Path path) {
        String fileName = path.getFileName().toString();
        return fileName.endsWith(".om") && fileName.contains(TaskStarter.TEMP_MODEL_MARKER);
    }

    /**
     * 安全删除文件
     */
    private void deleteFileSafely(Path filePath) {
        try {
            Files.deleteIfExists(filePath);
            log.info("已删除文件: {}", filePath);
        } catch (FileAlreadyExistsException e) {
            // 忽略目录
        } catch (Exception e) {
            log.warn("删除文件失败: {}", filePath, e);
        }
    }

    /**
     * 收集已知路径
     */
    private Set<Path> collectKnownPaths() {
        Set<Path> known = new HashSet<>();
        
        try {
            java.util.List<TaskConfig> tasks = taskConfigRepository.findAll();
            for (TaskConfig task : tasks) {
                // 收集ini_file
                if (task.getIniFile() != null && !task.getIniFile().trim().isEmpty()) {
                    Path p = normalizePath(task.getIniFile());
                    if (p != null) {
                        known.add(p);
                    }
                }
                
                // 收集yolo_file
                if (task.getYoloFile() != null && !task.getYoloFile().trim().isEmpty()) {
                    Path p = normalizePath(task.getYoloFile());
                    if (p != null) {
                        known.add(p);
                    }
                }
                
                // 收集resnet_file
                if (task.getResnetFile() != null && !task.getResnetFile().trim().isEmpty()) {
                    Path p = normalizePath(task.getResnetFile());
                    if (p != null) {
                        known.add(p);
                    }
                }
            }
        } catch (Exception e) {
            log.warn("收集已知路径失败", e);
        }
        
        return known;
    }

    /**
     * 标准化路径
     */
    private Path normalizePath(String pathStr) {
        if (pathStr == null || pathStr.trim().isEmpty()) {
            return null;
        }
        
        try {
            return Paths.get(pathStr.trim()).normalize();
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 定时清理方法（可通过调度器调用）
     */
    @Scheduled(fixedDelay = 60000)  // 每60秒执行一次
    public void scheduledCleanup() {
        if (!running.get()) {
            return;
        }
        
        try {
            scanAndCleanupOnce();
            cleanupOrphanContainersOnce();
        } catch (Exception e) {
            log.warn("定时清理失败", e);
        }
    }
}