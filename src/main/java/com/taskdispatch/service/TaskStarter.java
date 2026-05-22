package com.taskdispatch.service;

import com.taskdispatch.entity.Camera;
import com.taskdispatch.entity.TaskConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.*;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * 任务启动器服务
 * 对应 Python 的 task_starter
 * 
 * 负责启动任务进程、分配端口、生成配置文件等
 */
@Slf4j
@Service
public class TaskStarter {

    // 配置常量
    public static final String PROGRAM_PATH = "/data/video_ar_app";
    public static final String SERVICE_IP = "192.168.1.221";
    public static final String TEMP_MODEL_MARKER = "-tasktmp-";
    public static final int PORT_RANGE_START = 30000;
    public static final int PORT_RANGE_END = 40000;
    public static final String TASK_CONTAINER_IMAGE = "task_condition_docker";
    public static final String CONTAINER_MOUNT_DIR = "/home/marblech";

    @Autowired
    private DockerHelper dockerHelper;

    @Autowired
    private PortHelper portHelper;

    @Autowired
    private IniFileHelper iniFileHelper;

    /**
     * 获取INI文件路径
     */
    public String getIniFilePath(String name) {
        String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        String safeName = name.replaceAll("[^a-zA-Z0-9._-]", "_").substring(0, Math.min(50, name.length()));
        return PROGRAM_PATH + "/" + safeName + "-" + ts + ".ini";
    }

    /**
     * 删除任务相关文件（INI / 模型等），兼容控制器调用
     */
    public void deleteTaskFiles(TaskConfig task) {
        try {
            if (task == null) return;
            if (task.getIniFile() != null) {
                try { Files.deleteIfExists(Paths.get(task.getIniFile())); } catch (Exception ignored) {}
            }
            if (task.getYoloFile() != null) {
                try { Files.deleteIfExists(Paths.get(task.getYoloFile())); } catch (Exception ignored) {}
            }
            if (task.getResnetFile() != null) {
                try { Files.deleteIfExists(Paths.get(task.getResnetFile())); } catch (Exception ignored) {}
            }
        } catch (Exception e) {
            log.warn("删除任务文件时发生错误", e);
        }
    }

    /**
     * 获取ONNX模型文件路径（生成唯一文件名）
     */
    public String[] getOnnxFilePath(String name) {
        String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        String uniqueSuffix = String.valueOf(System.nanoTime()).substring(6);
        String safeName = name.replaceAll("[^a-zA-Z0-9._-]", "_").substring(0, Math.min(50, name.length()));
        String fileName = safeName + TEMP_MODEL_MARKER + ts + "-" + uniqueSuffix + ".om";
        String fullPath = PROGRAM_PATH + "/models/" + fileName;
        return new String[]{fileName, fullPath};
    }

    /**
     * 检查是否为临时管理的模型文件
     */
    public boolean isManagedTempModelFile(String path) {
        String fileName = Paths.get(path).getFileName().toString();
        return fileName.endsWith(".om") && fileName.contains(TEMP_MODEL_MARKER);
    }

    /**
     * 获取可用端口
     */
    public int getPort() {
        return getPortNear(null);
    }

    /**
     * 获取附近的可用端口
     */
    public int getPortNear(Integer preferredPort) {
        Set<Integer> dockerReservedPorts = portHelper.getDockerPublishedHostPorts();
        
        int startPort = (preferredPort != null) ? preferredPort : PORT_RANGE_START;
        
        // 从首选端口开始迭代
        for (int offset = 0; offset < PORT_RANGE_END - PORT_RANGE_START; offset++) {
            // 正向搜索
            int port = PORT_RANGE_START + offset;
            if (port >= PORT_RANGE_END) break;
            
            int eventPort = port + 1;
            if (eventPort > PORT_RANGE_END) continue;
            
            if (portHelper.isHostPortAvailable(port, dockerReservedPorts) &&
                portHelper.isHostPortAvailable(eventPort, dockerReservedPorts)) {
                return port;
            }
            
            // 反向搜索（如果指定了首选端口）
            if (preferredPort != null) {
                int backPort = PORT_RANGE_END - 1 - offset;
                if (backPort < PORT_RANGE_START) break;
                
                int backEventPort = backPort + 1;
                if (backEventPort > PORT_RANGE_END) continue;
                
                if (portHelper.isHostPortAvailable(backPort, dockerReservedPorts) &&
                    portHelper.isHostPortAvailable(backEventPort, dockerReservedPorts)) {
                    return backPort;
                }
            }
        }
        
        throw new RuntimeException("no available consecutive ports found in range " + PORT_RANGE_START + "-" + PORT_RANGE_END);
    }

