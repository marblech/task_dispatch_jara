package com.taskdispatch.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Docker帮助类
 * 对应 Python 的 docker_helper
 * 
 * 提供Docker容器管理功能
 */
@Slf4j
@Service
public class DockerHelper {

    // Docker socket路径
    public static final String DOCKER_SOCKET = "unix://var/run/docker.sock";
    
    // 默认Docker运行卷映射
    private static final Map<String, Map<String, String>> DEFAULT_DOCKER_RUN_VOLUMES = new HashMap<String, Map<String, String>>() {{
        put("/usr/local/Ascend/driver", Map.of("bind", "/usr/local/Ascend/driver", "mode", "ro"));
        put("/etc/ascend_install.info", Map.of("bind", "/etc/ascend_install.info", "mode", "rw"));
        put("/var/driver/version.info", Map.of("bind", "/var/driver/version.info", "mode", "rw"));
    }};

    // Docker命令路径
    private static final String DOCKER_CMD = "docker";

    /**
     * 容器信息类
     */
    public static class ContainerInfo {
        private String id;
        private String name;
        private String image;
        private String status;
        private Map<String, String> config;
        private Map<String, List<Map<String, String>>> ports;

        public ContainerInfo() {}

        public ContainerInfo(String id, String name, String image, String status) {
            this.id = id;
            this.name = name;
            this.image = image;
            this.status = status;
        }

        // Getters and Setters
        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getImage() { return image; }
        public void setImage(String image) { this.image = image; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public Map<String, String> getConfig() { return config; }
        public void setConfig(Map<String, String> config) { this.config = config; }
        public Map<String, List<Map<String, String>>> getPorts() { return ports; }
        public void setPorts(Map<String, List<Map<String, String>>> ports) { this.ports = ports; }
    }

    /**
     * 容器配置类
     */
    public static class ContainerConfig {
        private String image;
        private String name;
        private List<String> command;
        private boolean detach = true;
        private boolean remove = false;
        private Map<String, String> ports = new HashMap<>();
        private Map<String, String> udpPorts = new HashMap<>();
        private Map<String, Map<String, String>> volumes = new HashMap<>();
        private Map<String, String> environment = new HashMap<>();
        private boolean tty = true;
        private boolean interactive = true;
        private boolean privileged = true;
        private boolean verifyRunning = false;
        private float startupTimeout = 5.0f;

        // Getters and Setters
        public String getImage() { return image; }
        public void setImage(String image) { this.image = image; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public List<String> getCommand() { return command; }
        public void setCommand(List<String> command) { this.command = command; }
        public boolean isDetach() { return detach; }
        public void setDetach(boolean detach) { this.detach = detach; }
        public boolean isRemove() { return remove; }
        public void setRemove(boolean remove) { this.remove = remove; }
        public Map<String, String> getPorts() { return ports; }
        public void setPorts(Map<String, String> ports) { this.ports = ports; }
        public Map<String, String> getUdpPorts() { return udpPorts; }
        public void setUdpPorts(Map<String, String> udpPorts) { this.udpPorts = udpPorts; }
        public Map<String, Map<String, String>> getVolumes() { return volumes; }
        public void setVolumes(Map<String, Map<String, String>> volumes) { this.volumes = volumes; }
        public Map<String, String> getEnvironment() { return environment; }
        public void setEnvironment(Map<String, String> environment) { this.environment = environment; }
        public boolean isTty() { return tty; }
        public void setTty(boolean tty) { this.tty = tty; }
        public boolean isInteractive() { return interactive; }
        public void setInteractive(boolean interactive) { this.interactive = interactive; }
        public boolean isPrivileged() { return privileged; }
        public void setPrivileged(boolean privileged) { this.privileged = privileged; }
        public boolean isVerifyRunning() { return verifyRunning; }
        public void setVerifyRunning(boolean verifyRunning) { this.verifyRunning = verifyRunning; }
        public float getStartupTimeout() { return startupTimeout; }
        public void setStartupTimeout(float startupTimeout) { this.startupTimeout = startupTimeout; }
    }

    /**
     * 执行Docker命令
     */
    public static String executeDockerCommand(List<String> args, long timeoutSeconds) throws IOException, InterruptedException {
        List<String> command = new ArrayList<>();
        command.add(DOCKER_CMD);
        command.addAll(args);

        ProcessBuilder processBuilder = new ProcessBuilder(command);
        processBuilder.redirectErrorStream(true);

        Process process = processBuilder.start();

        StringBuilder output = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                output.append(line).append("\n");
            }
        }

