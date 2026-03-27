package com.xiao.yu.common.utils;

import lombok.extern.slf4j.Slf4j;

import java.util.regex.Pattern;

/**
 * 安全日志工具类
 * 自动脱敏敏感信息（手机号、邮箱、密码等）
 */
@Slf4j
public class SecureLogger {

    // 手机号正则：138****5678
    private static final Pattern PHONE_PATTERN = Pattern.compile("(\\d{3})\\d{4}(\\d{4})");
    
    // 邮箱正则：abc***@example.com
    private static final Pattern EMAIL_PATTERN = Pattern.compile("([\\w]{1,3})[\\w]+(@[\\w]+\\.[\\w]+)");
    
    // 密码正则：password=xxx, pwd=xxx
    private static final Pattern PASSWORD_PATTERN = Pattern.compile(
        "(password|pwd|pass|token|secret|key)\\s*[=:]\\s*[^&\\s,;]+", 
        Pattern.CASE_INSENSITIVE
    );
    
    // 身份证号正则：前3位和后4位保留
    private static final Pattern ID_CARD_PATTERN = Pattern.compile("(\\d{3})\\d{11}(\\d{4})");

    /**
     * 脱敏日志输出 - INFO 级别
     */
    public static void info(String message, Object... args) {
        String sanitized = sanitizeLog(formatMessage(message, args));
        log.info(sanitized);
    }

    /**
     * 脱敏日志输出 - DEBUG 级别
     */
    public static void debug(String message, Object... args) {
        String sanitized = sanitizeLog(formatMessage(message, args));
        log.debug(sanitized);
    }

    /**
     * 脱敏日志输出 - WARN 级别
     */
    public static void warn(String message, Object... args) {
        String sanitized = sanitizeLog(formatMessage(message, args));
        log.warn(sanitized);
    }

    /**
     * 脱敏日志输出 - ERROR 级别
     */
    public static void error(String message, Object... args) {
        String sanitized = sanitizeLog(formatMessage(message, args));
        log.error(sanitized);
    }

    /**
     * 脱敏日志输出 - ERROR 级别（带异常）
     */
    public static void error(String message, Throwable throwable, Object... args) {
        String sanitized = sanitizeLog(formatMessage(message, args));
        log.error(sanitized, throwable);
    }

    /**
     * 格式化消息
     */
    private static String formatMessage(String message, Object... args) {
        if (args == null || args.length == 0) {
            return message;
        }
        
        try {
            return String.format(message, args);
        } catch (Exception e) {
            // 如果格式化失败，返回原始消息
            return message;
        }
    }

    /**
     * 日志脱敏
     */
    private static String sanitizeLog(String message) {
        if (message == null || message.isEmpty()) {
            return message;
        }

        String sanitized = message;

        // 1. 手机号脱敏：138****5678
        sanitized = PHONE_PATTERN.matcher(sanitized).replaceAll("$1****$2");

        // 2. 邮箱脱敏：abc***@example.com
        sanitized = EMAIL_PATTERN.matcher(sanitized).replaceAll("$1***$2");

        // 3. 密码脱敏：password=******
        sanitized = PASSWORD_PATTERN.matcher(sanitized).replaceAll("$1=******");

        // 4. 身份证号脱敏：123***********4567
        sanitized = ID_CARD_PATTERN.matcher(sanitized).replaceAll("$1***********$2");

        return sanitized;
    }

    /**
     * 手动脱敏手机号
     * @deprecated 使用 {@link DesensitizeUtils#phone(String)} 代替
     */
    @Deprecated
    public static String desensitizePhone(String phone) {
        return DesensitizeUtils.phone(phone);
    }

    /**
     * 手动脱敏邮箱
     * @deprecated 使用 {@link DesensitizeUtils#email(String)} 代替
     */
    @Deprecated
    public static String desensitizeEmail(String email) {
        return DesensitizeUtils.email(email);
    }

    /**
     * 手动脱敏身份证号
     * @deprecated 使用 {@link DesensitizeUtils#idCard(String)} 代替
     */
    @Deprecated
    public static String desensitizeIdCard(String idCard) {
        return DesensitizeUtils.idCard(idCard);
    }
}