    /**
     * 分配可用的端口给任务
     */
    public void assignAvailablePorts(TaskConfig task, Integer preferredPort) {
        Set<Integer> dockerReservedPorts = portHelper.getDockerPublishedHostPorts();
        
        Integer desiredPort = preferredPort != null ? preferredPort : task.getPort();
        Integer desiredEventPort = task.getEventPort();
        
        // 如果指定了port但未指定event_port，则event_port = port + 1
        if (desiredPort != null && desiredEventPort == null) {
            desiredEventPort = desiredPort + 1;
        }
        
        if (desiredPort != null && desiredEventPort != null) {
            boolean portOk = portHelper.isHostPortAvailable(desiredPort, dockerReservedPorts);
            boolean eventPortOk = portHelper.isHostPortAvailable(desiredEventPort, dockerReservedPorts);
            
            if (portOk && eventPortOk) {
                task.setPort(desiredPort);
                task.setEventPort(desiredEventPort);
                return;
            }
            
            log.warn("请求的端口 {}/{} 不可用，选择新的可用端口对", desiredPort, desiredEventPort);
        }
        
        // 寻找新的可用端口
        int newPort = getPortNear(desiredPort);
        task.setPort(newPort);
        task.setEventPort(newPort + 1);
    }

    // 兼容旧控制器：提供无端口参数的重载方法
    public TaskConfig startTaskProcess(TaskConfig task) throws Exception {
        return startTaskProcess(task, null);
    }

    /**
     * 分配可用的UDP端口给任务
     */
    public void assignAvailableUdpPort(TaskConfig task, Integer preferredUdpPort) {
        Set<Integer> dockerReservedPorts = portHelper.getDockerPublishedHostPorts();
        
        if (preferredUdpPort != null) {
            // 优先使用指定的UDP端口
            if (portHelper.isHostUdpPortAvailable(preferredUdpPort, dockerReservedPorts)) {
                task.setUdpPort(preferredUdpPort);
                return;
            }
            log.warn("请求的UDP端口 {} 不可用，选择新的可用UDP端口", preferredUdpPort);
        }
        
        // 从PORT_RANGE_START开始寻找可用的UDP端口
        for (int udpPort = PORT_RANGE_START; udpPort < PORT_RANGE_END; udpPort++) {
            if (portHelper.isHostUdpPortAvailable(udpPort, dockerReservedPorts)) {
                task.setUdpPort(udpPort);
                return;
            }
        }
        
        throw new RuntimeException("no available UDP port found in range " + PORT_RANGE_START + "-" + PORT_RANGE_END);
    }

