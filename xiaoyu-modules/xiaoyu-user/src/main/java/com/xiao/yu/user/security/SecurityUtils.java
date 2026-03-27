package com.xiao.yu.user.security;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.exception.NotLoginException;

/**
 * Sa-Token 安全工具类
 * 用于获取当前登录用户信息
 * 
 * 使用示例：
 * <pre>
 * // 获取当前用户ID
 * Long userId = SecurityUtils.getCurrentUserId();
 * 
 * // 获取当前用户名
 * String username = SecurityUtils.getCurrentUsername();
 * 
 * // 检查是否已登录
 * boolean isAuthenticated = SecurityUtils.isAuthenticated();
 * </pre>
 */
public class SecurityUtils {

    private SecurityUtils() {
        throw new UnsupportedOperationException("工具类不允许实例化");
    }

    /**
     * 获取当前登录用户的 ID
     * 
     * @return 用户ID，如果未登录返回 null
     */
    public static Long getCurrentUserId() {
        try {
            return StpUtil.getLoginIdAsLong();
        } catch (NotLoginException e) {
            return null;
        }
    }

    /**
     * 获取当前登录用户的用户名
     * 
     * @return 用户名，如果未登录返回 null
     */
    public static String getCurrentUsername() {
        try {
            return (String) StpUtil.getSession().get("username");
        } catch (NotLoginException e) {
            return null;
        }
    }

    /**
     * 检查用户是否已认证（已登录）
     * 
     * @return true 如果已登录，false 如果未登录
     */
    public static boolean isAuthenticated() {
        return StpUtil.isLogin();
    }

    /**
     * 检查当前用户是否拥有指定角色
     * 
     * @param role 角色名称（不需要 ROLE_ 前缀）
     * @return true 如果拥有该角色，false 如果没有
     */
    public static boolean hasRole(String role) {
        String roleWithPrefix = role.startsWith("ROLE_") ? role : "ROLE_" + role;
        return StpUtil.hasRole(roleWithPrefix);
    }

    /**
     * 检查当前用户是否拥有指定权限
     * 
     * @param permission 权限名称
     * @return true 如果拥有该权限，false 如果没有
     */
    public static boolean hasPermission(String permission) {
        return StpUtil.hasPermission(permission);
    }

    /**
     * 检查指定用户ID是否为当前登录用户
     * 
     * @param userId 要检查的用户ID
     * @return true 如果是当前用户，false 如果不是
     */
    public static boolean isCurrentUser(Long userId) {
        if (userId == null) {
            return false;
        }
        Long currentUserId = getCurrentUserId();
        return userId.equals(currentUserId);
    }
}
