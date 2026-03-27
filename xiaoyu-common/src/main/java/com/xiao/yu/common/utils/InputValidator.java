package com.xiao.yu.common.utils;

import java.util.regex.Pattern;

/**
 * 统一验证工具类
 * 整合输入验证、参数校验、格式验证等功能
 *
 * 功能包括：
 * 1. 格式验证：用户名、昵称、密码、邮箱、手机号
 * 2. 参数校验：ID、分页参数、字符串长度等
 * 3. XSS 防护：HTML 特殊字符转义与消息内容清理
 *
 * 注意：SQL 注入防护应依赖 MyBatis 参数化查询（#{}），不在应用层做正则过滤
 *
 * @author xiaoyu
 * @since 1.0
 */
public class InputValidator {

    private InputValidator() {
        throw new UnsupportedOperationException("工具类不允许实例化");
    }

    // 用户名正则：只允许字母、数字、下划线，4-20位
    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[a-zA-Z0-9_]{4,20}$");

    // 昵称正则：允许中文、字母、数字、空格、常见标点，2-20位（支持 emoji）
    private static final Pattern NICKNAME_PATTERN = Pattern.compile("^[\\u4e00-\\u9fa5a-zA-Z0-9\\s\\p{P}\\p{So}]{2,20}$");

    // 密码正则：至少包含字母和数字，支持常见特殊字符，6-20位
    private static final Pattern PASSWORD_PATTERN = Pattern.compile("^(?=.*[A-Za-z])(?=.*\\d)[A-Za-z\\d@$!%*#?&_\\-+=.,;:()\\[\\]{}]{6,20}$");

    // 邮箱正则
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    // 手机号正则（中国大陆）
    private static final Pattern PHONE_PATTERN = Pattern.compile("^1[3-9]\\d{9}$");

    /**
     * 验证用户名
     * @param username 用户名
     * @throws IllegalArgumentException 如果验证失败
     */
    public static void validateUsername(String username) {
        if (username == null || username.isEmpty()) {
            throw new IllegalArgumentException("用户名不能为空");
        }
        if (!USERNAME_PATTERN.matcher(username).matches()) {
            throw new IllegalArgumentException("用户名只能包含字母、数字、下划线，长度4-20位");
        }
    }

    /**
     * 验证昵称
     * @param nickname 昵称
     * @throws IllegalArgumentException 如果验证失败
     */
    public static void validateNickname(String nickname) {
        if (nickname == null || nickname.isEmpty()) {
            throw new IllegalArgumentException("昵称不能为空");
        }
        if (!NICKNAME_PATTERN.matcher(nickname).matches()) {
            throw new IllegalArgumentException("昵称只能包含中文、字母、数字、空格及常见标点，长度2-20位");
        }
    }

    /**
     * 验证密码
     * @param password 密码
     * @throws IllegalArgumentException 如果验证失败
     */
    public static void validatePassword(String password) {
        if (password == null || password.isEmpty()) {
            throw new IllegalArgumentException("密码不能为空");
        }
        if (!PASSWORD_PATTERN.matcher(password).matches()) {
            throw new IllegalArgumentException("密码必须包含字母和数字，支持常见特殊字符，长度6-20位");
        }
    }

    /**
     * 验证邮箱
     * @param email 邮箱
     * @throws IllegalArgumentException 如果验证失败
     */
    public static void validateEmail(String email) {
        if (email == null || email.isEmpty()) {
            throw new IllegalArgumentException("邮箱不能为空");
        }
        if (!EMAIL_PATTERN.matcher(email).matches()) {
            throw new IllegalArgumentException("邮箱格式不正确");
        }
    }

    /**
     * 验证手机号
     * @param phone 手机号
     * @throws IllegalArgumentException 如果验证失败
     */
    public static void validatePhone(String phone) {
        if (phone == null || phone.isEmpty()) {
            throw new IllegalArgumentException("手机号不能为空");
        }
        if (!PHONE_PATTERN.matcher(phone).matches()) {
            throw new IllegalArgumentException("手机号格式不正确");
        }
    }

