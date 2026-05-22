package com.taskdispatch.entity;

import lombok.Data;

import javax.persistence.*;

/**
 * 用户实体类
 * 对应 Python 的 UserTable 模型
 */
@Entity
@Table(name = "user")
@Data
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 用户名 */
    @Column(name = "username", length = 50, unique = true)
    private String username;

    /** 用户密码（加密） */
    @Column(name = "user_pwd", length = 255)
    private String userPwd;

    /** 盐值 */
    @Column(name = "salt", length = 50)
    private String salt;

    /** 添加时间 */
    @Column(name = "add_time")
    private String addTime;

    /** 更新时间 */
    @Column(name = "update_time")
    private String updateTime;
}