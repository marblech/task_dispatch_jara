package com.taskdispatch.service;

import com.taskdispatch.entity.Camera;
import com.taskdispatch.entity.Point;
import com.taskdispatch.entity.TaskConfig;
import com.taskdispatch.repository.CameraRepository;
import com.taskdispatch.repository.TaskConfigRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 任务配置业务逻辑层
 */
@Slf4j
@Service
public class TaskConfigService {

    @Autowired
    private TaskConfigRepository taskConfigRepository;

    @Autowired
    private CameraRepository cameraRepository;

    /**
     * 获取所有任务配置列表
     */
    public List<TaskConfig> getTaskConfigList() {
        List<TaskConfig> taskConfigs = taskConfigRepository.findByIsDeleteFalseOrderByTaskNameAsc();
        log.info("获取任务配置列表成功, 数量: {}", taskConfigs.size());
        return taskConfigs;
    }

    /**
     * 获取所有启用的任务配置列表
     */
    public List<TaskConfig> getActiveTaskConfigList() {
        List<TaskConfig> taskConfigs = taskConfigRepository.findByIsDeleteFalseAndIsActiveTrue();
        log.info("获取启用任务配置列表成功, 数量: {}", taskConfigs.size());
        return taskConfigs;
    }

    /**
     * 根据任务名获取任务配置
     */
    public Optional<TaskConfig> getTaskConfigByName(String taskName) {
        return taskConfigRepository.findByTaskNameAndIsDeleteFalse(taskName);
    }

    /**
     * 添加任务配置
     */
    public TaskConfig addTaskConfig(TaskConfig taskConfig, List<java.awt.Point> points, Integer cameraId) {
        // 检查任务名是否已存在
        if (taskConfigRepository.existsByTaskNameAndIsDeleteFalse(taskConfig.getTaskName())) {
            throw new RuntimeException("任务名已存在: " + taskConfig.getTaskName());
        }

        // 设置摄像头
        if (cameraId != null) {
            Optional<Camera> camera = cameraRepository.findById(cameraId);
            camera.ifPresent(taskConfig::setCamera);
        }

        // 设置多边形区域点
        if (points != null && !points.isEmpty()) {
            List<Point> pointList = points.stream()
                    .map(p -> {
                        Point point = new Point();
                        point.setX(p.x);
                        point.setY(p.y);
                        return point;
                    })
                    .collect(Collectors.toList());
            taskConfig.setPoints(pointList);
        }

        // 设置默认值
        if (taskConfig.getIsDelete() == null) {
            taskConfig.setIsDelete(false);
        }
        if (taskConfig.getIsActive() == null) {
            taskConfig.setIsActive(true);
        }

        TaskConfig savedTaskConfig = taskConfigRepository.save(taskConfig);
        log.info("添加任务配置成功: {}", taskConfig.getTaskName());
        return savedTaskConfig;
    }

