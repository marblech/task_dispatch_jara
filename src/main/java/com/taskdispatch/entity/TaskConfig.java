package com.taskdispatch.entity;

import lombok.Data;

import javax.persistence.*;
import java.util.ArrayList;
import java.util.List;

/**
 * 任务配置实体类
 * 对应 Python 的 TaskConfig 模型
 */
@Entity
@Table(name = "task_config")
@Data
public class TaskConfig {

    @Id
    @Column(name = "id", length = 100)
    private String id;

    @Column(name = "task_name", length = 100)
    private String taskName;

    @Column(name = "task_type")
    private Integer taskType;

    @Column(name = "device_id", length = 100)
    private String deviceId;

    @Column(name = "device_type", length = 50)
    private String deviceType;

    @Column(name = "model_name", length = 100)
    private String modelName;

    @Column(name = "model_path", length = 255)
    private String modelPath;

    @Column(name = "model_info", length = 2000)
    private String modelInfo;

    @Column(name = "video_source", length = 100)
    private String videoSource;

    @Column(name = "confidence")
    private Double confidence;

    @Column(name = "file_path", length = 255)
    private String filePath;

    @Column(name = "create_by", length = 50)
    private String createBy;

    @Column(name = "create_time")
    private java.util.Date createTime;

    @Column(name = "update_by", length = 50)
    private String updateBy;

    @Column(name = "update_time")
    private java.util.Date updateTime;

    @Column(name = "status")
    private Integer status;

    @Column(name = "action")
    private Integer action;

    @Column(name = "region_str", length = 2000)
    private String regionStr;

    @Column(name = "cameras_str", length = 2000)
    private String camerasStr;

    @Column(name = "start_num")
    private Integer startNum;

    @Column(name = "crop_size")
    private Integer cropSize;

    @Column(name = "height")
    private Integer height;

    @Column(name = "width")
    private Integer width;

    @Column(name = "app_id", length = 100)
    private String appId;

    @Column(name = "area_threshold")
    private Double areaThreshold;

    @Column(name = "min_area_threshold")
    private Double minAreaThreshold;

    @Column(name = "min_h_threshold")
    private Double minHThreshold;

    @Column(name = "device_url", length = 255)
    private String deviceUrl;

    @Column(name = "user", length = 100)
    private String user;

    @Column(name = "password", length = 100)
    private String password;

    /** 多边形区域点集合 */
    @OrderBy("id ASC")
    @OneToMany(mappedBy = "taskConfig", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<com.taskdispatch.entity.Point> points = new ArrayList<>();

    /** 关联的摄像头 */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "camera_id", foreignKey = @ForeignKey(ConstraintMode.NO_CONSTRAINT))
    private com.taskdispatch.entity.Camera camera;

    /** 是否自动创建 */
    @Column(name = "auto_create")
    private Boolean autoCreate;

    @Column(name = "container_name", length = 100)
    private String containerName;

    @Column(name = "container_port", length = 100)
    private String containerPort;

    @Column(name = "task_port", length = 100)
    private String taskPort;

    @Column(name = "object_name", length = 100)
    private String objectName;

    @Column(name = "is_display")
    private Boolean isDisplay;

    @Column(name = "is_delete")
    private Boolean isDelete = false;

    @Column(name = "is_active")
    private Boolean isActive = true;

    @Column(name = "port")
    private Integer port;

    @Column(name = "event_port")
    private Integer eventPort;

    @Column(name = "udp_port")
    private Integer udpPort;

    @Column(name = "pid", length = 128)
    private String pid;

    @Column(name = "url", length = 2000)
    private String url;

    @Column(name = "ini_file", length = 1000)
    private String iniFile;

    @Column(name = "yolo_file", length = 1000)
    private String yoloFile;

    @Column(name = "resnet_file", length = 1000)
    private String resnetFile;

    @Column(name = "cam1_id", length = 100)
    private String cam1Id;

    @Column(name = "cam1_username", length = 1000)
    private String cam1Username;

    @Column(name = "cam1_password", length = 1000)
    private String cam1Password;

    @Column(name = "cam1_ip", length = 1000)
    private String cam1Ip;

    @Column(name = "cam1_type")
    private Integer cam1Type;

    @Column(name = "cam2_id", length = 100)
    private String cam2Id;

    @Column(name = "cam2_username", length = 1000)
    private String cam2Username;

    @Column(name = "cam2_password", length = 1000)
    private String cam2Password;

    @Column(name = "cam2_ip", length = 1000)
    private String cam2Ip;

    @Column(name = "cam2_type")
    private Integer cam2Type;

    @PrePersist
    public void prePersist() {
        if (isDelete == null) isDelete = false;
        if (isActive == null) isActive = true;
    }

    // 兼容旧控制器使用的 taskname 小写方法
    public String getTaskname() {
        return this.taskName;
    }

    public void setTaskname(String taskname) {
        this.taskName = taskname;
    }

    // 兼容部分代码使用 id 字段的场景
    public String getId() {
        return this.id != null ? this.id : this.taskName;
    }

    public void setId(String id) {
        this.id = id;
    }

    // 明确的 camelCase 访问器，兼容代码中对 getTaskName 的调用
    public String getTaskName() {
        return this.taskName;
    }

    public void setTaskName(String taskName) {
        this.taskName = taskName;
    }
}