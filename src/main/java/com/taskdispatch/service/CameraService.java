package com.taskdispatch.service;

import com.taskdispatch.entity.Camera;
import com.taskdispatch.repository.CameraRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * 摄像头业务逻辑层
 */
@Slf4j
@Service
public class CameraService {

    @Autowired
    private CameraRepository cameraRepository;

    /**
     * 获取所有摄像头列表
     */
    public List<Camera> getCameraList() {
        List<Camera> cameras = cameraRepository.findByIsDeleteFalse();
        log.info("获取摄像头列表成功, 数量: {}", cameras.size());
        return cameras;
    }

    /**
     * 获取所有启用状态的摄像头列表
     */
    public List<Camera> getActiveCameraList() {
        List<Camera> cameras = cameraRepository.findByIsDeleteFalseAndIsActiveTrue();
        log.info("获取启用摄像头列表成功, 数量: {}", cameras.size());
        return cameras;
    }

    /**
     * 根据ID获取摄像头
     */
    public Optional<Camera> getCameraById(Integer id) {
        return cameraRepository.findById(id);
    }

    /**
     * 添加摄像头
     */
    public Camera addCamera(Camera camera) {
        Camera savedCamera = cameraRepository.save(camera);
        log.info("添加摄像头成功: {}", camera.getCameraName());
        return savedCamera;
    }

    /**
     * 更新摄像头
     */
    public Camera updateCamera(Camera camera) {
        Optional<Camera> existingCamera = cameraRepository.findById(camera.getId());
        if (existingCamera.isPresent()) {
            Camera existing = existingCamera.get();
            if (camera.getCameraName() != null) {
                existing.setCameraName(camera.getCameraName());
            }
            if (camera.getCameraType() != null) {
                existing.setCameraType(camera.getCameraType());
            }
            if (camera.getIp() != null) {
                existing.setIp(camera.getIp());
            }
            if (camera.getPort() != null) {
                existing.setPort(camera.getPort());
            }
            if (camera.getUser() != null) {
                existing.setUser(camera.getUser());
            }
            if (camera.getPassword() != null) {
                existing.setPassword(camera.getPassword());
            }
            if (camera.getLocation() != null) {
                existing.setLocation(camera.getLocation());
            }
            if (camera.getRegion() != null) {
                existing.setRegion(camera.getRegion());
            }
            if (camera.getBrand() != null) {
                existing.setBrand(camera.getBrand());
            }
            if (camera.getModel() != null) {
                existing.setModel(camera.getModel());
            }
            if (camera.getInstallHeight() != null) {
                existing.setInstallHeight(camera.getInstallHeight());
            }
            if (camera.getInstallDirection() != null) {
                existing.setInstallDirection(camera.getInstallDirection());
            }
            if (camera.getMaxDistance() != null) {
                existing.setMaxDistance(camera.getMaxDistance());
            }
            if (camera.getMinDistance() != null) {
                existing.setMinDistance(camera.getMinDistance());
            }
            if (camera.getMaxPan() != null) {
                existing.setMaxPan(camera.getMaxPan());
            }
            if (camera.getMinPan() != null) {
                existing.setMinPan(camera.getMinPan());
            }
            if (camera.getMaxTilt() != null) {
                existing.setMaxTilt(camera.getMaxTilt());
            }
            if (camera.getMinTilt() != null) {
                existing.setMinTilt(camera.getMinTilt());
            }
            if (camera.getMaxZoom() != null) {
                existing.setMaxZoom(camera.getMaxZoom());
            }
            if (camera.getMinZoom() != null) {
                existing.setMinZoom(camera.getMinZoom());
            }
            if (camera.getPan() != null) {
                existing.setPan(camera.getPan());
            }
            if (camera.getTilt() != null) {
                existing.setTilt(camera.getTilt());
            }
            if (camera.getZoom() != null) {
                existing.setZoom(camera.getZoom());
            }
            if (camera.getFocalLength() != null) {
                existing.setFocalLength(camera.getFocalLength());
            }
            if (camera.getCmosSize() != null) {
                existing.setCmosSize(camera.getCmosSize());
            }
            if (camera.getMinFocusDistance() != null) {
                existing.setMinFocusDistance(camera.getMinFocusDistance());
            }
            if (camera.getPtzModel() != null) {
                existing.setPtzModel(camera.getPtzModel());
            }
            if (camera.getPtzProtocol() != null) {
                existing.setPtzProtocol(camera.getPtzProtocol());
            }
            if (camera.getPtzBaudrate() != null) {
                existing.setPtzBaudrate(camera.getPtzBaudrate());
            }
            if (camera.getPtzAddress() != null) {
                existing.setPtzAddress(camera.getPtzAddress());
            }
            if (camera.getDeviceId() != null) {
                existing.setDeviceId(camera.getDeviceId());
            }
            if (camera.getIsActive() != null) {
                existing.setIsActive(camera.getIsActive());
            }
            Camera updatedCamera = cameraRepository.save(existing);
            log.info("更新摄像头成功: {}", updatedCamera.getCameraName());
            return updatedCamera;
        }
        throw new RuntimeException("摄像头不存在: " + camera.getId());
    }

    /**
     * 删除摄像头（逻辑删除）
     */
    public void deleteCamera(Integer id, String updateBy) {
        cameraRepository.logicalDeleteById(id, updateBy);
        log.info("删除摄像头成功, ID: {}", id);
    }
}