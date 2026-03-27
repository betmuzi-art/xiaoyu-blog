package com.xiao.yu.admin.dto.request;

import lombok.Data;

/**
 * 角色管理请求DTO
 */
@Data
public class RoleManageDto {
    /**
     * 角色代码
     */
    private String code;

    /**
     * 角色名称
     */
    private String name;

    /**
     * 角色描述
     */
    private String description;

    /**
     * 数据权限范围
     */
    private Integer dataScope;
}