    /**
     * 转义 HTML 特殊字符，防止 XSS 攻击
     * @param content 内容
     * @return 处理后的内容
     */
    public static String sanitizeHtml(String content) {
        if (content == null) {
            return null;
        }
        return content.replace("&", "&amp;")
                     .replace("<", "&lt;")
                     .replace(">", "&gt;")
                     .replace("\"", "&quot;")
                     .replace("'", "&#x27;")
                     .replace("/", "&#x2F;");
    }

    /**
     * 清理消息内容（移除 HTML 标签并转义特殊字符）
     * @param content 消息内容
     * @return 处理后的内容
     */
    public static String sanitizeMessage(String content) {
        if (content == null) {
            return null;
        }
        // 1. 移除 HTML 标签
        String cleaned = content.replaceAll("<[^>]*>", "");
        // 2. 转义特殊字符
        return sanitizeHtml(cleaned);
    }

    /**
     * 验证内容长度
     * @param content 内容
     * @param minLength 最小长度
     * @param maxLength 最大长度
     * @param fieldName 字段名称
     * @throws IllegalArgumentException 如果验证失败
     */
    public static void validateLength(String content, int minLength, int maxLength, String fieldName) {
        if (content == null || content.isEmpty()) {
            throw new IllegalArgumentException(fieldName + "不能为空");
        }
        int length = content.length();
        if (length < minLength) {
            throw new IllegalArgumentException(fieldName + "长度不能少于" + minLength + "个字符");
        }
        if (length > maxLength) {
            throw new IllegalArgumentException(fieldName + "长度不能超过" + maxLength + "个字符");
        }
    }

    // ========== 以下方法来自 ValidationUtils 的合并 ==========

    /**
     * 校验分页参数
     *
     * @param page 页码
     * @param size 每页大小
     * @throws IllegalArgumentException 如果验证失败
     */
    public static void validatePagination(Integer page, Integer size) {
        if (page == null || page <= 0) {
            throw new IllegalArgumentException("页码必须大于0");
        }
        if (size == null || size <= 0) {
            throw new IllegalArgumentException("每页大小必须大于0");
        }
        if (size > 100) {
            throw new IllegalArgumentException("每页大小不能超过100");
        }
    }

    /**
     * 校验用户ID
     *
     * @param userId 用户ID
     * @throws IllegalArgumentException 如果验证失败
     */
    public static void validateUserId(Long userId) {
        validateId(userId, "用户ID");
    }

    /**
     * 校验ID
     *
     * @param id        ID值
     * @param fieldName 字段名称
     * @throws IllegalArgumentException 如果验证失败
     */
    public static void validateId(Long id, String fieldName) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException(fieldName + "无效");
        }
    }

    /**
     * 校验字符串不为空
     *
     * @param value     字符串值
     * @param fieldName 字段名称
     * @throws IllegalArgumentException 如果验证失败
     */
    public static void validateNotEmpty(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldName + "不能为空");
        }
    }

    /**
     * 校验字符串最大长度
     *
     * @param value     字符串值
     * @param maxLength 最大长度
     * @param fieldName 字段名称
     * @throws IllegalArgumentException 如果验证失败
     */
    public static void validateMaxLength(String value, int maxLength, String fieldName) {
        if (value != null && value.length() > maxLength) {
            throw new IllegalArgumentException(fieldName + "长度不能超过" + maxLength + "字符");
        }
    }

    /**
     * 校验两个ID不相同
     *
     * @param id1     第一个ID
     * @param id2     第二个ID
     * @param message 错误信息
     * @throws IllegalArgumentException 如果两个ID相同
     */
    public static void validateNotSame(Long id1, Long id2, String message) {
        if (id1 != null && id1.equals(id2)) {
            throw new IllegalArgumentException(message);
        }
    }

    /**
     * 校验对象不为空
     *
     * @param obj       对象
     * @param fieldName 字段名称
     * @throws IllegalArgumentException 如果对象为空
     */
    public static void validateNotNull(Object obj, String fieldName) {
        if (obj == null) {
            throw new IllegalArgumentException(fieldName + "不能为空");
        }
    }

    /**
     * 校验布尔条件
     *
     * @param condition 条件
     * @param message   错误信息
     * @throws IllegalArgumentException 如果条件为 false
     */
    public static void validateTrue(boolean condition, String message) {
        if (!condition) {
            throw new IllegalArgumentException(message);
        }
    }
}