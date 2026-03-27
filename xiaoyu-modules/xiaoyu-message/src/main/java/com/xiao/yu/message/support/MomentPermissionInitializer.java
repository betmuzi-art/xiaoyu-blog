package com.xiao.yu.message.support;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiao.yu.user.entity.Permission;
import com.xiao.yu.user.entity.RolePermission;
import com.xiao.yu.user.mapper.PermissionMapper;
import com.xiao.yu.user.mapper.RolePermissionMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class MomentPermissionInitializer {

    public static final String MOMENT_CREATE_PERMISSION = "moment:create";

    private static final String SOURCE_PERMISSION_CODE = "message:create";
    private static final String PERMISSION_NAME = "发布说说";
    private static final String PERMISSION_GROUP = "说说管理";
    private static final String DESCRIPTION = "允许用户发布说说";
    private static final int PERM_TYPE_ACTION = 2;
    private static final long TOP_LEVEL_PARENT_ID = 0L;
    private static final int STATUS_ENABLED = 1;
    private static final int SORT_ORDER = 13;

    private final PermissionMapper permissionMapper;
    private final RolePermissionMapper rolePermissionMapper;

    private final Object initMonitor = new Object();

    private volatile boolean initialized;

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        ensureInitialized();
    }

    public void ensureInitialized() {
        if (initialized) {
            return;
        }
        synchronized (initMonitor) {
            if (initialized) {
                return;
            }

            Permission existingPermission = findByCode(MOMENT_CREATE_PERMISSION);
            if (existingPermission != null) {
                initialized = true;
                log.info("[MomentPermissionInitializer] 已确认 {} 存在", MOMENT_CREATE_PERMISSION);
                return;
            }

            Permission permission = new Permission();
            permission.setCode(MOMENT_CREATE_PERMISSION);
            permission.setName(PERMISSION_NAME);
            permission.setGroupName(PERMISSION_GROUP);
            permission.setPermType(PERM_TYPE_ACTION);
            permission.setParentId(TOP_LEVEL_PARENT_ID);
            permission.setStatus(STATUS_ENABLED);
            permission.setDescription(DESCRIPTION);
            permission.setSortOrder(SORT_ORDER);
            permissionMapper.insert(permission);

            copyRolePermissionsFromMessageCreate(permission.getId());

            initialized = true;
            log.info("[MomentPermissionInitializer] 已初始化权限 {}", MOMENT_CREATE_PERMISSION);
        }
    }

    private Permission findByCode(String code) {
        return permissionMapper.selectOne(
                new LambdaQueryWrapper<Permission>()
                        .eq(Permission::getCode, code)
                        .last("LIMIT 1"));
    }

    private void copyRolePermissionsFromMessageCreate(Long targetPermissionId) {
        Permission sourcePermission = findByCode(SOURCE_PERMISSION_CODE);
        if (sourcePermission == null) {
            log.warn("[MomentPermissionInitializer] 未找到源权限 {}，跳过角色权限复制", SOURCE_PERMISSION_CODE);
            return;
        }

        List<RolePermission> sourceMappings = rolePermissionMapper.selectList(
                new LambdaQueryWrapper<RolePermission>()
                        .eq(RolePermission::getPermissionId, sourcePermission.getId()));

        if (sourceMappings.isEmpty()) {
            log.info("[MomentPermissionInitializer] 源权限 {} 暂无角色绑定，等待管理员后续分配", SOURCE_PERMISSION_CODE);
            return;
        }

        Set<Long> roleIds = sourceMappings.stream()
                .map(RolePermission::getRoleId)
                .collect(Collectors.toSet());

        for (Long roleId : roleIds) {
            RolePermission targetMapping = new RolePermission();
            targetMapping.setRoleId(roleId);
            targetMapping.setPermissionId(targetPermissionId);
            rolePermissionMapper.insert(targetMapping);
        }

        log.info("[MomentPermissionInitializer] 已复制 {} 个角色到权限 {}", roleIds.size(), MOMENT_CREATE_PERMISSION);
    }
}