package com.taskdispatch.repository;

import com.taskdispatch.entity.TaskReturn;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * 任务返回结果数据访问层
 */
@Repository
public interface TaskReturnRepository extends JpaRepository<TaskReturn, Long> {

    /**
     * 根据任务名查找
     */
    Optional<TaskReturn> findByTaskNameAndIsDeleteFalse(String taskName);

    /**
     * 查找所有未删除的任务返回
     */
    List<TaskReturn> findByIsDeleteFalse();

    /**
     * 逻辑删除任务返回
     */
    @Modifying
    @Transactional
    @Query("UPDATE TaskReturn t SET t.isDelete = true, t.updateTime = CURRENT_TIMESTAMP WHERE t.id = :id")
    void logicalDeleteById(@Param("id") Long id);
}