        boolean completed = process.waitFor(timeoutSeconds, TimeUnit.SECONDS);
        if (!completed) {
            process.destroyForcibly();
            throw new IOException("Docker command timed out: " + String.join(" ", command));
        }

        return output.toString().trim();
    }

    /**
     * 获取Docker客户端（检查Docker是否可用）
     */
    public boolean checkDockerAvailable() {
        try {
            String output = executeDockerCommand(Collections.singletonList("info"), 10);
            return output.contains("Server Version");
        } catch (IOException | InterruptedException e) {
            log.error("Docker不可用", e);
            return false;
        }
    }

    /**
     * 拉取镜像
     */
    public void pullImage(String image) throws IOException, InterruptedException {
        log.info("拉取镜像: {}", image);
        String output = executeDockerCommand(Collections.singletonList("pull"), 300);
        log.info("镜像拉取结果: {}", output);
    }

    /**
     * 检查镜像是否存在
     */
    public boolean imageExists(String image) {
        try {
            String output = executeDockerCommand(
                Arrays.asList("image", "inspect", image), 
                5
            );
            return output != null && !output.isEmpty();
        } catch (IOException | InterruptedException e) {
            return false;
        }
    }

    /**
     * 列出容器
     */
    public List<ContainerInfo> listContainers(boolean all) {
        List<String> args = new ArrayList<>();
        args.add("ps");
        if (all) {
            args.add("-a");
        }
        args.add("--format");
        args.add("{{.ID}}\t{{.Names}}\t{{.Image}}\t{{.Status}}");

        try {
            String output = executeDockerCommand(args, 10);
            List<ContainerInfo> containers = new ArrayList<>();
            
            if (output.isEmpty()) {
                return containers;
            }

            String[] lines = output.split("\n");
            for (String line : lines) {
                String[] parts = line.split("\t");
                if (parts.length >= 4) {
                    ContainerInfo info = new ContainerInfo(
                        parts[0].trim(),
                        parts[1].trim(),
                        parts[2].trim(),
                        parts[3].trim()
                    );
                    containers.add(info);
                }
            }
            return containers;
        } catch (IOException | InterruptedException e) {
            log.error("列出容器失败", e);
            return Collections.emptyList();
        }
    }

    /**
     * 获取容器详细信息
     */
    public ContainerInfo getContainerDetail(String containerId) {
        try {
            String output = executeDockerCommand(
                Arrays.asList("inspect", containerId, "--format", "{{.Id}}\t{{.Name}}\t{{.Config.Image}}"),
                5
            );
            
            if (output.isEmpty()) {
                return null;
            }

            String[] parts = output.split("\t");
            if (parts.length >= 3) {
                ContainerInfo info = new ContainerInfo(
                    parts[0].trim().substring(0, Math.min(12, parts[0].trim().length())),
                    parts[1].trim().substring(1), // Remove leading /
                    parts[2].trim(),
                    "running" // Will be updated below
                );

                // 获取状态
                String statusOutput = executeDockerCommand(
                    Arrays.asList("inspect", containerId, "--format", "{{.State.Status}}"),
                    5
                );
                info.setStatus(statusOutput);

                // 获取端口映射
                String portsOutput = executeDockerCommand(
                    Arrays.asList("inspect", containerId, "--format", "{{json .NetworkSettings.Ports}}"),
                    5
                );
                // 解析端口映射...
                
                return info;
            }
        } catch (IOException | InterruptedException e) {
            log.error("获取容器详情失败: {}", containerId, e);
        }
        return null;
    }

    /**
     * 停止容器
     */
    public void stopContainer(String nameOrId, int timeout, boolean remove) {
        try {
            log.info("停止容器: {}", nameOrId);
            List<String> args = new ArrayList<>();
            args.add("stop");
            args.add("--time");
            args.add(String.valueOf(timeout));
            args.add(nameOrId);
            
            executeDockerCommand(args, timeout + 10);
            
            if (remove) {
                log.info("移除容器: {}", nameOrId);
                executeDockerCommand(Arrays.asList("rm", "-f", nameOrId), 10);
            }
        } catch (IOException | InterruptedException e) {
            log.error("停止容器失败: {}", nameOrId, e);
        }
    }

    /**
     * 移除容器
     */
    public void removeContainer(String nameOrId) {
        try {
            log.info("移除容器: {}", nameOrId);
            executeDockerCommand(Arrays.asList("rm", "-f", nameOrId), 10);
        } catch (IOException | InterruptedException e) {
            log.error("移除容器失败: {}", nameOrId, e);
        }
    }

