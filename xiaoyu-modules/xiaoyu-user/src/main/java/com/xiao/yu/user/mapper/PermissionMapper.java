package com.xiao.yu.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiao.yu.user.entity.Permission;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 权限 Mapper 接口（参考若依 SysMenuMapper）
 */
@Mapper
public interface PermissionMapper extends BaseMapper<Permission> {

    /**
     * 根据用户ID查询该用户拥有的所有权限代码（仅启用状态）
     * 通过 user_role -> role_permission -> permission 三表关联
     */
    @Select("SELECT DISTINCT p.code FROM tb_permission p " +
            "INNER JOIN tb_role_permission rp ON rp.permission_id = p.id " +
            "INNER JOIN tb_user_role ur ON ur.role_id = rp.role_id " +
            "INNER JOIN tb_role r ON r.id = ur.role_id " +
            "WHERE ur.user_id = #{userId} " +
            "AND (p.status IS NULL OR p.status = 1) " +
            "AND (r.status IS NULL OR r.status = 1)")
    List<String> selectPermissionCodesByUserId(@Param("userId") Long userId);

    /**
     * 根据角色ID查询权限ID列表
     */
    @Select("SELECT permission_id FROM tb_role_permission WHERE role_id = #{roleId}")
    List<Long> selectPermissionIdsByRoleId(@Param("roleId") Long roleId);

    /**
     * 根据权限类型查询权限列表
     */
    @Select("SELECT * FROM tb_permission WHERE perm_type = #{permType} " +
            "AND (status IS NULL OR status = 1) ORDER BY sort_order")
    List<Permission> selectByPermType(@Param("permType") Integer permType);
}
