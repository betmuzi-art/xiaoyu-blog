package com.xiao.yu.user.service;

import com.xiao.yu.user.entity.Permission;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 权限服务接口（参考若依框架 ISysPermissionService）
 */
public interface PermissionService {
    List<Permission> getAllPermissions();
    List<String> getUserPermissions(Long userId);
    Set<String> getUserPermissionSet(Long userId);
    boolean hasPermission(Long userId, String permissionCode);
    boolean hasAnyPermission(Long userId, String... permissionCodes);
    List<Long> getRolePermissionIds(Long roleId);
    void setRolePermissions(Long roleId, List<Long> permissionIds);
    Map<String, List<Permission>> getPermissionsByGroup();
    void clearUserPermissionCache(Long userId);
    void clearAllPermissionCache();
}
