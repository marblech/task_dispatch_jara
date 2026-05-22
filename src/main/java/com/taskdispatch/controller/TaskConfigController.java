package com.taskdispatch.controller;

import com.taskdispatch.entity.Camera;
import com.taskdispatch.entity.TaskConfig;
import com.taskdispatch.service.TaskConfigService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.persistence.EntityManager;
import javax.persistence.Query;
import java.awt.Point;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 任务配置控制器
 * 对应 Python 的 TaskTable 路由
 */
@Slf4j
@RestController
@RequestMapping("/api/task")
public class TaskConfigController {

    @Autowired
    private TaskConfigService taskConfigService;

    @Autowired
    private EntityManager entityManager;

    /**
     * 统一响应结果 - 与Python版本保持一致
     * 格式: {"status": code, "msg": msg, "data": data}
     */
    @Data
    public static class Response {
        private Integer status;
        private String msg;
        private Object data;

        public static Response success(Object data) {
            Response response = new Response();
            response.setStatus(200);
            response.setMsg("操作成功");
            response.setData(data);
            return response;
        }

        public static Response success(String msg, Object data) {
            Response response = new Response();
            response.setStatus(200);
            response.setMsg(msg);
            response.setData(data);
            return response;
        }

        public static Response error(String msg) {
            Response response = new Response();
            response.setStatus(400);
            response.setMsg(msg);
            return response;
        }

        public static Response error(Integer status, String msg) {
            Response response = new Response();
            response.setStatus(status);
            response.setMsg(msg);
            return response;
        }
    }

    /**
     * 获取所有任务配置
     * GET /api/task/
     */
    @GetMapping("/")
    public Response getTaskList() {
        try {
            List<TaskConfig> taskConfigs = taskConfigService.getTaskConfigList();
            List<Map<String, Object>> result = taskConfigs.stream().map(this::taskConfigToMap).collect(Collectors.toList());
            return Response.success("获取任务列表成功", result);
        } catch (Exception e) {
            log.error("获取任务列表失败", e);
            return Response.error("获取任务列表失败: " + e.getMessage());
        }
    }

    /**
     * 添加任务配置
     * POST /api/task/
     */
    @PostMapping("/")
    public Response addTask(@RequestBody TaskConfigRequest request) {
        try {
            TaskConfig taskConfig = request.getTaskConfig();
            List<Point> points = request.getPoints();
            Integer cameraId = request.getCameraId();

            TaskConfig newTask = taskConfigService.addTaskConfig(taskConfig, points, cameraId);
            Map<String, Object> result = taskConfigToMap(newTask);
            return Response.success("添加任务成功", result);
        } catch (Exception e) {
            log.error("添加任务失败", e);
            return Response.error("添加任务失败: " + e.getMessage());
        }
    }

    /**
     * 更新任务配置
     * PUT /api/task/{taskName}
     */
    @PutMapping("/{taskName}")
    public Response updateTask(@PathVariable String taskName, @RequestBody TaskConfigRequest request) {
        try {
            TaskConfig taskConfig = request.getTaskConfig();
            List<Point> points = request.getPoints();
            Integer cameraId = request.getCameraId();

            TaskConfig updatedTask = taskConfigService.updateTaskConfig(taskName, taskConfig, points, cameraId);
            Map<String, Object> result = taskConfigToMap(updatedTask);
            return Response.success("更新任务成功", result);
        } catch (Exception e) {
            log.error("更新任务失败, 任务名: {}", taskName, e);
            return Response.error("更新任务失败: " + e.getMessage());
        }
    }

    /**
     * 删除任务配置
     * DELETE /api/task/{taskName}
     */
    @DeleteMapping("/{taskName}")
    public Response deleteTask(@PathVariable String taskName) {
        try {
            taskConfigService.deleteTaskConfig(taskName, "system");
            return Response.success("删除任务成功");
        } catch (Exception e) {
            log.error("删除任务失败, 任务名: {}", taskName, e);
            return Response.error("删除任务失败: " + e.getMessage());
        }
    }

    /**
     * 更新任务状态
     * PUT /api/task/status/{taskName}
     */
    @PutMapping("/status/{taskName}")
    public Response updateTaskStatus(@PathVariable String taskName, @RequestBody Map<String, Boolean> body) {
        try {
            Boolean isActive = body.get("isActive");
            taskConfigService.updateTaskStatus(taskName, isActive);
            return Response.success("更新任务状态成功");
        } catch (Exception e) {
            log.error("更新任务状态失败, 任务名: {}", taskName, e);
            return Response.error("更新任务状态失败: " + e.getMessage());
        }
    }

    /**
     * 任务配置请求DTO
     */
    @Data
    public static class TaskConfigRequest {
        private TaskConfig taskConfig;
        private List<Point> points;
        private Integer cameraId;
    }

    /**
     * 将TaskConfig转换为Map
     */
    private Map<String, Object> taskConfigToMap(TaskConfig task) {
        Map<String, Object> map = new HashMap<>();
        map.put("task_name", task.getTaskName());
        map.put("task_type", task.getTaskType());
        map.put("device_id", task.getDeviceId());
        map.put("device_type", task.getDeviceType());
        map.put("model_name", task.getModelName());
        map.put("model_path", task.getModelPath());
        map.put("model_info", task.getModelInfo());
        map.put("video_source", task.getVideoSource());
        map.put("confidence", task.getConfidence());
        map.put("file_path", task.getFilePath());
        map.put("create_by", task.getCreateBy());
        map.put("start_num", task.getStartNum());
        map.put("crop_size", task.getCropSize());
        map.put("height", task.getHeight());
        map.put("width", task.getWidth());
        map.put("app_id", task.getAppId());
        map.put("area_threshold", task.getAreaThreshold());
        map.put("min_area_threshold", task.getMinAreaThreshold());
        map.put("min_h_threshold", task.getMinHThreshold());
        map.put("device_url", task.getDeviceUrl());
        map.put("user", task.getUser());
        map.put("password", task.getPassword());
        map.put("auto_create", task.getAutoCreate());
        map.put("container_name", task.getContainerName());
        map.put("container_port", task.getContainerPort());
        map.put("task_port", task.getTaskPort());
        map.put("object_name", task.getObjectName());
        map.put("is_display", task.getIsDisplay());
        map.put("is_delete", task.getIsDelete());
        map.put("is_active", task.getIsActive());
        map.put("camera_id", task.getCamera() != null ? task.getCamera().getId() : null);

        // 转换points为List<Dict>
        List<Map<String, Integer>> pointList = new ArrayList<>();
        if (task.getPoints() != null) {
            pointList = task.getPoints().stream().map(p -> {
                Map<String, Integer> pointMap = new HashMap<>();
                pointMap.put("x", p.getX());
                pointMap.put("y", p.getY());
                return pointMap;
            }).collect(Collectors.toList());
        }
        map.put("points", pointList);

        // 摄像头信息
        if (task.getCamera() != null) {
            map.put("camera", cameraToMap(task.getCamera()));
        }

        return map;
    }

    /**
     * 将Camera转换为Map
     */
    private Map<String, Object> cameraToMap(Camera camera) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", camera.getId());
        map.put("camera_name", camera.getCameraName());
        map.put("camera_type", camera.getCameraType());
        map.put("ip", camera.getIp());
        map.put("port", camera.getPort());
        map.put("user", camera.getUser());
        map.put("password", camera.getPassword());
        map.put("location", camera.getLocation());
        map.put("region", camera.getRegion());
        map.put("brand", camera.getBrand());
        map.put("model", camera.getModel());
        map.put("is_active", camera.getIsActive());
        return map;
    }
}