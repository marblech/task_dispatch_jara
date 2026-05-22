package com.taskdispatch.repository;

import com.taskdispatch.entity.TaskConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * 任务配置数据访问层
 */
@Repository
public interface TaskConfigRepository extends JpaRepository<TaskConfig, String> {

    /**
     * 查找所有未删除的任务配置
     */
    List<TaskConfig> findByIsDeleteFalse();

    /**
     * 查找所有未删除且启用的任务配置
     */
    List<TaskConfig> findByIsDeleteFalseAndIsActiveTrue();

    /**
     * 根据任务名查找（未删除）
     */
    Optional<TaskConfig> findByTaskNameAndIsDeleteFalse(String taskName);

    /**
     * 根据摄像头ID查找任务配置（未删除）
     */
    Optional<TaskConfig> findByCam1IdAndIsDeleteFalse(String cam1Id);
    Optional<TaskConfig> findByCam1Id(String cam1Id);

    /**
     * 查找所有未删除的任务配置（按taskName排序）
     */
    List<TaskConfig> findByIsDeleteFalseOrderByTaskNameAsc();

    /**
     * 检查任务名是否存在
     */
    boolean existsByTaskNameAndIsDeleteFalse(String taskName);

    /**
     * 逻辑删除任务配置
     */
    @Modifying
    @Transactional
    @Query("UPDATE TaskConfig t SET t.isDelete = true, t.updateBy = :updateBy WHERE t.taskName = :taskName")
    void logicalDeleteByTaskName(@Param("taskName") String taskName, @Param("updateBy") String updateBy);

    /**
     * 更新任务状态
     */
    @Modifying
    @Transactional
    @Query("UPDATE TaskConfig t SET t.isActive = :isActive WHERE t.taskName = :taskName")
    void updateIsActive(@Param("taskName") String taskName, @Param("isActive") Boolean isActive);
}