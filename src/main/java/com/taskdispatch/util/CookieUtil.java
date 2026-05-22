package com.taskdispatch.util;

import com.taskdispatch.config.Session;
import lombok.extern.slf4j.Slf4j;

import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Cookie工具类
 * 用于处理Cookie的读写和Session的序列化
 */
@Slf4j
public class CookieUtil {

    private static final String SESSION_COOKIE_NAME = "user_session";

    /**
     * 添加Cookie
     */
    public static void addCookie(HttpServletResponse response, String name, String value, int maxAge) {
        Cookie cookie = new Cookie(name, value);
        cookie.setPath("/");
        cookie.setHttpOnly(true);
        cookie.setMaxAge(maxAge);
        response.addCookie(cookie);
    }

    /**
     * 清除Cookie
     */
    public static void clearCookie(HttpServletResponse response, String name) {
        Cookie cookie = new Cookie(name, null);
        cookie.setPath("/");
        cookie.setHttpOnly(true);
        cookie.setMaxAge(0);
        response.addCookie(cookie);
    }

    /**
     * 序列化Session对象为字符串
     */
    public static String serializeSession(Session session) {
        try {
            Map<String, Object> sessionMap = new HashMap<>();
            sessionMap.put("id", session.getId());
            sessionMap.put("username", session.getUsername());
            sessionMap.put("role", session.getRole());
            ObjectMapper objectMapper = new ObjectMapper();
            String json = objectMapper.writeValueAsString(sessionMap);
            return Base64.getEncoder().encodeToString(json.getBytes("UTF-8"));
        } catch (Exception e) {
            log.error("序列化Session失败", e);
            return null;
        }
    }

    /**
     * 从Cookie中获取Session对象
     */
    public static Session getSessionFromCookie(HttpServletRequest request) {
        try {
            Cookie[] cookies = request.getCookies();
            if (cookies != null) {
                for (Cookie cookie : cookies) {
                    if (SESSION_COOKIE_NAME.equals(cookie.getName())) {
                        String value = cookie.getValue();
                        byte[] decodedBytes = Base64.getDecoder().decode(value);
                        String json = new String(decodedBytes, "UTF-8");
                        
                        // 简单解析JSON（避免依赖 ObjectMapper）
                        Map<String, Object> sessionMap = parseJson(json);
                        
                        Session session = new Session();
                        session.setId((Long) sessionMap.get("id"));
                        session.setUsername((String) sessionMap.get("username"));
                        session.setRole((String) sessionMap.get("role"));
                        return session;
                    }
                }
            }
        } catch (Exception e) {
            log.error("从Cookie获取Session失败", e);
        }
        return null;
    }

    /**
     * 简单JSON解析（支持基本类型）
     */
    private static Map<String, Object> parseJson(String json) {
        Map<String, Object> result = new HashMap<>();
        if (json == null || json.isEmpty()) {
            return result;
        }
        
        try {
            json = json.trim();
            if (json.startsWith("{") && json.endsWith("}")) {
                json = json.substring(1, json.length() - 1);
                String[] pairs = json.split(",");
                for (String pair : pairs) {
                    String[] kv = pair.split(":");
                    if (kv.length == 2) {
                        String key = kv[0].trim().replace("\"", "");
                        String value = kv[1].trim().replace("\"", "");
                        
                        // 尝试转换为数字
                        if (value.equals("null")) {
                            result.put(key, null);
                        } else if (value.equals("true")) {
                            result.put(key, true);
                        } else if (value.equals("false")) {
                            result.put(key, false);
                        } else {
                            try {
                                result.put(key, Long.parseLong(value));
                            } catch (NumberFormatException e) {
                                result.put(key, value);
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.error("解析JSON失败: {}", json, e);
        }
        
        return result;
    }
}