    /**
     * 获取容器日志
     */
    public String getContainerLogs(String containerId, int tail) {
        try {
            List<String> args = new ArrayList<>();
            args.add("logs");
            args.add("--tail");
            args.add(String.valueOf(tail));
            args.add(containerId);
            
            return executeDockerCommand(args, 10);
        } catch (IOException | InterruptedException e) {
            log.error("获取容器日志失败: {}", containerId, e);
            return "";
        }
    }

    /**
     * 检查容器是否正在运行
     */
    public boolean isContainerRunning(String nameOrId) {
        try {
            String output = executeDockerCommand(
                Arrays.asList("inspect", "-f", "{{.State.Running}}", nameOrId),
                5
            );
            return "true".equals(output.trim());
        } catch (IOException | InterruptedException e) {
            return false;
        }
    }

    /**
     * 运行容器
     */
    public ContainerInfo dockerRun(ContainerConfig config) throws IOException, InterruptedException {
        if (!imageExists(config.getImage())) {
            pullImage(config.getImage());
        }

        // 检查并移除已有同名容器
        if (config.getName() != null) {
            stopAndRemoveIfMatching(config.getName(), config.getImage(), config.getCommand());
        }

        List<String> args = new ArrayList<>();
        args.add("run");
        args.add("-d");
        
        if (config.isRemove()) {
            args.add("--rm");
        }

        if (config.getName() != null) {
            args.add("--name");
            args.add(config.getName());
        }

        if (config.isTty()) {
            args.add("-t");
        }

        if (config.isInteractive()) {
            args.add("-i");
        }

        if (config.isPrivileged()) {
            args.add("--privileged");
        }

        // 添加端口映射
        for (Map.Entry<String, String> entry : config.getPorts().entrySet()) {
            args.add("-p");
            args.add(entry.getKey() + ":" + entry.getValue());
        }

        // 添加UDP端口映射
        for (Map.Entry<String, String> entry : config.getUdpPorts().entrySet()) {
            args.add("-p");
            args.add(entry.getKey() + "/" + "udp" + ":" + entry.getValue() + "/" + "udp");
        }

        // 添加卷映射
        for (Map.Entry<String, Map<String, String>> entry : config.getVolumes().entrySet()) {
            args.add("-v");
            String volumeStr = entry.getKey() + ":" + entry.getValue().get("bind");
            if ("ro".equals(entry.getValue().get("mode"))) {
                volumeStr += ":ro";
            }
            args.add(volumeStr);
        }

        // 添加环境变量
        for (Map.Entry<String, String> entry : config.getEnvironment().entrySet()) {
            args.add("-e");
            args.add(entry.getKey() + "=" + entry.getValue());
        }

        // 添加命令
        if (config.getCommand() != null) {
            args.addAll(config.getCommand());
        }

        args.add(config.getImage());

        log.info("启动容器命令: {}", String.join(" ", args));
        
        String output = executeDockerCommand(args, 30);
        
        // 获取创建的容器ID
        String containerId = output.split("\n")[0].trim();
        
        // 验证容器是否运行
        if (config.isVerifyRunning()) {
            verifyDetachedContainer(containerId, config.getStartupTimeout());
        }

        ContainerInfo info = new ContainerInfo();
        info.setId(containerId);
        info.setName(config.getName());
        info.setImage(config.getImage());
        info.setStatus("running");
        
        return info;
    }

    /**
     * 验证分离模式的容器
     */
    private void verifyDetachedContainer(String containerId, float startupTimeout) 
            throws IOException, InterruptedException, RuntimeException {
        long deadline = System.currentTimeMillis() + (long) (startupTimeout * 1000);
        
        while (System.currentTimeMillis() < deadline) {
            try {
                String status = executeDockerCommand(
                    Arrays.asList("inspect", "-f", "{{.State.Status}}", containerId),
                    5
                );
                
                if ("running".equals(status)) {
                    return;
                }
                
                if ("exited".equals(status) || "dead".equals(status)) {
                    String exitCode = executeDockerCommand(
                        Arrays.asList("inspect", "-f", "{{.State.ExitCode}}", containerId),
                        5
                    );
                    String logs = getContainerLogs(containerId, 80);
                    
                    throw new RuntimeException(
                        "container exited immediately (status=" + status + ", exitCode=" + exitCode + ")\n" +
                        "container logs:\n" + logs
                    );
                }
            } catch (IOException e) {
                throw new RuntimeException("container disappeared before startup verification completed: " + e.getMessage(), e);
            }
            
            Thread.sleep(500);
        }
    }

