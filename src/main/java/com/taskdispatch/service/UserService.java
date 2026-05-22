package com.taskdispatch.service;

import com.taskdispatch.entity.User;
import com.taskdispatch.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * 用户业务逻辑层
 * 对应 Python 的 UserTable 操作
 */
@Slf4j
@Service
public class UserService {

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Autowired
    private UserRepository userRepository;

    /**
     * 获取所有用户列表
     */
    public List<User> getUserList() {
        return userRepository.findAll();
    }

    /**
     * 根据ID获取用户
     */
    public Optional<User> getUserById(Long id) {
        return userRepository.findById(id);
    }

    /**
     * 根据用户名获取用户
     */
    public Optional<User> getUserByUsername(String username) {
        return userRepository.findByUsername(username);
    }

    /**
     * 添加用户
     */
    public User addUser(User user) {
        // 生成盐值
        String salt = UUID.randomUUID().toString().substring(0, 32);
        user.setSalt(salt);
        
        // 对密码进行哈希处理
        String hashedPassword = hashPassword(user.getUserPwd(), salt);
        user.setUserPwd(hashedPassword);
        
        String now = nowString();
        user.setAddTime(now);
        user.setUpdateTime(now);
        
        User savedUser = userRepository.save(user);
        log.info("添加用户成功: {}", user.getUsername());
        return savedUser;
    }

    /**
     * 更新用户
     */
    public User updateUser(User user) {
        Optional<User> existingUser = userRepository.findById(user.getId());
        if (existingUser.isPresent()) {
            User existing = existingUser.get();
            // 如果提供了新密码，则更新
            if (user.getUserPwd() != null && !user.getUserPwd().isEmpty()) {
                String salt = UUID.randomUUID().toString().substring(0, 32);
                existing.setSalt(salt);
                existing.setUserPwd(hashPassword(user.getUserPwd(), salt));
            }
            // 复制其他字段
            if (user.getUsername() != null) {
                existing.setUsername(user.getUsername());
            }
            User updatedUser = userRepository.save(existing);
            log.info("更新用户成功: {}", updatedUser.getUsername());
            return updatedUser;
        }
        throw new RuntimeException("用户不存在: " + user.getId());
    }

    /**
     * 删除用户
     */
    public void deleteUser(Long id) {
        userRepository.deleteById(id);
        log.info("删除用户成功, ID: {}", id);
    }

    /**
     * 修改密码
     */
    public void changePassword(Long userId, String newPassword) {
        Optional<User> existingUser = userRepository.findById(userId);
        if (existingUser.isPresent()) {
            User user = existingUser.get();
            String salt = UUID.randomUUID().toString().substring(0, 32);
            user.setSalt(salt);
            user.setUserPwd(hashPassword(newPassword, salt));
            user.setUpdateTime(nowString());
            userRepository.save(user);
            log.info("修改密码成功, 用户ID: {}", userId);
        } else {
            throw new RuntimeException("用户不存在: " + userId);
        }
    }

    /**
     * 验证用户
     */
    public User validateUser(String username, String password) {
        Optional<User> userOpt = userRepository.findByUsername(username);
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            String hashedPassword = hashPassword(password, user.getSalt());
            if (hashedPassword.equals(user.getUserPwd())) {
                return user;
            }
        }
        return null;
    }

    /**
     * 检查是否存在用户
     */
    public boolean checkUserExists() {
        return userRepository.count() > 0;
    }

    /**
     * 创建默认管理员
     */
    public User createDefaultAdmin(String username, String password) {
        String salt = UUID.randomUUID().toString().substring(0, 32);
        String hashedPassword = hashPassword(password, salt);
        
        User admin = new User();
        admin.setUsername(username);
        admin.setUserPwd(hashedPassword);
        admin.setSalt(salt);
        String now = nowString();
        admin.setAddTime(now);
        admin.setUpdateTime(now);
        
        return userRepository.save(admin);
    }

    /**
     * 密码哈希处理
     * Python代码中的哈希逻辑: hashlib.md5((hashlib.md5(password.encode()).hexdigest() + salt).encode()).hexdigest()
     */
    private String hashPassword(String password, String salt) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("MD5");
            // 第一次MD5
            byte[] firstHash = md.digest(password.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            String firstHashHex = bytesToHex(firstHash);
            // 第二次MD5 (密码hash + salt)
            String combined = firstHashHex + salt;
            byte[] secondHash = md.digest(combined.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return bytesToHex(secondHash);
        } catch (Exception e) {
            log.error("密码哈希处理失败", e);
            throw new RuntimeException("密码哈希处理失败", e);
        }
    }

    /**
     * 检查密码是否需要升级
     */
    public boolean passwordNeedsUpgrade(String salt) {
        // 如果盐值长度小于32，说明是旧格式
        return salt != null && salt.length() < 32;
    }

    private String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    private String nowString() {
        return LocalDateTime.now().format(DATE_TIME_FORMATTER);
    }
}