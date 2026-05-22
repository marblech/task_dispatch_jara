package com.taskdispatch.controller;

import com.taskdispatch.entity.Camera;
import com.taskdispatch.service.CameraService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 摄像头控制器
 * 对应 Python 的 CameraTable 路由
 */
@Slf4j
@RestController
@RequestMapping("/api/camera")
public class CameraController {

    @Autowired
    private CameraService cameraService;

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
     * 获取所有摄像头（region以List<Dict>格式返回）
     * GET /api/camera/
     */
    @GetMapping("/")
    public Response getCameraList() {
        try {
            List<Camera> cameras = cameraService.getCameraList();
            // 将region字符串转换为List<Dict>格式
            List<Map<String, Object>> result = cameras.stream().map(camera -> {
                Map<String, Object> map = new HashMap<>();
                map.put("id", camera.getId());
                map.put("camera_name", camera.getCameraName());
                map.put("camera_type", camera.getCameraType());
                map.put("ip", camera.getIp());
                map.put("port", camera.getPort());
                map.put("user", camera.getUser());
                map.put("password", camera.getPassword());
                map.put("location", camera.getLocation());
                map.put("region", parseRegionToJsonList(camera.getRegion()));
                map.put("brand", camera.getBrand());
                map.put("model", camera.getModel());
                map.put("install_height", camera.getInstallHeight());
                map.put("install_direction", camera.getInstallDirection());
                map.put("max_distance", camera.getMaxDistance());
                map.put("min_distance", camera.getMinDistance());
                map.put("max_pan", camera.getMaxPan());
                map.put("min_pan", camera.getMinPan());
                map.put("max_tilt", camera.getMaxTilt());
                map.put("min_tilt", camera.getMinTilt());
                map.put("max_zoom", camera.getMaxZoom());
                map.put("min_zoom", camera.getMinZoom());
                map.put("pan", camera.getPan());
                map.put("tilt", camera.getTilt());
                map.put("zoom", camera.getZoom());
                map.put("focal_length", camera.getFocalLength());
                map.put("cmos_size", camera.getCmosSize());
                map.put("min_focus_distance", camera.getMinFocusDistance());
                map.put("ptz_model", camera.getPtzModel());
                map.put("ptz_protocol", camera.getPtzProtocol());
                map.put("ptz_baudrate", camera.getPtzBaudrate());
                map.put("ptz_address", camera.getPtzAddress());
                map.put("device_id", camera.getDeviceId());
                map.put("is_active", camera.getIsActive());
                map.put("create_time", camera.getCreateTime());
                map.put("create_by", camera.getCreateBy());
                map.put("update_time", camera.getUpdateTime());
                map.put("update_by", camera.getUpdateBy());
                return map;
            }).collect(java.util.stream.Collectors.toList());
            return Response.success("获取摄像头列表成功", result);
        } catch (Exception e) {
            log.error("获取摄像头列表失败", e);
            return Response.error("获取摄像头列表失败: " + e.getMessage());
        }
    }

    /**
     * 根据ID获取摄像头
     * GET /api/camera/{id}
     */
    @GetMapping("/{id}")
    public Response getCameraById(@PathVariable Integer id) {
        try {
            Optional<Camera> camera = cameraService.getCameraById(id);
            if (camera.isPresent()) {
                return Response.success("获取摄像头成功", camera.get());
            } else {
                return Response.error("摄像头不存在");
            }
        } catch (Exception e) {
            log.error("获取摄像头失败, ID: {}", id, e);
            return Response.error("获取摄像头失败: " + e.getMessage());
        }
    }

    /**
     * 添加摄像头
     * POST /api/camera/
     */
    @PostMapping("/")
    public Response addCamera(@RequestBody Camera camera) {
        try {
            Camera newCamera = cameraService.addCamera(camera);
            return Response.success("添加摄像头成功", newCamera);
        } catch (Exception e) {
            log.error("添加摄像头失败", e);
            return Response.error("添加摄像头失败: " + e.getMessage());
        }
    }

    /**
     * 更新摄像头
     * PUT /api/camera/
     */
    @PutMapping("/")
    public Response updateCamera(@RequestBody Camera camera) {
        try {
            Camera updatedCamera = cameraService.updateCamera(camera);
            return Response.success("更新摄像头成功", updatedCamera);
        } catch (Exception e) {
            log.error("更新摄像头失败", e);
            return Response.error("更新摄像头失败: " + e.getMessage());
        }
    }

    /**
     * 删除摄像头
     * DELETE /api/camera/{id}
     */
    @DeleteMapping("/{id}")
    public Response deleteCamera(@PathVariable Integer id) {
        try {
            cameraService.deleteCamera(id, "system");
            return Response.success("删除摄像头成功");
        } catch (Exception e) {
            log.error("删除摄像头失败, ID: {}", id, e);
            return Response.error("删除摄像头失败: " + e.getMessage());
        }
    }

    /**
     * 解析region字符串为JSON列表格式
     */
    private List<Map<String, Integer>> parseRegionToJsonList(String region) {
        List<Map<String, Integer>> result = new ArrayList<>();
        if (region == null || region.isEmpty()) {
            return result;
        }
        try {
            region = region.trim();
            if (region.startsWith("[[")) {
                // 解析 [[x1,y1],[x2,y2],...] 格式
                String inner = region.substring(1, region.length() - 1);
                String[] pairs = inner.split("\\],\\[");
                for (String pair : pairs) {
                    pair = pair.replaceAll("[\\[\\]]", "");
                    String[] coords = pair.split(",");
                    if (coords.length == 2) {
                        Map<String, Integer> point = new HashMap<>();
                        point.put("x", Integer.parseInt(coords[0].trim()));
                        point.put("y", Integer.parseInt(coords[1].trim()));
                        result.add(point);
                    }
                }
            } else if (region.startsWith("[{")) {
                // 使用Jackson解析 [{"x":x1,"y":y1},...] 格式
                ObjectMapper mapper = new ObjectMapper();
                result = mapper.readValue(region, List.class);
            }
        } catch (Exception e) {
            log.warn("解析region失败: {}, 返回空列表", region, e);
        }
        return result;
    }
}