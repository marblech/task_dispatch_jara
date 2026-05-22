package com.taskdispatch.entity;

import lombok.Data;
import lombok.EqualsAndHashCode;

import javax.persistence.*;

/**
 * 多边形区域点实体
 * 对应 Python 的 Point 模型
 */
@Entity
@Table(name = "task_region_point")
@Data
@EqualsAndHashCode(callSuper = false)
public class Point {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "x", nullable = false)
    private Integer x;

    @Column(name = "y", nullable = false)
    private Integer y;

    /** 保持多边形点顺序 */
    @Column(name = "order_index", nullable = false)
    private Integer orderIndex;

    /** 关联的任务配置 */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "task_name", referencedColumnName = "task_name", foreignKey = @ForeignKey(ConstraintMode.NO_CONSTRAINT))
    private TaskConfig taskConfig;
}