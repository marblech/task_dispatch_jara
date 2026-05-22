package com.taskdispatch.entity;

import lombok.Data;

import javax.persistence.*;
import java.util.Date;

/**
 * 任务返回结果实体（检测结果）
 */
@Entity
@Table(name = "task_return")
@Data
public class TaskReturn {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "task_name", length = 200)
    private String taskName;

    @Column(name = "class_name", length = 200)
    private String className;

    @Column(name = "confidence")
    private Double confidence;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    @Column(name = "frame_num")
    private Integer frameNum;

    @Column(name = "file_path", length = 500)
    private String filePath;

    @Column(name = "create_by", length = 100)
    private String createBy;

    @Column(name = "create_time")
    private Date createTime;

    @Column(name = "update_time")
    private Date updateTime;

    @Column(name = "update_by", length = 100)
    private String updateBy;

    @Column(name = "is_delete")
    private Boolean isDelete = false;

    // 运行时返回/流信息（非持久化字段）
    @Transient
    private String camId;

    @Transient
    private String pid;

    @Transient
    private String streamUrl;

    @Transient
    private Integer streamPort;

    @Transient
    private Integer eventPort;
}