    /**
     * 如果容器匹配请求，则停止并移除
     */
    private boolean stopAndRemoveIfMatching(String containerRef, String image, List<String> cmd) {
        try {
            // 检查容器是否存在
            String output = executeDockerCommand(
                Arrays.asList("inspect", containerRef),
                5
            );
            
            if (output.isEmpty()) {
                return false;
            }

            log.info("停止并移除现有容器: {}", containerRef);
            
            // 停止容器
            try {
                executeDockerCommand(Arrays.asList("stop", "-t", "5", containerRef), 10);
            } catch (Exception e) {
                // 忽略停止失败
            }
            
            // 移除容器
            try {
                executeDockerCommand(Arrays.asList("rm", "-f", containerRef), 10);
            } catch (Exception e) {
                // 忽略移除失败
            }

            return true;
        } catch (IOException | InterruptedException e) {
            return false;
        }
    }

    /**
     * 合并卷映射
     */
    private Map<String, Map<String, String>> mergeVolumeMap(Map<String, Map<String, String>> extraVolumes) {
        Map<String, Map<String, String>> merged = new HashMap<>(DEFAULT_DOCKER_RUN_VOLUMES);
        
        if (extraVolumes != null) {
            merged.putAll(extraVolumes);
        }
        
        return merged;
    }

    /**
     * 将命令转换为token列表
     */
    public static List<String> cmdToTokens(String cmd) {
        if (cmd == null) {
            return Collections.emptyList();
        }
        
        try {
            // 使用简单的shell解析
            List<String> tokens = new ArrayList<>();
            StringBuilder current = new StringBuilder();
            boolean inSingleQuote = false;
            boolean inDoubleQuote = false;
            
            for (int i = 0; i < cmd.length(); i++) {
                char c = cmd.charAt(i);
                
                if (c == '\'' && !inDoubleQuote) {
                    inSingleQuote = !inSingleQuote;
                } else if (c == '"' && !inSingleQuote) {
                    inDoubleQuote = !inDoubleQuote;
                } else if (c == ' ' && !inSingleQuote && !inDoubleQuote) {
                    if (current.length() > 0) {
                        tokens.add(current.toString());
                        current.setLength(0);
                    }
                } else {
                    current.append(c);
                }
            }
            
            if (current.length() > 0) {
                tokens.add(current.toString());
            }
            
            return tokens;
        } catch (Exception e) {
            return Collections.singletonList(cmd);
        }
    }

    /**
     * 提取主要可执行文件
     */
    public static String extractPrimaryExecutable(List<String> tokens) {
        if (tokens == null || tokens.isEmpty()) {
            return "";
        }

        List<String> cmd = new ArrayList<>(tokens);

        // 处理 shell 命令
        if (cmd.size() >= 3 && 
            ("sh".equals(cmd.get(0)) || "/bin/sh".equals(cmd.get(0)) || 
             "bash".equals(cmd.get(0)) || "/bin/bash".equals(cmd.get(0))) &&
            "-c".equals(cmd.get(1))) {
            
            List<String> shellTokens = cmdToTokens(cmd.get(2));
            if (!shellTokens.isEmpty()) {
                cmd = shellTokens;
            }
        }

        // 处理 && ; || 分隔符
        for (String separator : new String[]{"&&", ";", "||"}) {
            int idx = cmd.indexOf(separator);
            if (idx >= 0) {
                cmd = cmd.subList(idx + 1, cmd.size());
            }
        }

        // 移除 exec
        while (!cmd.isEmpty() && "exec".equals(cmd.get(0))) {
            cmd = cmd.subList(1, cmd.size());
        }

        // 提取可执行文件
        for (String token : cmd) {
            if (token.startsWith(">") || token.startsWith("1>") || token.startsWith("2>")) {
                break;
            }
            if (token.startsWith("-")) {
                continue;
            }
            return token;
        }

        return "";
    }

    /**
     * 检查容器是否匹配请求
     */
    public static boolean containerMatchesRequest(ContainerInfo container, String image, List<String> cmd) {
        String existingImage = container.getImage();
        boolean imageMatch = image == null || existingImage.equals(image) || existingImage.contains(image);

        List<String> existingCmd = new ArrayList<>();
        List<String> requestedCmd = cmd != null ? cmd : Collections.emptyList();

        boolean cmdMatch;
        if (requestedCmd.isEmpty()) {
            cmdMatch = existingCmd.isEmpty();
        } else if (existingCmd.equals(requestedCmd)) {
            cmdMatch = true;
        } else {
            String existingExec = extractPrimaryExecutable(existingCmd);
            String requestedExec = extractPrimaryExecutable(requestedCmd);
            cmdMatch = !existingExec.isEmpty() && existingExec.equals(requestedExec);
        }

        return imageMatch && cmdMatch;
    }
}