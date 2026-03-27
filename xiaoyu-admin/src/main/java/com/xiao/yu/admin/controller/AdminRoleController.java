package com.xiao.yu.admin.controller;

import com.xiao.yu.admin.dto.request.RoleManageDto;
import com.xiao.yu.admin.service.AdminRoleService;
import com.xiao.yu.common.result.Result;
import com.xiao.yu.framework.web.BaseController;
import com.xiao.yu.user.entity.Permission;
import com.xiao.yu.user.entity.Role;
import com.xiao.yu.user.service.PermissionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 管理端角色管理控制器
 * 负责角色的增删改查、权限分配等功能
 */
@Slf4j
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminRoleController extends BaseController {

    private final AdminRoleService adminRoleService;
    private final PermissionService permissionService;

    /**
     * 获取所有角色列表（用于下拉选择）
     * @return 角色列表
     */
    @GetMapping("/roles")
    public Result<List<Role>> getRoleList() {
        return Result.success(adminRoleService.getRoleList());
    }

    /**
     * 新增角色
     * @param dto 角色信息
     * @return 创建结果
     */
    @PostMapping("/roles")
    public Result<Void> createRole(@RequestBody RoleManageDto dto) {
        adminRoleService.createRole(dto);
        return Result.success(null);
    }

    /**
     * 更新角色信息
     * @param roleId 角色ID
     * @param dto 角色信息
     * @return 更新结果
     */
    @PutMapping("/roles/{roleId}")
    public Result<Void> updateRole(@PathVariable Long roleId, @RequestBody RoleManageDto dto) {
        adminRoleService.updateRole(roleId, dto);
        return Result.success(null);
    }

    /**
     * 修改角色状态（启用/停用）
     * @param roleId 角色ID
     * @param body 状态信息
     * @return 修改结果
     */
    @PutMapping("/roles/{roleId}/status")
    public Result<Void> changeRoleStatus(@PathVariable Long roleId, @RequestBody Map<String, Integer> body) {
        Integer status = body.get("status");
        adminRoleService.changeRoleStatus(roleId, status);
        return Result.success(null);
    }

    /**
     * 删除角色（不允许删除内置角色）
     * @param roleId 角色ID
     * @return 删除结果
     */
    @DeleteMapping("/roles/{roleId}")
    public Result<Void> deleteRole(@PathVariable Long roleId) {
        adminRoleService.deleteRole(roleId);
        return Result.success(null);
    }

    /**
     * 获取所有权限列表（按分组归类）
     * @return 权限列表
     */
    @GetMapping("/permissions")
    public Result<Map<String, List<Permission>>> getPermissions() {
        return Result.success(permissionService.getPermissionsByGroup());
    }

    /**
     * 获取指定角色的权限ID列表
     * @param roleId 角色ID
     * @return 权限ID列表
     */
    @GetMapping("/roles/{roleId}/permissions")
    public Result<List<Long>> getRolePermissions(@PathVariable Long roleId) {
        return Result.success(adminRoleService.getRolePermissions(roleId));
    }

    /**
     * 设置角色的权限（全量替换）
     * @param roleId 角色ID
     * @param body 权限信息
     * @return 设置结果
     */
    @PutMapping("/roles/{roleId}/permissions")
    public Result<Void> setRolePermissions(@PathVariable Long roleId,
                                           @RequestBody Map<String, List<Long>> body) {
        List<Long> permissionIds = body.get("permissionIds");
        adminRoleService.setRolePermissions(roleId, permissionIds);
        return Result.success(null);
    }
}
