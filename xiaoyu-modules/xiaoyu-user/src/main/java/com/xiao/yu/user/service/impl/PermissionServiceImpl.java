package com.xiao.yu.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiao.yu.user.entity.Permission;
import com.xiao.yu.user.entity.RolePermission;
import com.xiao.yu.user.mapper.PermissionMapper;
import com.xiao.yu.user.mapper.RolePermissionMapper;
import com.xiao.yu.user.service.PermissionService;
import com.xiao.yu.user.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class PermissionServiceImpl implements PermissionService {

    private static final String ALL_PERMISSION = "*:*:*";
    private static final String ADMIN_ROLE = "ROLE_ADMIN";

    private final PermissionMapper permissionMapper;
    private final RolePermissionMapper rolePermissionMapper;
    private final UserService userService;

    public PermissionServiceImpl(PermissionMapper permissionMapper,
                                 RolePermissionMapper rolePermissionMapper,
                                 @org.springframework.context.annotation.Lazy UserService userService) {
        this.permissionMapper = permissionMapper;
        this.rolePermissionMapper = rolePermissionMapper;
        this.userService = userService;
    }

    @Override
    public List<Permission> getAllPermissions() {
        return permissionMapper.selectList(
                new LambdaQueryWrapper<Permission>().orderByAsc(Permission::getSortOrder));
    }

    @Override
    @Cacheable(value = "userPermissions", key = "#userId")
    public List<String> getUserPermissions(Long userId) {
        List<String> roles = userService.getUserRoles(userId);
        if (roles.contains(ADMIN_ROLE)) {
            List<String> perms = getAllPermissions().stream()
                    .map(Permission::getCode).collect(Collectors.toList());
            perms.add(ALL_PERMISSION);
            return perms;
        }
        return permissionMapper.selectPermissionCodesByUserId(userId);
    }

    @Override
    public Set<String> getUserPermissionSet(Long userId) {
        return new HashSet<>(getUserPermissions(userId));
    }

    @Override
    public boolean hasPermission(Long userId, String permissionCode) {
        Set<String> perms = getUserPermissionSet(userId);
        if (perms.contains(ALL_PERMISSION)) return true;
        return perms.contains(permissionCode);
    }

    @Override
    public boolean hasAnyPermission(Long userId, String... permissionCodes) {
        Set<String> perms = getUserPermissionSet(userId);
        if (perms.contains(ALL_PERMISSION)) return true;
        return Arrays.stream(permissionCodes).anyMatch(perms::contains);
    }

    @Override
    public List<Long> getRolePermissionIds(Long roleId) {
        return permissionMapper.selectPermissionIdsByRoleId(roleId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = "userPermissions", allEntries = true)
    public void setRolePermissions(Long roleId, List<Long> permissionIds) {
        rolePermissionMapper.delete(
                new LambdaQueryWrapper<RolePermission>().eq(RolePermission::getRoleId, roleId));
        if (permissionIds != null && !permissionIds.isEmpty()) {
            for (Long permissionId : permissionIds) {
                RolePermission rp = new RolePermission();
                rp.setRoleId(roleId);
                rp.setPermissionId(permissionId);
                rolePermissionMapper.insert(rp);
            }
        }
        log.info("角色[{}]权限已更新，权限数量: {}", roleId, permissionIds != null ? permissionIds.size() : 0);
    }

    @Override
    public Map<String, List<Permission>> getPermissionsByGroup() {
        List<Permission> all = getAllPermissions();
        return all.stream().collect(Collectors.groupingBy(
                Permission::getGroupName, LinkedHashMap::new, Collectors.toList()));
    }

    @Override
    @CacheEvict(value = "userPermissions", key = "#userId")
    public void clearUserPermissionCache(Long userId) {
        log.debug("清除用户[{}]权限缓存", userId);
    }

    @Override
    @CacheEvict(value = "userPermissions", allEntries = true)
    public void clearAllPermissionCache() {
        log.debug("清除所有用户权限缓存");
    }
}
