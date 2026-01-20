package com.enterprise.common.core.ratelimit;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;
import java.util.Map;

/**
 * Rate Limit Configuration - 限流配置
 * 
 * 集中管理各接口的限流配置，支持从配置文件读取
 * 
 * @author Enterprise AI Team
 */
@Configuration
@ConfigurationProperties(prefix = "rate-limit")
public class RateLimitConfig {

    /**
     * 是否启用限流
     */
    private boolean enabled = true;

    /**
     * 全局限流配置
     */
    private GlobalConfig global = new GlobalConfig();

    /**
     * 自定义接口限流配置 (key: 接口标识, value: 限流规则)
     */
    private Map<String, ApiLimitConfig> apis = new HashMap<>();

    // Getters and Setters
    
    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public GlobalConfig getGlobal() {
        return global;
    }

    public void setGlobal(GlobalConfig global) {
        this.global = global;
    }

    public Map<String, ApiLimitConfig> getApis() {
        return apis;
    }

    public void setApis(Map<String, ApiLimitConfig> apis) {
        this.apis = apis;
    }

    /**
     * 全局限流配置
     */
    public static class GlobalConfig {
        private boolean enabled = false;
        private int ipLimit = 100;
        private int totalLimit = 10000;
        private int window = 1;
        private String whitelist = "127.0.0.1,0:0:0:0:0:0:0:1";
        private String excludePaths = "/actuator,/health,/favicon.ico";

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public int getIpLimit() {
            return ipLimit;
        }

        public void setIpLimit(int ipLimit) {
            this.ipLimit = ipLimit;
        }

        public int getTotalLimit() {
            return totalLimit;
        }

        public void setTotalLimit(int totalLimit) {
            this.totalLimit = totalLimit;
        }

        public int getWindow() {
            return window;
        }

        public void setWindow(int window) {
            this.window = window;
        }

        public String getWhitelist() {
            return whitelist;
        }

        public void setWhitelist(String whitelist) {
            this.whitelist = whitelist;
        }

        public String getExcludePaths() {
            return excludePaths;
        }

        public void setExcludePaths(String excludePaths) {
            this.excludePaths = excludePaths;
        }
    }

    /**
     * 接口级限流配置
     */
    public static class ApiLimitConfig {
        private int limit = 100;
        private int window = 1;
        private String timeUnit = "SECONDS";
        private String type = "DEFAULT";

        public int getLimit() {
            return limit;
        }

        public void setLimit(int limit) {
            this.limit = limit;
        }

        public int getWindow() {
            return window;
        }

        public void setWindow(int window) {
            this.window = window;
        }

        public String getTimeUnit() {
            return timeUnit;
        }

        public void setTimeUnit(String timeUnit) {
            this.timeUnit = timeUnit;
        }

        public String getType() {
            return type;
        }

        public void setType(String type) {
            this.type = type;
        }
    }
}
