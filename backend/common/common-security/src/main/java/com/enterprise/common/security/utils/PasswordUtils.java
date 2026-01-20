package com.enterprise.common.security.utils;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Password Utility Class
 * Provides password encryption and verification using BCrypt
 * 
 * BCrypt 特点：
 * 1. 自动加盐 - 每次加密结果都不同
 * 2. 单向加密 - 无法解密，只能验证
 * 3. 强度可调 - 通过 strength 参数控制计算复杂度
 * 4. 抗彩虹表攻击
 * 
 * @author Enterprise AI Team
 */
public class PasswordUtils {

    private static final PasswordEncoder PASSWORD_ENCODER = new BCryptPasswordEncoder(12);
    // strength=12 表示 2^12 = 4096 次迭代，安全且性能平衡

    private PasswordUtils() {
        // Utility class
    }

    /**
     * 加密密码
     * 
     * @param rawPassword 原始密码
     * @return 加密后的密码（包含盐值，约60字符）
     * 
     * 示例：
     * 输入: "admin123"
     * 输出: "$2a$12$LQv3c1yqBWVHxkd0LHAkCOYz6TtxMQJqhN8/X4.V2YHHzyQrXK9Wq"
     */
    public static String encrypt(String rawPassword) {
        if (rawPassword == null || rawPassword.isEmpty()) {
            throw new IllegalArgumentException("Password cannot be null or empty");
        }
        return PASSWORD_ENCODER.encode(rawPassword);
    }

    /**
     * 加密密码 (别名方法，与 encrypt 功能相同)
     * 
     * @param rawPassword 原始密码
     * @return 加密后的密码
     */
    public static String encode(String rawPassword) {
        return encrypt(rawPassword);
    }

    /**
     * 验证密码
     * 
     * @param rawPassword 原始密码（用户输入）
     * @param encodedPassword 加密后的密码（数据库存储）
     * @return true 如果匹配
     */
    public static boolean matches(String rawPassword, String encodedPassword) {
        if (rawPassword == null || encodedPassword == null) {
            return false;
        }
        return PASSWORD_ENCODER.matches(rawPassword, encodedPassword);
    }

    /**
     * 检查密码强度
     * 
     * @param password 原始密码
     * @return 密码强度等级 (WEAK, MEDIUM, STRONG, VERY_STRONG)
     */
    public static PasswordStrength checkStrength(String password) {
        if (password == null || password.length() < 6) {
            return PasswordStrength.WEAK;
        }

        int score = 0;

        // 长度评分
        if (password.length() >= 8) score++;
        if (password.length() >= 12) score++;
        if (password.length() >= 16) score++;

        // 包含小写字母
        if (password.matches(".*[a-z].*")) score++;

        // 包含大写字母
        if (password.matches(".*[A-Z].*")) score++;

        // 包含数字
        if (password.matches(".*\\d.*")) score++;

        // 包含特殊字符
        if (password.matches(".*[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>/?].*")) score++;

        // 根据分数返回强度
        if (score <= 2) return PasswordStrength.WEAK;
        if (score <= 4) return PasswordStrength.MEDIUM;
        if (score <= 6) return PasswordStrength.STRONG;
        return PasswordStrength.VERY_STRONG;
    }

    /**
     * 验证密码是否符合要求
     * 
     * @param password 密码
     * @return 验证结果
     */
    public static PasswordValidationResult validate(String password) {
        PasswordValidationResult result = new PasswordValidationResult();

        if (password == null || password.isEmpty()) {
            result.setValid(false);
            result.addError("密码不能为空");
            return result;
        }

        if (password.length() < 8) {
            result.addError("密码长度至少8位");
        }

        if (password.length() > 32) {
            result.addError("密码长度不能超过32位");
        }

        if (!password.matches(".*[a-z].*")) {
            result.addError("密码必须包含小写字母");
        }

        if (!password.matches(".*[A-Z].*")) {
            result.addError("密码必须包含大写字母");
        }

        if (!password.matches(".*\\d.*")) {
            result.addError("密码必须包含数字");
        }

        if (!password.matches(".*[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>/?].*")) {
            result.addError("密码必须包含特殊字符");
        }

        // 检查常见弱密码
        if (isCommonPassword(password)) {
            result.addError("密码过于简单，请使用更复杂的密码");
        }

        result.setValid(result.getErrors().isEmpty());
        result.setStrength(checkStrength(password));

        return result;
    }

    /**
     * 检查是否是常见弱密码
     */
    private static boolean isCommonPassword(String password) {
        String[] commonPasswords = {
            "password", "123456", "12345678", "qwerty", "abc123",
            "monkey", "1234567", "letmein", "trustno1", "dragon",
            "baseball", "iloveyou", "master", "sunshine", "ashley",
            "admin123", "admin", "root", "password123", "pass123"
        };

        String lowerPassword = password.toLowerCase();
        for (String common : commonPasswords) {
            if (lowerPassword.equals(common) || lowerPassword.contains(common)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 密码强度枚举
     */
    public enum PasswordStrength {
        WEAK("弱", 1),
        MEDIUM("中", 2),
        STRONG("强", 3),
        VERY_STRONG("非常强", 4);

        private final String description;
        private final int level;

        PasswordStrength(String description, int level) {
            this.description = description;
            this.level = level;
        }

        public String getDescription() {
            return description;
        }

        public int getLevel() {
            return level;
        }
    }

    /**
     * 密码验证结果
     */
    public static class PasswordValidationResult {
        private boolean valid;
        private PasswordStrength strength;
        private java.util.List<String> errors = new java.util.ArrayList<>();

        public boolean isValid() {
            return valid;
        }

        public void setValid(boolean valid) {
            this.valid = valid;
        }

        public PasswordStrength getStrength() {
            return strength;
        }

        public void setStrength(PasswordStrength strength) {
            this.strength = strength;
        }

        public java.util.List<String> getErrors() {
            return errors;
        }

        public void addError(String error) {
            this.errors.add(error);
        }

        public String getErrorMessage() {
            return String.join("; ", errors);
        }
    }
}
