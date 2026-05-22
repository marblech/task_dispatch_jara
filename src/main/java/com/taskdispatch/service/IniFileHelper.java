package com.taskdispatch.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * INI配置文件帮助类
 * 对应 Python 的 IniFileHelper
 * 
 * 提供INI文件的读写、段/键值操作等功能
 */
@Slf4j
@Component
public class IniFileHelper {

    private final Map<String, ConcurrentHashMap<String, ConcurrentHashMap<String, String>>> configStore;
    private Path configDirectory;

    public IniFileHelper() {
        this.configStore = new ConcurrentHashMap<>();
        // 默认配置目录
        this.configDirectory = Paths.get(System.getProperty("user.dir"), "config");
        try {
            Files.createDirectories(configDirectory);
        } catch (IOException e) {
            log.warn("无法创建配置目录: {}", configDirectory, e);
            this.configDirectory = Paths.get(System.getProperty("java.io.tmpdir"), "task_dispatch_config");
            try {
                Files.createDirectories(this.configDirectory);
            } catch (IOException ex) {
                log.error("无法创建临时配置目录", ex);
            }
        }
    }

    /**
     * 确保配置目录和文件存在
     */
    public void ensureConfig(Path path) {
        try {
            Paths.get(path.toString()).getParent().toFile().mkdirs();
            if (!Files.exists(Paths.get(path.toString()))) {
                Files.createFile(Paths.get(path.toString()));
            }
        } catch (IOException e) {
            log.error("确保配置文件存在失败: {}", path, e);
        }
    }

    /**
     * 加载配置文件
     */
    @SuppressWarnings("unchecked")
    public Map<String, Map<String, String>> loadConfig(Path path) {
        Map<String, Map<String, String>> config = new ConcurrentHashMap<>();
        
        try {
            ensureConfig(path);
            BufferedReader reader = new BufferedReader(new FileReader(path.toFile()));
            StringBuilder content = new StringBuilder();
            String line;
            
            while ((line = reader.readLine()) != null) {
                content.append(line).append("\n");
            }
            reader.close();
            
            parseConfig(content.toString(), config);
            configStore.put(path.toString(), new ConcurrentHashMap<>());
        } catch (IOException e) {
            log.error("加载配置文件失败: {}", path, e);
        }
        
        return config;
    }

    /**
     * 解析INI内容
     */
    private void parseConfig(String content, Map<String, Map<String, String>> config) {
        String currentSection = null;
        
        for (String line : content.split("\n")) {
            line = line.trim();
            
            // 跳过空行和注释
            if (line.isEmpty() || line.startsWith("#") || line.startsWith(";")) {
                continue;
            }
            
            // 段落标题 [section]
            if (line.startsWith("[") && line.endsWith("]")) {
                currentSection = line.substring(1, line.length() - 1).trim();
                config.putIfAbsent(currentSection, new ConcurrentHashMap<>());
                continue;
            }
            
            // 键值对 key=value 或 key:value
            if (line.contains("=") || line.contains(":")) {
                String separator = line.contains("=") ? "=" : ":";
                int index = line.indexOf(separator);
                String key = line.substring(0, index).trim();
                String value = line.substring(index + 1).trim();
                
                // 移除引号
                if ((value.startsWith("\"") && value.endsWith("\"")) || 
                    (value.startsWith("'") && value.endsWith("'"))) {
                    value = value.substring(1, value.length() - 1);
                }
                
                if (currentSection != null) {
                    config.get(currentSection).put(key, value);
                }
            }
        }
    }

    /**
     * 保存配置文件
     */
    public void saveConfig(Path path, Map<String, Map<String, String>> config) {
        try {
            ensureConfig(path);
            BufferedWriter writer = new BufferedWriter(new FileWriter(path.toFile()));
            
            for (Map.Entry<String, Map<String, String>> sectionEntry : config.entrySet()) {
                if (!sectionEntry.getValue().isEmpty()) {
                    writer.write("[" + sectionEntry.getKey() + "]");
                    writer.newLine();
                    
                    for (Map.Entry<String, String> entry : sectionEntry.getValue().entrySet()) {
                        writer.write(entry.getKey() + "=" + entry.getValue());
                        writer.newLine();
                    }
                    writer.newLine();
                }
            }
            
            writer.close();
        } catch (IOException e) {
            log.error("保存配置文件失败: {}", path, e);
        }
    }

