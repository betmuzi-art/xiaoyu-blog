package com.xiao.yu.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiao.yu.admin.dto.request.RoleManageDto;
import com.xiao.yu.common.exception.BusinessException;
import com.xiao.yu.user.entity.Role;
import com.xiao.yu.user.entity.RolePermission;
import com.xiao.yu.user.entity.UserRole;
import com.xiao.yu.user.mapper.RoleMapper;
import com.xiao.yu.user.mapper.RolePermissionMapper;
import com.xiao.yu.user.mapper.UserRoleMapper;
import com.xiao.yu.user.service.PermissionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;

/**
 * 管理端角色服务
 * 约定：本层只返回业务数据或抛出 BusinessException，不直接包装 Result
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminRoleService {

    private final RoleMapper roleMapper;
    private final RolePermissionMapper rolePermissionMapper;
    private final UserRoleMapper userRoleMapper;
    private final PermissionService permissionService;

    /**
     * 获取角色列表
     * @return 角色列表
     */
    public List<Role> getRoleList() {
        return roleMapper.selectList(null);
    }

    /**
     * 创建角色
     * 会自动补全 ROLE_ 前缀并校验角色编码唯一性
     * @param dto 角色信息
     */
    @Transactional(rollbackFor = Exception.class)
    public void createRole(RoleManageDto dto) {
        if (dto.getCode() == null || dto.getCode().trim().isEmpty()
                || dto.getName() == null || dto.getName().trim().isEmpty()) {
            throw new BusinessException("角色代码和名称不能为空");
        }

        String code = dto.getCode();
        if (!code.startsWith("ROLE_")) {
            code = "ROLE_" + code;
        }

        Role existing = roleMapper.selectOne(new LambdaQueryWrapper<Role>().eq(Role::getCode, code));
        if (existing != null) {
            throw new BusinessException("角色代码已存在");
        }

        Role role = new Role();
        role.setCode(code.trim());
        role.setName(dto.getName().trim());
        role.setDescription(dto.getDescription());
        roleMapper.insert(role);
    }

    /**
     * 更新角色基本信息，并清空权限缓存
     * @param roleId 角色ID
     * @param dto 角色信息
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateRole(Long roleId, RoleManageDto dto) {
        Role role = roleMapper.selectById(roleId);
        if (role == null) {
            throw new BusinessException("角色不存在");
        }

        if (dto.getName() != null && !dto.getName().trim().isEmpty()) {
            role.setName(dto.getName());
        }
        if (dto.getDescription() != null) {
            role.setDescription(dto.getDescription());
        }
        if (dto.getDataScope() != null) {
            role.setDataScope(dto.getDataScope());
        }

        roleMapper.updateById(role);
        permissionService.clearAllPermissionCache();
    }

    /**
     * 修改角色状态
     * 内置角色（ROLE_USER / ROLE_ADMIN）禁止修改状态
     * @param roleId 角色ID
     * @param status 状态值
     */
    @Transactional(rollbackFor = Exception.class)
    public void changeRoleStatus(Long roleId, Integer status) {
        Role role = roleMapper.selectById(roleId);
        if (role == null) {
            throw new BusinessException("角色不存在");
        }
        if ("ROLE_USER".equals(role.getCode()) || "ROLE_ADMIN".equals(role.getCode())) {
            throw new BusinessException("不能修改内置角色状态");
        }
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException("无效的状态值");
        }

        role.setStatus(status);
        roleMapper.updateById(role);
        permissionService.clearAllPermissionCache();
    }

    /**
     * 删除角色并级联清理角色-权限、用户-角色关联
     * 内置角色（ROLE_USER / ROLE_ADMIN）禁止删除
     * @param roleId 角色ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteRole(Long roleId) {
        Role role = roleMapper.selectById(roleId);
        if (role == null) {
            throw new BusinessException("角色不存在");
        }
        if ("ROLE_USER".equals(role.getCode()) || "ROLE_ADMIN".equals(role.getCode())) {
            throw new BusinessException("不能删除内置角色");
        }

        rolePermissionMapper.delete(
                new LambdaQueryWrapper<RolePermission>().eq(RolePermission::getRoleId, roleId));

        userRoleMapper.delete(
                new LambdaQueryWrapper<UserRole>().eq(UserRole::getRoleId, roleId));

        roleMapper.deleteById(roleId);
        permissionService.clearAllPermissionCache();
    }

    /**
     * 获取角色拥有的权限 ID 列表
     * @param roleId 角色ID
     * @return 权限ID列表
     */
    public List<Long> getRolePermissions(Long roleId) {
        return permissionService.getRolePermissionIds(roleId);
    }

    /**
     * 全量覆盖角色权限
     * @param roleId 角色ID
     * @param permissionIds 权限ID列表
     */
    @Transactional(rollbackFor = Exception.class)
    public void setRolePermissions(Long roleId, List<Long> permissionIds) {
        Role role = roleMapper.selectById(roleId);
        if (role == null) {
            throw new BusinessException("角色不存在");
        }
        if ("ROLE_ADMIN".equals(role.getCode())) {
            throw new BusinessException("内置管理员角色权限不允许修改");
        }
        permissionService.setRolePermissions(roleId,
                permissionIds != null ? permissionIds : Collections.emptyList());
    }
}
