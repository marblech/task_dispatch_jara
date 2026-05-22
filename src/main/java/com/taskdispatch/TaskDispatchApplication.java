package com.taskdispatch;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Task Dispatch Java - Spring Boot 主启动类
 * 对应 Python 项目的 main.py
 */
@SpringBootApplication
@EnableAsync
@EnableScheduling
public class TaskDispatchApplication {

    public static void main(String[] args) {
        SpringApplication.run(TaskDispatchApplication.class, args);
    }
}