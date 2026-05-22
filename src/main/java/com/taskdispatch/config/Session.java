package com.taskdispatch.config;

import lombok.Data;
import java.io.Serializable;

/**
 * 用户会话对象
 * 用于存储登录用户的会话信息
 */
@Data
public class Session implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long id;
    private String username;
    private String role;
}