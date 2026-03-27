package com.xiao.yu.social.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 好友关系实体类
 */
@Data
@TableName("tb_friend")
public class Friend {
    
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long friendId;
    private Integer status;
    private String remark;
    
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
    
    // ==================== 非数据库字段（用于 JOIN 查询） ====================
    
    @TableField(exist = false)
    private String nickname;
    
    @TableField(exist = false)
    private String avatarUrl;
    
    @TableField(exist = false)
    private String avatarColor;
    
    @TableField(exist = false)
    private String signature;
}
