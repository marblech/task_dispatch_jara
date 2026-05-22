package com.taskdispatch.entity;

import lombok.Data;
import lombok.EqualsAndHashCode;

import javax.persistence.*;
import java.time.LocalDateTime;

/**
 * 摄像头实体类
 * 对应 Python 的 Camera 模型
 */
@Entity
@Table(name = "camera")
@Data
@EqualsAndHashCode(callSuper = false)
public class Camera {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "camera_name", length = 100)
    private String cameraName;

    @Column(name = "camera_type", length = 50)
    private String cameraType;

    @Column(name = "ip", length = 100)
    private String ip;

    @Column(name = "port")
    private Integer port;

    @Column(name = "user", length = 100)
    private String user;

    @Column(name = "password", length = 100)
    private String password;

    @Column(name = "location", length = 255)
    private String location;

    @Column(name = "region", length = 50)
    private String region;

    @Column(name = "brand", length = 50)
    private String brand;

    @Column(name = "model", length = 100)
    private String model;

    @Column(name = "install_height")
    private Integer installHeight;

    @Column(name = "install_direction")
    private Integer installDirection;

    @Column(name = "max_distance")
    private Integer maxDistance;

    @Column(name = "min_distance")
    private Integer minDistance;

    @Column(name = "max_pan")
    private Integer maxPan;

    @Column(name = "min_pan")
    private Integer minPan;

    @Column(name = "max_tilt")
    private Integer maxTilt;

    @Column(name = "min_tilt")
    private Integer minTilt;

    @Column(name = "max_zoom")
    private Integer maxZoom;

    @Column(name = "min_zoom")
    private Integer minZoom;

    @Column(name = "pan")
    private Integer pan;

    @Column(name = "tilt")
    private Integer tilt;

    @Column(name = "zoom")
    private Integer zoom;

    @Column(name = "focal_length")
    private Integer focalLength;

    @Column(name = "cmos_size")
    private Integer cmosSize;

    @Column(name = "min_focus_distance")
    private Integer minFocusDistance;

    @Column(name = "ptz_model", length = 50)
    private String ptzModel;

    @Column(name = "ptz_protocol", length = 50)
    private String ptzProtocol;

    @Column(name = "ptz_baudrate")
    private Integer ptzBaudrate;

    @Column(name = "ptz_address")
    private Integer ptzAddress;

    @Column(name = "device_id", length = 100)
    private String deviceId;

    @Column(name = "create_by", length = 50)
    private String createBy;

    @Column(name = "create_time")
    private LocalDateTime createTime;

    @Column(name = "update_by", length = 50)
    private String updateBy;

    @Column(name = "update_time")
    private LocalDateTime updateTime;

    @Column(name = "is_delete")
    private Boolean isDelete = false;

    @Column(name = "is_active")
    private Boolean isActive = true;

    @PrePersist
    public void prePersist() {
        createTime = LocalDateTime.now();
        updateTime = LocalDateTime.now();
        if (isDelete == null) isDelete = false;
        if (isActive == null) isActive = true;
    }

    @PreUpdate
    public void preUpdate() {
        updateTime = LocalDateTime.now();
    }
}