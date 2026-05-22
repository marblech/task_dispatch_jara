package com.taskdispatch.controller;

import com.taskdispatch.entity.TaskConfig;
import com.taskdispatch.entity.TaskReturn;
import com.taskdispatch.repository.TaskConfigRepository;
import com.taskdispatch.service.*;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.UUID;

/**
 * 任务控制器
 * 对应 Python 的 process_controller
 * 
 * 提供任务启动、停止、重启等API
 */
@Slf4j
@RestController
@RequestMapping("/api/task")
public class TaskController {

    @Autowired
    private TaskConfigRepository taskConfigRepository;

    @Autowired
    private PortHelper portHelper;

    @Autowired
    private TaskStarter taskStarter;

    @Autowired
    private TaskCleanupDaemon cleanupDaemon;

    @Autowired
    private DockerHelper dockerHelper;

    /**
     * 启动任务
     * POST /api/task/start
     */
    @PostMapping("/start")
    public ResponseEntity<TaskResponse> startTask(@RequestBody TaskRequest request) {
        try {
            log.info("收到启动任务请求: {}", request);
            
            // 检查任务是否已存在
            TaskConfig existingTask = taskConfigRepository.findByCam1Id(request.getCamId()).orElse(null);
            
            TaskConfig task = new TaskConfig();
            task.setTaskname(request.getCamId());
            task.setCam1Id(request.getCamId());
            task.setCam1Ip(request.getCamIp());
            task.setCam1Password(request.getCamPassword());
            task.setCam1Username(request.getCamAccount());
            task.setUrl(request.getArStreamUrl());
            task.setId(UUID.randomUUID().toString());
            
            if (existingTask != null) {
                // 任务已存在，执行修改操作 (action=2)
                log.info("任务已存在，执行修改操作");
                task.setAction(2);
                task.setCam1Id(existingTask.getCam1Id());
                task.setPid(existingTask.getPid());
                task.setUrl(existingTask.getUrl());
                task.setPort(existingTask.getPort());
                task.setEventPort(existingTask.getEventPort());
                
                // 停止旧容器
                if (existingTask.getPid() != null) {
                    dockerHelper.stopContainer(existingTask.getPid(), 5, true);
                }
                
                // 分配新端口
                task.setPort(portHelper.getAvailablePort());
                task.setEventPort(task.getPort() + 1);
                
                // 启动新任务
                task = taskStarter.startTaskProcess(task);
                task.setRegionStr("[]");
                task.setCamerasStr("[]");
                task.setStatus(1);
                
                taskConfigRepository.save(task);
            } else {
                // 新任务 (action=1)
                log.info("创建新任务");
                task.setAction(1);
                task.setPort(portHelper.getAvailablePort());
                task.setEventPort(task.getPort() + 1);
                
                // 启动任务
                task = taskStarter.startTaskProcess(task);
                task.setRegionStr("[]");
                task.setCamerasStr("[]");
                task.setStatus(1);
                
                taskConfigRepository.save(task);
            }
            
            // 构建返回结果
            TaskReturn taskReturn = new TaskReturn();
            taskReturn.setCamId(task.getCam1Id());
            taskReturn.setPid(task.getPid());
            taskReturn.setStreamUrl(task.getUrl());
            taskReturn.setStreamPort(task.getPort());
            taskReturn.setEventPort(task.getEventPort());
            
            TaskResponse response = new TaskResponse(200, "启动成功", taskReturn);
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            log.error("启动任务失败", e);
            TaskResponse response = new TaskResponse(400, e.getMessage(), null);
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * 停止任务
     * POST /api/task/stop
     */
    @PostMapping("/stop")
    public ResponseEntity<TaskResponse> stopTask(@RequestBody TaskRequest request) {
        try {
            log.info("收到停止任务请求: {}", request);
            
            TaskConfig task = taskConfigRepository.findByCam1Id(request.getCamId()).orElse(null);
            
            if (task == null) {
                TaskResponse response = new TaskResponse(404, "任务不存在", null);
                return ResponseEntity.status(404).body(response);
            }
            
            // 停止并删除任务
            stopAndDeleteTask(task.getId());
            
            TaskReturn taskReturn = new TaskReturn();
            taskReturn.setCamId(task.getCam1Id());
            taskReturn.setPid(task.getPid());
            taskReturn.setStreamUrl(task.getUrl());
            taskReturn.setStreamPort(task.getPort());
            taskReturn.setEventPort(task.getEventPort());
            
            TaskResponse response = new TaskResponse(200, "停止成功", taskReturn);
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            log.error("停止任务失败", e);
            TaskResponse response = new TaskResponse(400, e.getMessage(), null);
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * 重启任务
     * POST /api/task/restart/{taskId}
     */
    @PostMapping("/restart/{taskId}")
    public ResponseEntity<TaskResponse> restartTask(@PathVariable String taskId) {
        try {
            log.info("收到重启任务请求: {}", taskId);
            
            TaskConfig task = taskConfigRepository.findById(taskId).orElse(null);
            
            if (task == null) {
                TaskResponse response = new TaskResponse(404, "任务不存在", null);
                return ResponseEntity.status(404).body(response);
            }
            
            // 停止旧进程
            if (task.getPid() != null) {
                try {
                    dockerHelper.stopContainer(task.getPid(), 5, true);
                } catch (Exception e) {
                    log.warn("停止旧进程失败", e);
                }
            }
            
            // 删除任务文件
            taskStarter.deleteTaskFiles(task);
            
            // 删除旧任务
            taskConfigRepository.delete(task);
            
            // 创建新任务并启动
            TaskConfig newTask = restartTaskFromRecord(task);
            
            TaskReturn taskReturn = new TaskReturn();
            taskReturn.setCamId(newTask.getCam1Id());
            taskReturn.setPid(newTask.getPid());
            taskReturn.setStreamUrl(newTask.getUrl());
            taskReturn.setStreamPort(newTask.getPort());
            taskReturn.setEventPort(newTask.getEventPort());
            
            TaskResponse response = new TaskResponse(200, "重启成功", taskReturn);
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            log.error("重启任务失败", e);
            TaskResponse response = new TaskResponse(400, e.getMessage(), null);
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * 删除任务（停止并删除）
     * POST /api/task/delete/{taskId}
     */
    @PostMapping("/delete/{taskId}")
    public ResponseEntity<TaskResponse> deleteTask(@PathVariable String taskId) {
        try {
            log.info("收到删除任务请求: {}", taskId);
            
            TaskConfig task = taskConfigRepository.findById(taskId).orElse(null);
            
            if (task == null) {
                TaskResponse response = new TaskResponse(404, "任务不存在", null);
                return ResponseEntity.status(404).body(response);
            }
            
            stopAndDeleteTask(taskId);
            
            TaskResponse response = new TaskResponse(200, "删除成功", null);
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            log.error("删除任务失败", e);
            TaskResponse response = new TaskResponse(400, e.getMessage(), null);
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * 获取任务列表
     * GET /api/task/list
     */
    @GetMapping("/list")
    public ResponseEntity<TaskListResponse> listTasks() {
        try {
            java.util.List<TaskConfig> tasks = taskConfigRepository.findAll();
            
            TaskListResponse response = new TaskListResponse();
            response.setCode(200);
            response.setResult(true);
            response.setData(tasks);
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("获取任务列表失败", e);
            TaskListResponse response = new TaskListResponse();
            response.setCode(400);
            response.setResult(false);
            response.setData(null);
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * 清理孤儿容器
     * POST /api/task/cleanup/containers
     */
    @PostMapping("/cleanup/containers")
    public ResponseEntity<CleanupResponse> cleanupContainers() {
        try {
            int stopped = cleanupDaemon.cleanupOrphanContainersOnce();
            
            CleanupResponse response = new CleanupResponse();
            response.setCode(200);
            response.setMessage("清理完成");
            response.setStoppedContainers(stopped);
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("清理容器失败", e);
            CleanupResponse response = new CleanupResponse();
            response.setCode(400);
            response.setMessage("清理失败: " + e.getMessage());
            response.setStoppedContainers(0);
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * 清理孤立文件
     * POST /api/task/cleanup/files
     */
    @PostMapping("/cleanup/files")
    public ResponseEntity<CleanupResponse> cleanupFiles() {
        try {
            cleanupDaemon.scanAndCleanupOnce();
            
            CleanupResponse response = new CleanupResponse();
            response.setCode(200);
            response.setMessage("文件清理完成");
            response.setStoppedContainers(0);
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("清理文件失败", e);
            CleanupResponse response = new CleanupResponse();
            response.setCode(400);
            response.setMessage("清理失败: " + e.getMessage());
            response.setStoppedContainers(0);
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * 执行完整清理
     * POST /api/task/cleanup/all
     */
    @PostMapping("/cleanup/all")
    public ResponseEntity<CleanupResponse> cleanupAll() {
        try {
            cleanupDaemon.scanAndCleanupOnce();
            int stopped = cleanupDaemon.cleanupOrphanContainersOnce();
            
            CleanupResponse response = new CleanupResponse();
            response.setCode(200);
            response.setMessage("完整清理完成");
            response.setStoppedContainers(stopped);
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("完整清理失败", e);
            CleanupResponse response = new CleanupResponse();
            response.setCode(400);
            response.setMessage("清理失败: " + e.getMessage());
            response.setStoppedContainers(0);
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * 停止并删除任务
     */
    private void stopAndDeleteTask(String taskId) {
        TaskConfig task = taskConfigRepository.findById(taskId).orElse(null);
        if (task == null) {
            return;
        }
        
        // 停止进程
        if (task.getPid() != null) {
            try {
                dockerHelper.stopContainer(task.getPid(), 5, true);
            } catch (Exception e) {
                log.warn("停止进程失败", e);
            }
        }
        
        // 删除任务文件
        taskStarter.deleteTaskFiles(task);
        
        // 删除数据库记录
        taskConfigRepository.delete(task);
    }

    /**
     * 从记录重启任务
     */
    private TaskConfig restartTaskFromRecord(TaskConfig originalTask) {
        TaskConfig newTask = new TaskConfig();
        newTask.setId(originalTask.getId());
        newTask.setTaskname(originalTask.getTaskname());
        newTask.setCreateBy(originalTask.getCreateBy());
        newTask.setCreateTime(originalTask.getCreateTime());
        newTask.setUpdateBy(originalTask.getUpdateBy());
        newTask.setUpdateTime(new java.util.Date());
        newTask.setCam1Id(originalTask.getCam1Id());
        newTask.setCam1Ip(originalTask.getCam1Ip());
        newTask.setCam1Username(originalTask.getCam1Username());
        newTask.setCam1Password(originalTask.getCam1Password());
        newTask.setCam2Id(originalTask.getCam2Id());
        newTask.setCam2Ip(originalTask.getCam2Ip());
        newTask.setCam2Username(originalTask.getCam2Username());
        newTask.setCam2Password(originalTask.getCam2Password());
        newTask.setCam1Type(originalTask.getCam1Type());
        newTask.setCam2Type(originalTask.getCam2Type());
        newTask.setRegionStr(originalTask.getRegionStr());
        newTask.setCamerasStr(originalTask.getCamerasStr());
        newTask.setStatus(1);
        newTask.setAction(1);
        newTask.setPort(portHelper.getAvailablePort());
        newTask.setEventPort(newTask.getPort() + 1);
        
        // 启动新任务
        try {
            newTask = taskStarter.startTaskProcess(newTask);
        } catch (Exception e) {
            throw new RuntimeException("启动任务失败", e);
        }
        newTask.setRegionStr("[]");
        newTask.setCamerasStr("[]");
        
        return taskConfigRepository.save(newTask);
    }

    /**
     * 任务请求DTO
     */
    @Data
    public static class TaskRequest {
        private String camId;
        private String camIp;
        private String camPassword;
        private String camAccount;
        private String arStreamUrl;
    }

    /**
     * 任务响应DTO
     */
    @Data
    public static class TaskResponse {
        private int code;
        private Object result;
        private TaskReturn data;

        public TaskResponse(int code, String message, TaskReturn data) {
            this.code = code;
            this.result = message;
            this.data = data;
        }
    }

    /**
     * 任务列表响应DTO
     */
    @Data
    public static class TaskListResponse {
        private int code;
        private Object result;
        private java.util.List<TaskConfig> data;
    }

    /**
     * 清理响应DTO
     */
    @Data
    public static class CleanupResponse {
        private int code;
        private String message;
        private int stoppedContainers;
    }
}