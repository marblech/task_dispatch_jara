package com.taskdispatch.controller;

import com.taskdispatch.config.Session;
import com.taskdispatch.util.CookieUtil;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

import javax.servlet.http.HttpServletRequest;

@Controller
public class PageController {

    @GetMapping("/")
    public String index(HttpServletRequest request) {
        return isLoggedIn(request) ? "redirect:/manager" : "redirect:/login";
    }

    @GetMapping("/login")
    public String login(HttpServletRequest request) {
        return isLoggedIn(request) ? "redirect:/manager" : "forward:/login.html";
    }

    @GetMapping("/manager")
    public String manager(HttpServletRequest request) {
        return isLoggedIn(request) ? "forward:/manager.html" : "redirect:/login";
    }

    private boolean isLoggedIn(HttpServletRequest request) {
        Session session = CookieUtil.getSessionFromCookie(request);
        return session != null && session.getId() != null;
    }
}