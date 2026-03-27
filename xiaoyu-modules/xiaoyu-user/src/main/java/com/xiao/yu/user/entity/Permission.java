package com.xiao.yu.user.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 权限定义实体类（参考若依 SysMenu）
 * 对应数据库表: tb_permission
 */
@Data
@TableName("tb_permission")
public class Permission {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 权限代码（如 article:publish, system:user:list） */
    private String code;

    /** 权限名称 */
    private String name;

    /** 权限分组 */
    private String groupName;

    /** 权限类型：0=目录, 1=菜单, 2=按钮/操作 */
    private Integer permType;

    /** 父权限ID（0表示顶级） */
    private Long parentId;

    /** 状态：0=停用, 1=启用 */
    private Integer status;

    /** 权限描述 */
    private String description;

    /** 排序 */
    private Integer sortOrder;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