    /**
     * 更新任务配置
     */
    public TaskConfig updateTaskConfig(String taskName, TaskConfig updatedTask, 
                                      List<java.awt.Point> points, Integer cameraId) {
        Optional<TaskConfig> existingTask = taskConfigRepository.findByTaskNameAndIsDeleteFalse(taskName);
        if (existingTask.isPresent()) {
            TaskConfig existing = existingTask.get();
            
            // 更新基本字段
            if (updatedTask.getTaskType() != null) {
                existing.setTaskType(updatedTask.getTaskType());
            }
            if (updatedTask.getDeviceId() != null) {
                existing.setDeviceId(updatedTask.getDeviceId());
            }
            if (updatedTask.getDeviceType() != null) {
                existing.setDeviceType(updatedTask.getDeviceType());
            }
            if (updatedTask.getModelName() != null) {
                existing.setModelName(updatedTask.getModelName());
            }
            if (updatedTask.getModelPath() != null) {
                existing.setModelPath(updatedTask.getModelPath());
            }
            if (updatedTask.getModelInfo() != null) {
                existing.setModelInfo(updatedTask.getModelInfo());
            }
            if (updatedTask.getVideoSource() != null) {
                existing.setVideoSource(updatedTask.getVideoSource());
            }
            if (updatedTask.getConfidence() != null) {
                existing.setConfidence(updatedTask.getConfidence());
            }
            if (updatedTask.getFilePath() != null) {
                existing.setFilePath(updatedTask.getFilePath());
            }
            if (updatedTask.getStartNum() != null) {
                existing.setStartNum(updatedTask.getStartNum());
            }
            if (updatedTask.getCropSize() != null) {
                existing.setCropSize(updatedTask.getCropSize());
            }
            if (updatedTask.getHeight() != null) {
                existing.setHeight(updatedTask.getHeight());
            }
            if (updatedTask.getWidth() != null) {
                existing.setWidth(updatedTask.getWidth());
            }
            if (updatedTask.getAppId() != null) {
                existing.setAppId(updatedTask.getAppId());
            }
            if (updatedTask.getAreaThreshold() != null) {
                existing.setAreaThreshold(updatedTask.getAreaThreshold());
            }
            if (updatedTask.getMinAreaThreshold() != null) {
                existing.setMinAreaThreshold(updatedTask.getMinAreaThreshold());
            }
            if (updatedTask.getMinHThreshold() != null) {
                existing.setMinHThreshold(updatedTask.getMinHThreshold());
            }
            if (updatedTask.getDeviceUrl() != null) {
                existing.setDeviceUrl(updatedTask.getDeviceUrl());
            }
            if (updatedTask.getUser() != null) {
                existing.setUser(updatedTask.getUser());
            }
            if (updatedTask.getPassword() != null) {
                existing.setPassword(updatedTask.getPassword());
            }
            if (updatedTask.getAutoCreate() != null) {
                existing.setAutoCreate(updatedTask.getAutoCreate());
            }
            if (updatedTask.getContainerName() != null) {
                existing.setContainerName(updatedTask.getContainerName());
            }
            if (updatedTask.getContainerPort() != null) {
                existing.setContainerPort(updatedTask.getContainerPort());
            }
            if (updatedTask.getTaskPort() != null) {
                existing.setTaskPort(updatedTask.getTaskPort());
            }
            if (updatedTask.getObjectName() != null) {
                existing.setObjectName(updatedTask.getObjectName());
            }
            if (updatedTask.getIsDisplay() != null) {
                existing.setIsDisplay(updatedTask.getIsDisplay());
            }
            if (updatedTask.getIsActive() != null) {
                existing.setIsActive(updatedTask.getIsActive());
            }

            // 更新摄像头
            if (cameraId != null) {
                Optional<Camera> camera = cameraRepository.findById(cameraId);
                camera.ifPresent(existing::setCamera);
            }

            // 更新多边形区域点
            if (points != null) {
                List<Point> pointList = points.stream()
                        .map(p -> {
                            Point point = new Point();
                            point.setX(p.x);
                            point.setY(p.y);
                            return point;
                        })
                        .collect(Collectors.toList());
                existing.setPoints(pointList);
            }

            TaskConfig updatedTaskConfig = taskConfigRepository.save(existing);
            log.info("更新任务配置成功: {}", taskName);
            return updatedTaskConfig;
        }
        throw new RuntimeException("任务配置不存在: " + taskName);
    }

    /**
     * 删除任务配置（逻辑删除）
     */
    public void deleteTaskConfig(String taskName, String updateBy) {
        taskConfigRepository.logicalDeleteByTaskName(taskName, updateBy);
        log.info("删除任务配置成功: {}", taskName);
    }

    /**
     * 更新任务状态
     */
    public void updateTaskStatus(String taskName, Boolean isActive) {
        taskConfigRepository.updateIsActive(taskName, isActive);
        log.info("更新任务状态成功: {}, 状态: {}", taskName, isActive);
    }
}