    /**
     * 获取整个段
     */
    @SuppressWarnings("unchecked")
    public Map<String, String> getSection(String section, Path path) {
        Map<String, Map<String, String>> config = loadConfig(path);
        Map<String, String> sectionData = config.get(section);
        
        if (sectionData == null) {
            throw new IllegalArgumentException("缺少[" + section + "]段落");
        }
        
        return new ConcurrentHashMap<>(sectionData);
    }

    /**
     * 设置单个值
     */
    @SuppressWarnings("unchecked")
    public void setValue(String section, String key, String value, Path path) {
        Map<String, Map<String, String>> config = loadConfig(path);
        
        if (!config.containsKey(section)) {
            config.put(section, new ConcurrentHashMap<>());
        }
        
        config.get(section).put(key, value);
        saveConfig(path, config);
    }

    /**
     * 批量设置值
     */
    @SuppressWarnings("unchecked")
    public void batchSet(String section, Map<String, ?> data, Path path) {
        Map<String, Map<String, String>> config = loadConfig(path);
        
        if (!config.containsKey(section)) {
            config.put(section, new ConcurrentHashMap<>());
        }
        
        for (Map.Entry<String, ?> entry : data.entrySet()) {
            config.get(section).put(entry.getKey(), String.valueOf(entry.getValue()));
        }
        
        saveConfig(path, config);
    }

    /**
     * 获取值（带类型转换）
     */
    public Object getNumber(String value) {
        try {
            if (value.toLowerCase().startsWith("0x")) {
                return Integer.parseInt(value.substring(2), 16);
            }
            if (value.contains(".") || value.contains("e") || value.contains("E")) {
                return Double.parseDouble(value);
            }
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return value;
        }
    }

    /**
     * 获取带类型的段数据
     */
    public Map<String, Object> getSectionTyped(String section, Path path) {
        Map<String, String> sectionData = getSection(section, path);
        Map<String, Object> result = new ConcurrentHashMap<>();
        
        for (Map.Entry<String, String> entry : sectionData.entrySet()) {
            result.put(entry.getKey(), getNumber(entry.getValue()));
        }
        
        return result;
    }

    /**
     * 确保摄像头映射存在
     */
    @SuppressWarnings("unchecked")
    public void ensureCameraMapping(String logical, String realSection, Path path) {
        Map<String, Map<String, String>> config = loadConfig(path);
        
        if (!config.containsKey("cam_list")) {
            config.put("cam_list", new ConcurrentHashMap<>());
        }
        
        if (!config.get("cam_list").containsKey(logical)) {
            config.get("cam_list").put(logical, realSection);
            saveConfig(path, config);
        }
    }

    /**
     * 列出所有摄像头配置
     */
    @SuppressWarnings("unchecked")
    public Map<String, Map<String, String>> listCameras(Path path) {
        Map<String, Map<String, String>> config = loadConfig(path);
        Map<String, Map<String, String>> result = new ConcurrentHashMap<>();
        
        Map<String, String> camList = config.get("cam_list");
        if (camList != null) {
            for (Map.Entry<String, String> entry : camList.entrySet()) {
                String realSection = entry.getValue();
                if (config.containsKey(realSection)) {
                    result.put(entry.getKey(), config.get(realSection));
                }
            }
        }
        
        return result;
    }

    /**
     * 复制文件
     */
    public Path copyFile(Path src, Path dst, boolean overwrite) {
        if (!Files.exists(src)) {
            throw new IllegalArgumentException("源文件不存在: " + src);
        }
        if (Files.exists(dst) && !overwrite) {
            throw new IllegalArgumentException("目标文件已存在，且不允许覆盖: " + dst);
        }
        
        try {
            Files.createDirectories(dst.getParent());
            return Files.copy(src, dst, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            log.error("复制文件失败: {} -> {}", src, dst, e);
            throw new RuntimeException("复制文件失败", e);
        }
    }

    /**
     * 复制文件（默认覆盖）
     */
    public Path copyFile(Path src, Path dst) {
        return copyFile(src, dst, true);
    }

    /**
     * 删除文件
     */
    public Path deleteFile(Path dst, boolean ignoreMiss) {
        Path path = Paths.get(dst.toString());
        if (Files.exists(path) && Files.isDirectory(path)) {
            throw new IllegalArgumentException("目标是目录，不是文件: " + path);
        }
        
        try {
            Files.deleteIfExists(path);
        } catch (IOException e) {
            if (!ignoreMiss) {
                throw new RuntimeException("删除文件失败: " + path, e);
            }
        }
        
        return path;
    }

    /**
     * 删除文件（默认忽略不存在的错误）
     */
    public Path deleteFile(Path dst) {
        return deleteFile(dst, true);
    }
}