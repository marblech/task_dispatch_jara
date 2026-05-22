package com.taskdispatch.service;

import com.taskdispatch.entity.TaskReturn;
import com.taskdispatch.repository.TaskReturnRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * 任务返回结果服务层
 * 对应 Python 的 TaskReturnTable 服务
 */
@Slf4j
@Service
public class TaskReturnService {

    @Autowired
    private TaskReturnRepository taskReturnRepository;

    /**
     * 获取所有任务返回数据
     */
    public List<TaskReturn> getTaskReturnList() {
        return taskReturnRepository.findByIsDeleteFalse();
    }

    /**
     * 根据ID获取任务返回数据
     */
    public Optional<TaskReturn> getTaskReturnById(Long id) {
        return taskReturnRepository.findById(id);
    }

    /**
     * 根据任务名获取任务返回数据
     */
    public Optional<TaskReturn> getTaskReturnByTaskName(String taskname) {
        return taskReturnRepository.findByTaskNameAndIsDeleteFalse(taskname);
    }

    /**
     * 添加任务返回数据
     */
    @Transactional
    public TaskReturn addTaskReturn(TaskReturn taskReturn) {
        return taskReturnRepository.save(taskReturn);
    }

    /**
     * 更新任务返回数据
     */
    @Transactional
    public TaskReturn updateTaskReturn(TaskReturn taskReturn) {
        return taskReturnRepository.save(taskReturn);
    }

    /**
     * 删除任务返回数据（逻辑删除）
     */
    @Transactional
    public void deleteTaskReturn(Long id, String operator) {
        taskReturnRepository.logicalDeleteById(id);
        log.info("任务返回数据已删除, ID: {}, 操作人: {}", id, operator);
    }

}