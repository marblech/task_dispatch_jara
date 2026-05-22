package com.taskdispatch.controller;

import com.taskdispatch.config.Session;
import com.taskdispatch.entity.User;
import com.taskdispatch.service.UserService;
import com.taskdispatch.util.CookieUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * 用户控制层
 * 对应 Python 的 auth_controller 和 user_controller
 */
@Slf4j
@RestController
@RequestMapping("/api/user")
public class UserController {

    @Autowired
    private UserService userService;

    /**
     * 用户登录
     * POST /api/user/login
     */
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> loginRequest, HttpServletResponse response) {
        String username = loginRequest.get("username");
        String password = loginRequest.get("password");

        if (username == null || password == null) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "用户名和密码不能为空"
            ));
        }

        User user = userService.validateUser(username, password);
        if (user != null) {
            // 创建Session
            Session userSession = new Session();
            userSession.setId(user.getId());
            userSession.setUsername(user.getUsername());

            // 设置Cookie
            CookieUtil.addCookie(response, "user_session", 
                    com.taskdispatch.util.CookieUtil.serializeSession(userSession), 86400);

            log.info("用户登录成功: {}", username);
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "登录成功",
                    "data", Map.of(
                            "id", user.getId(),
                            "username", user.getUsername()
                    )
            ));
        }

        return ResponseEntity.ok(Map.of(
                "success", false,
                "message", "用户名或密码错误"
        ));
    }

    /**
     * 登出
     * POST /api/user/logout
     */
    @PostMapping("/logout")
    public ResponseEntity<?> logout(HttpServletResponse response, HttpServletRequest request) {
        CookieUtil.clearCookie(response, "user_session");
        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "登出成功"
        ));
    }

    /**
     * 获取当前登录用户信息
     * GET /api/user/current
     */
    @GetMapping("/current")
    public ResponseEntity<?> getCurrentUser(HttpServletRequest request) {
        Session userSession = CookieUtil.getSessionFromCookie(request);
        if (userSession != null && userSession.getId() != null) {
            Optional<User> userOpt = userService.getUserById(userSession.getId());
            if (userOpt.isPresent()) {
                User user = userOpt.get();
                return ResponseEntity.ok(Map.of(
                        "success", true,
                        "data", Map.of(
                                "id", user.getId(),
                                "username", user.getUsername()
                        )
                ));
            }
        }
        return ResponseEntity.ok(Map.of(
                "success", false,
                "message", "未登录"
        ));
    }

    /**
     * 获取所有用户列表
     * GET /api/user/list
     */
    @GetMapping("/list")
    public ResponseEntity<?> getUserList(HttpServletRequest request) {
        Session userSession = CookieUtil.getSessionFromCookie(request);
        if (userSession == null || userSession.getId() == null) {
            return ResponseEntity.ok(Map.of(
                    "success", false,
                    "message", "请先登录"
            ));
        }

        try {
            var users = userService.getUserList();
            var userList = users.stream().map(u -> Map.of(
                    "id", u.getId(),
                    "username", u.getUsername()
            )).toList();

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "data", userList
            ));
        } catch (Exception e) {
            log.error("获取用户列表失败", e);
            return ResponseEntity.ok(Map.of(
                    "success", false,
                    "message", "获取用户列表失败: " + e.getMessage()
            ));
        }
    }

    /**
     * 添加用户
     * POST /api/user/add
     */
    @PostMapping("/add")
    public ResponseEntity<?> addUser(@RequestBody Map<String, String> userData, HttpServletRequest request) {
        Session userSession = CookieUtil.getSessionFromCookie(request);
        if (userSession == null || userSession.getId() == null) {
            return ResponseEntity.ok(Map.of(
                    "success", false,
                    "message", "请先登录"
            ));
        }

        try {
            String username = userData.get("username");
            String password = userData.get("password");

            if (username == null || password == null) {
                return ResponseEntity.ok(Map.of(
                        "success", false,
                        "message", "用户名和密码不能为空"
                ));
            }

            // 检查用户是否已存在
            if (userService.getUserByUsername(username).isPresent()) {
                return ResponseEntity.ok(Map.of(
                        "success", false,
                        "message", "用户名已存在"
                ));
            }

            User user = new User();
            user.setUsername(username);
            user.setUserPwd(password);

            User savedUser = userService.addUser(user);
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "添加用户成功",
                    "data", Map.of(
                            "id", savedUser.getId(),
                            "username", savedUser.getUsername()
                    )
            ));
        } catch (Exception e) {
            log.error("添加用户失败", e);
            return ResponseEntity.ok(Map.of(
                    "success", false,
                    "message", "添加用户失败: " + e.getMessage()
            ));
        }
    }

    /**
     * 更新用户
     * PUT /api/user/update
     */
    @PutMapping("/update")
    public ResponseEntity<?> updateUser(@RequestBody Map<String, String> userData, HttpServletRequest request) {
        Session userSession = CookieUtil.getSessionFromCookie(request);
        if (userSession == null || userSession.getId() == null) {
            return ResponseEntity.ok(Map.of(
                    "success", false,
                    "message", "请先登录"
            ));
        }

        try {
            Long userId = Long.parseLong(userData.get("id"));
            String username = userData.get("username");
            String password = userData.get("password");

            Optional<User> existingUser = userService.getUserById(userId);
            if (!existingUser.isPresent()) {
                return ResponseEntity.ok(Map.of(
                        "success", false,
                        "message", "用户不存在"
                ));
            }

            User user = existingUser.get();
            if (username != null) {
                user.setUsername(username);
            }
            if (password != null && !password.isEmpty()) {
                user.setUserPwd(password);
                userService.changePassword(userId, password);
            }

            User updatedUser = userService.updateUser(user);
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "更新用户成功",
                    "data", Map.of(
                            "id", updatedUser.getId(),
                            "username", updatedUser.getUsername()
                    )
            ));
        } catch (Exception e) {
            log.error("更新用户失败", e);
            return ResponseEntity.ok(Map.of(
                    "success", false,
                    "message", "更新用户失败: " + e.getMessage()
            ));
        }
    }

    /**
     * 删除用户
     * DELETE /api/user/delete/{id}
     */
    @DeleteMapping("/delete/{id}")
    public ResponseEntity<?> deleteUser(HttpServletRequest request, @PathVariable Long id) {
        Session userSession = CookieUtil.getSessionFromCookie(request);
        if (userSession == null || userSession.getId() == null) {
            return ResponseEntity.ok(Map.of(
                    "success", false,
                    "message", "请先登录"
            ));
        }

        try {
            userService.deleteUser(id);
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "删除用户成功"
            ));
        } catch (Exception e) {
            log.error("删除用户失败", e);
            return ResponseEntity.ok(Map.of(
                    "success", false,
                    "message", "删除用户失败: " + e.getMessage()
            ));
        }
    }

    /**
     * 修改密码
     * PUT /api/user/change-password
     */
    @PutMapping("/change-password")
    public ResponseEntity<?> changePassword(@RequestBody Map<String, String> passwordData, HttpServletRequest request) {
        Session userSession = CookieUtil.getSessionFromCookie(request);
        if (userSession == null || userSession.getId() == null) {
            return ResponseEntity.ok(Map.of(
                    "success", false,
                    "message", "请先登录"
            ));
        }

        try {
            String newPassword = passwordData.get("newPassword");
            if (newPassword == null || newPassword.isEmpty()) {
                return ResponseEntity.ok(Map.of(
                        "success", false,
                        "message", "新密码不能为空"
                ));
            }

            userService.changePassword(userSession.getId(), newPassword);
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "修改密码成功"
            ));
        } catch (Exception e) {
            log.error("修改密码失败", e);
            return ResponseEntity.ok(Map.of(
                    "success", false,
                    "message", "修改密码失败: " + e.getMessage()
            ));
        }
    }

    /**
     * 初始化默认管理员
     * POST /api/user/init-admin
     */
    @PostMapping("/init-admin")
    public ResponseEntity<?> initAdmin(@RequestBody Map<String, String> initData) {
        String username = initData.get("username");
        String password = initData.get("password");

        if (username == null || password == null) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "用户名和密码不能为空"
            ));
        }

        try {
            // 检查是否已有用户
            if (userService.checkUserExists()) {
                return ResponseEntity.ok(Map.of(
                        "success", false,
                        "message", "数据库中已有用户，无需初始化"
                ));
            }

            User admin = userService.createDefaultAdmin(username, password);
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "默认管理员创建成功",
                    "data", Map.of(
                            "id", admin.getId(),
                            "username", admin.getUsername()
                    )
            ));
        } catch (Exception e) {
            log.error("创建默认管理员失败", e);
            return ResponseEntity.ok(Map.of(
                    "success", false,
                    "message", "创建默认管理员失败: " + e.getMessage()
            ));
        }
    }
}