package com.xiao.yu.common.utils;

/**
 * 参数校验工具类
 *
 * @deprecated 已废弃，请使用 {@link InputValidator} 替代
 * @author xiaoyu
 */
@Deprecated
public class ValidationUtils {

    private ValidationUtils() {
        throw new UnsupportedOperationException("工具类不允许实例化");
    }

    /**
     * 校验分页参数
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
     */
    public static void validateUserId(Long userId) {
        if (userId == null || userId <= 0) {
            throw new IllegalArgumentException("用户ID无效");
        }
    }
    
    /**
     * 校验ID
     */
    public static void validateId(Long id, String fieldName) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException(fieldName + "无效");
        }
    }
    
    /**
     * 校验字符串不为空
     */
    public static void validateNotEmpty(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldName + "不能为空");
        }
    }
    
    /**
     * 校验字符串长度
     */
    public static void validateLength(String value, int maxLength, String fieldName) {
        if (value != null && value.length() > maxLength) {
            throw new IllegalArgumentException(fieldName + "长度不能超过" + maxLength + "字符");
        }
    }
    
    /**
     * 校验两个ID不相同
     */
    public static void validateNotSame(Long id1, Long id2, String message) {
        if (id1 != null && id1.equals(id2)) {
            throw new IllegalArgumentException(message);
        }
    }
    
    /**
     * 校验对象不为空
     */
    public static void validateNotNull(Object obj, String fieldName) {
        if (obj == null) {
            throw new IllegalArgumentException(fieldName + "不能为空");
        }
    }
    
    /**
     * 校验布尔条件
     */
    public static void validateTrue(boolean condition, String message) {
        if (!condition) {
            throw new IllegalArgumentException(message);
        }
    }
    
    /**
     * 校验邮箱格式
     */
    public static void validateEmail(String email) {
        if (email != null && !email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {
            throw new IllegalArgumentException("邮箱格式不正确");
        }
    }
    
    /**
     * 校验手机号格式
     */
    public static void validatePhone(String phone) {
        if (phone != null && !phone.matches("^1[3-9]\\d{9}$")) {
            throw new IllegalArgumentException("手机号格式不正确");
        }
    }
}