    /**
     * 启动任务进程
     */
    public TaskConfig startTaskProcess(TaskConfig task, Integer port) throws Exception {
        try {
            // 分配TCP端口
            assignAvailablePorts(task, port);
            int tcpPort = task.getPort();
            
            // 分配UDP端口
            assignAvailableUdpPort(task, null);
            int udpPort = task.getUdpPort();
            
            log.info("为任务 {} 分配UDP端口: {}", task.getTaskName(), udpPort);
            log.info("为任务 {} 分配TCP端口: {}", task.getTaskName(), tcpPort);
            
            // 生成INI文件路径
            String iniFullPath = getIniFilePath("config");
            
            // 确保INI文件存在
            Files.createDirectories(Paths.get(iniFullPath).getParent());
            
            // 复制模型文件
            String onnxFileName;
            String onnxFullPath;
            
            if ("testtesttest".equals(task.getCam1Password())) {
                // 使用ship模型
                onnxFileName = "yolov4_ship.om";
            } else {
                // 使用person模型
                onnxFileName = "yolov4_person.om";
            }
            
            String[] onnxPaths = getOnnxFilePath(onnxFileName.replace(".om", ""));
            onnxFileName = onnxPaths[0];
            onnxFullPath = onnxPaths[1];
            
            // 复制ONNX模型文件
            Path srcOnnx = Paths.get(PROGRAM_PATH + "/models/" + onnxFileName);
            Path dstOnnx = Paths.get(onnxFullPath);
            Files.createDirectories(dstOnnx.getParent());
            if (Files.exists(srcOnnx)) {
                Files.copy(srcOnnx, dstOnnx, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
            
            // 生成并写入INI配置文件
            generateTaskIniFile(iniFullPath, task, tcpPort, udpPort, onnxFileName);
            
            // 构建命令
            String binaryPath = PROGRAM_PATH + "/mery_endec_push";
            String containerLogDir = "/data/webapi/logs";
            String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
            String containerLogFile = containerLogDir + "/" + task.getTaskName() + "_" + ts + ".log";
            
            // 构建Docker命令
            List<String> cmdParts = new ArrayList<>();
            cmdParts.add("sh");
            cmdParts.add("-c");
            
            String envCmd = "export LD_LIBRARY_PATH=/data/ffmpeg_517_install/lib:/data/hksdk_arm/lib:/data/video_ar_app/libs:/data/video_ar_app:$LD_LIBRARY_PATH && " +
                           "exec " + binaryPath + " " +
                           "--conf " + iniFullPath + " " +
                           ">> " + containerLogFile + " 2>&1";
            
            cmdParts.add(envCmd);
            
            // 构建TCP端口映射
            Map<String, String> portMappings = new HashMap<>();
            portMappings.put(String.valueOf(tcpPort), String.valueOf(tcpPort));
            portMappings.put(String.valueOf(task.getEventPort()), String.valueOf(task.getEventPort()));
            
            // 构建UDP端口映射
            Map<String, String> udpPortMappings = new HashMap<>();
            udpPortMappings.put(String.valueOf(udpPort), String.valueOf(udpPort));
            
            // 构建卷映射
            Map<String, Map<String, String>> volumes = new HashMap<>();
            volumes.put(CONTAINER_MOUNT_DIR, Map.of("bind", "/data", "mode", "rw"));
            
            // 创建Docker容器配置
            DockerHelper.ContainerConfig dockerConfig = new DockerHelper.ContainerConfig();
            dockerConfig.setImage(TASK_CONTAINER_IMAGE);
            dockerConfig.setName(task.getTaskName());
            dockerConfig.setCommand(cmdParts);
            dockerConfig.setDetach(true);
            dockerConfig.setRemove(false);
            dockerConfig.setPorts(portMappings);
            dockerConfig.setUdpPorts(udpPortMappings);
            dockerConfig.setVolumes(volumes);
            dockerConfig.setTty(true);
            dockerConfig.setInteractive(true);
            dockerConfig.setPrivileged(true);
            dockerConfig.setVerifyRunning(true);
            dockerConfig.setStartupTimeout(5.0f);
            
            // 启动Docker容器
            DockerHelper.ContainerInfo container = dockerHelper.dockerRun(dockerConfig);
            
            // 获取容器ID作为PID
            String pid = container.getId();
            
            // 更新任务信息
            task.setPid(pid);
            task.setYoloFile(dstOnnx.toString());
            task.setIniFile(iniFullPath);
            task.setPort(tcpPort);
            task.setUrl("ws://" + SERVICE_IP + ":" + tcpPort + "/" + task.getCam1Id() + "/ar.live.flv");
            
            log.info("任务 {} 启动成功，容器ID: {}", task.getTaskName(), pid);
            
            return task;
            
        } catch (Exception e) {
            throw new Exception("create task fail: " + e.getMessage(), e);
        }
    }

    /**
     * 生成任务INI配置文件
     */
    private void generateTaskIniFile(String iniFullPath, TaskConfig task, int tcpPort, int udpPort, String onnxFileName) throws IOException {
        // 构建RTSP流地址
        String cam1StreamUrl;
        if ("testtesttest".equals(task.getCam1Password())) {
            cam1StreamUrl = "rtsp://" + task.getCam1Ip();
        } else {
            cam1StreamUrl = "rtsp://" + task.getCam1Username() + ":" + task.getCam1Password() + "@" + task.getCam1Ip() + "/h264/ch1/sub/av_stream";
        }
        
        // 创建INI文件内容
        StringBuilder iniContent = new StringBuilder();
        
        // [SystemSettings]
        iniContent.append("[SystemSettings]\n");
        iniContent.append("taskId=").append(task.getCam1Id()).append("\n");
        iniContent.append("event_port=").append(task.getEventPort()).append("\n");
        iniContent.append("port=").append(tcpPort).append("\n");
        iniContent.append("groupid=ar_").append(task.getCam1Id()).append("\n\n");
        
        // [ModelSettings]
        iniContent.append("[ModelSettings]\n");
        iniContent.append("weight_file=models/").append(onnxFileName).append("\n");
        iniContent.append("model_path=libs/libowf_detect_ship_alg.so\n");
        iniContent.append("name_file=labels/label_ship.txt\n");
        iniContent.append("cfg_file=cfg.txt\n\n");
        
        // [GPUS]
        iniContent.append("[GPUS]\n");
        iniContent.append("gpu_id=0\n\n");
        
        // [MOTSettings]
        iniContent.append("[MOTSettings]\n");
        iniContent.append("library_path=libowf_deepsort_multi_track.so\n");
        iniContent.append("weight_file=/data/video_ar_app/models/resnet50.om\n\n");
        
        // [ScanCam]
        iniContent.append("[ScanCam]\n");
        iniContent.append("rtsp_url=").append(cam1StreamUrl).append("\n");
        iniContent.append("ip=").append(task.getCam1Ip()).append("\n");
        iniContent.append("username=").append(task.getCam1Username()).append("\n");
        iniContent.append("password=").append(task.getCam1Password()).append("\n");
        iniContent.append("realip=").append(task.getCam1Ip()).append("\n");
        iniContent.append("realusername=").append(task.getCam1Username()).append("\n");
        iniContent.append("realpwd=").append(task.getCam1Password()).append("\n");
        iniContent.append("id=").append(task.getCam1Id()).append("\n");
        
        // 写入INI文件
        Files.writeString(Paths.get(iniFullPath), iniContent.toString());
        
        log.info("INI配置文件已生成: {}", iniFullPath);
    }

    /**
     * 停止任务
     */
    public void stopTask(String taskName) {
        log.info("停止任务: {}", taskName);
        
        try {
            // 停止并移除Docker容器
            dockerHelper.stopContainer(taskName, 5, true);
            
            // 清理临时文件
            cleanupTaskFiles(taskName);
            
            log.info("任务 {} 已停止", taskName);
        } catch (Exception e) {
            log.error("停止任务失败: {}", taskName, e);
        }
    }

    /**
     * 清理任务相关文件
     */
    private void cleanupTaskFiles(String taskName) {
        try {
            // 清理INI文件
            String iniPattern = PROGRAM_PATH + "/" + taskName.replaceAll("[^a-zA-Z0-9._-]", "_") + "-*.ini";
            
            // 清理临时模型文件
            Path modelsDir = Paths.get(PROGRAM_PATH + "/models");
            if (Files.exists(modelsDir)) {
                Files.list(modelsDir)
                    .filter(p -> p.getFileName().toString().contains(TEMP_MODEL_MARKER))
                    .forEach(p -> {
                        try {
                            Files.deleteIfExists(p);
                        } catch (IOException e) {
                            log.error("删除临时文件失败: {}", p, e);
                        }
                    });
            }
            
            // 清理日志文件
            Path logDir = Paths.get("/data/webapi/logs");
            if (Files.exists(logDir)) {
                Files.list(logDir)
                    .filter(p -> p.getFileName().toString().startsWith(taskName))
                    .forEach(p -> {
                        try {
                            Files.deleteIfExists(p);
                        } catch (IOException e) {
                            log.error("删除日志文件失败: {}", p, e);
                        }
                    });
            }
        } catch (IOException e) {
            log.error("清理任务文件失败", e);
        }
    }

    /**
     * 获取任务状态
     */
    public Map<String, Object> getTaskStatus(String taskName) {
        Map<String, Object> status = new HashMap<>();
        status.put("taskName", taskName);
        
        boolean isRunning = dockerHelper.isContainerRunning(taskName);
        status.put("running", isRunning);
        
        if (isRunning) {
            DockerHelper.ContainerInfo container = dockerHelper.getContainerDetail(taskName);
            if (container != null) {
                status.put("containerId", container.getId());
                status.put("status", container.getStatus());
                status.put("image", container.getImage());
            }
        }
        
        return status;
    }

    /**
     * 列出所有任务
     */
    public List<Map<String, Object>> listTasks() {
        List<Map<String, Object>> tasks = new ArrayList<>();
        
        List<DockerHelper.ContainerInfo> containers = dockerHelper.listContainers(true);
        
        for (DockerHelper.ContainerInfo container : containers) {
            // 过滤出任务容器
            if (TASK_CONTAINER_IMAGE.equals(container.getImage()) || 
                (container.getImage() != null && container.getImage().contains(TASK_CONTAINER_IMAGE))) {
                Map<String, Object> taskInfo = new HashMap<>();
                taskInfo.put("name", container.getName());
                taskInfo.put("id", container.getId());
                taskInfo.put("status", container.getStatus());
                taskInfo.put("image", container.getImage());
                tasks.add(taskInfo);
            }
        }
        
        return tasks;
    }
}