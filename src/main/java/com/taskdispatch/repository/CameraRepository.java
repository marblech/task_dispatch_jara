package com.taskdispatch.repository;

import com.taskdispatch.entity.Camera;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 摄像头数据访问层
 */
@Repository
public interface CameraRepository extends JpaRepository<Camera, Integer> {

    /**
     * 查找所有未删除的摄像头
     */
    List<Camera> findByIsDeleteFalse();

    /**
     * 查找所有未删除且启用的摄像头
     */
    List<Camera> findByIsDeleteFalseAndIsActiveTrue();

    /**
     * 根据IP查找摄像头
     */
    Camera findByIpAndIsDeleteFalse(String ip);

    /**
     * 逻辑删除摄像头
     */
    @Modifying
    @Transactional
    @Query("UPDATE Camera c SET c.isDelete = true, c.updateBy = :updateBy WHERE c.id = :id")
    void logicalDeleteById(@Param("id") Integer id, @Param("updateBy") String updateBy);
}