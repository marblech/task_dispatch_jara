package com.taskdispatch.controller;

import com.taskdispatch.config.Session;
import com.taskdispatch.entity.User;
import com.taskdispatch.service.UserService;
import com.taskdispatch.util.CookieUtil;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@RestController
public class AuthStatusController {

    private final UserService userService;

    public AuthStatusController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/api/auth/status")
    public Map<String, Object> authStatus(HttpServletRequest request) {
        Map<String, Object> response = new HashMap<>();
        Session session = CookieUtil.getSessionFromCookie(request);

        if (session == null || session.getId() == null) {
            response.put("logged_in", false);
            response.put("username", null);
            return response;
        }

        Optional<User> userOpt = userService.getUserById(session.getId());
        if (userOpt.isPresent()) {
            response.put("logged_in", true);
            response.put("username", userOpt.get().getUsername());
            return response;
        }

        response.put("logged_in", false);
        response.put("username", null);
        return response;
    }
}