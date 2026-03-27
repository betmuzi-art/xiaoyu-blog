package com.xiao.yu.user.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 角色实体类（参考若依 SysRole）
 * 对应数据库表: tb_role
 */
@Data
@TableName("tb_role")
public class Role {
    
    @TableId(type = IdType.AUTO)
    private Long id;
    
    /** 角色代码（如 ROLE_ADMIN, ROLE_USER） */
    private String code;
    
    /** 角色名称（如 管理员, 普通用户） */
    private String name;
    
    /** 角色描述 */
    private String description;

    /** 状态：0=停用, 1=启用 */
    private Integer status;

    /** 排序 */
    private Integer sortOrder;

    /** 数据范围：1=全部, 2=仅本人 */
    private Integer dataScope;
    
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
