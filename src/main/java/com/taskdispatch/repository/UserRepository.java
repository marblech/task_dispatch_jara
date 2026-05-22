package com.taskdispatch.repository;

import com.taskdispatch.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * 用户数据访问层
 * 对应 Python 的 UserTable 操作
 */
@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    /**
     * 根据用户名查找用户
     */
    Optional<User> findByUsername(String username);

    /**
     * 检查用户名是否存在
     */
    boolean existsByUsername(String username);

    /**
     * 更新用户盐值
     */
    @Modifying
    @Transactional
    @Query("UPDATE User u SET u.salt = :salt WHERE u.id = :id")
    void updateSalt(@Param("id") Long id, @Param("salt") String salt);

    /**
     * 更新用户密码
     */
    @Modifying
    @Transactional
    @Query("UPDATE User u SET u.userPwd = :userPwd WHERE u.id = :id")
    void updatePassword(@Param("id") Long id, @Param("userPwd") String userPwd);
}