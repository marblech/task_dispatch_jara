package com.taskdispatch.controller;

import com.taskdispatch.entity.TaskReturn;
import com.taskdispatch.service.TaskReturnService;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 任务返回数据控制器
 * 对应 Python 的 TaskReturnTable 路由
 */
@Slf4j
@RestController
@RequestMapping("/api/task_return")
public class TaskReturnController {

    @Autowired
    private TaskReturnService taskReturnService;

    /**
     * 统一响应结果
     */
    @Data
    public static class Response {
        private Boolean code;
        private String msg;
        private Object data;

        public static Response success(Object data) {
            Response response = new Response();
            response.setCode(true);
            response.setMsg("操作成功");
            response.setData(data);
            return response;
        }

        public static Response success(String msg, Object data) {
            Response response = new Response();
            response.setCode(true);
            response.setMsg(msg);
            response.setData(data);
            return response;
        }

        public static Response error(String msg) {
            Response response = new Response();
            response.setCode(false);
            response.setMsg(msg);
            return response;
        }
    }

    /**
     * 获取所有任务返回数据
     * GET /api/task_return/
     */
    @GetMapping("/")
    public Response getTaskReturnList() {
        try {
            List<TaskReturn> taskReturns = taskReturnService.getTaskReturnList();
            List<Map<String, Object>> result = taskReturns.stream().map(this::taskReturnToMap).collect(Collectors.toList());
            return Response.success("获取任务返回数据成功", result);
        } catch (Exception e) {
            log.error("获取任务返回数据失败", e);
            return Response.error("获取任务返回数据失败: " + e.getMessage());
        }
    }

    /**
     * 根据ID获取任务返回数据
     * GET /api/task_return/{id}
     */
    @GetMapping("/{id}")
    public Response getTaskReturnById(@PathVariable Long id) {
        try {
            Optional<TaskReturn> taskReturn = taskReturnService.getTaskReturnById(id);
            if (taskReturn.isPresent()) {
                return Response.success("获取任务返回数据成功", taskReturnToMap(taskReturn.get()));
            } else {
                return Response.error("任务返回数据不存在");
            }
        } catch (Exception e) {
            log.error("获取任务返回数据失败, ID: {}", id, e);
            return Response.error("获取任务返回数据失败: " + e.getMessage());
        }
    }

    /**
     * 添加任务返回数据
     * POST /api/task_return/
     */
    @PostMapping("/")
    public Response addTaskReturn(@RequestBody TaskReturn taskReturn) {
        try {
            TaskReturn newTaskReturn = taskReturnService.addTaskReturn(taskReturn);
            return Response.success("添加任务返回数据成功", taskReturnToMap(newTaskReturn));
        } catch (Exception e) {
            log.error("添加任务返回数据失败", e);
            return Response.error("添加任务返回数据失败: " + e.getMessage());
        }
    }

    /**
     * 更新任务返回数据
     * PUT /api/task_return/
     */
    @PutMapping("/")
    public Response updateTaskReturn(@RequestBody TaskReturn taskReturn) {
        try {
            TaskReturn updatedTaskReturn = taskReturnService.updateTaskReturn(taskReturn);
            return Response.success("更新任务返回数据成功", taskReturnToMap(updatedTaskReturn));
        } catch (Exception e) {
            log.error("更新任务返回数据失败", e);
            return Response.error("更新任务返回数据失败: " + e.getMessage());
        }
    }

    /**
     * 删除任务返回数据
     * DELETE /api/task_return/{id}
     */
    @DeleteMapping("/{id}")
    public Response deleteTaskReturn(@PathVariable Long id) {
        try {
            taskReturnService.deleteTaskReturn(id, "system");
            return Response.success("删除任务返回数据成功");
        } catch (Exception e) {
            log.error("删除任务返回数据失败, ID: {}", id, e);
            return Response.error("删除任务返回数据失败: " + e.getMessage());
        }
    }

    /**
     * 将TaskReturn转换为Map
     */
    private Map<String, Object> taskReturnToMap(TaskReturn taskReturn) {
        Map<String, Object> map = new java.util.HashMap<>();
        map.put("id", taskReturn.getId());
        map.put("task_name", taskReturn.getTaskName());
        map.put("class_name", taskReturn.getClassName());
        map.put("confidence", taskReturn.getConfidence());
        map.put("image_url", taskReturn.getImageUrl());
        map.put("frame_num", taskReturn.getFrameNum());
        map.put("file_path", taskReturn.getFilePath());
        map.put("create_by", taskReturn.getCreateBy());
        map.put("create_time", taskReturn.getCreateTime());
        map.put("update_time", taskReturn.getUpdateTime());
        map.put("update_by", taskReturn.getUpdateBy());
        map.put("is_delete", taskReturn.getIsDelete());
        return map;
    }
}