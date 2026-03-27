package com.xiao.yu.social.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 群成员实体类
 */
@Data
@TableName("tb_group_member")
public class GroupMember {
    
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long groupId;
    private Long userId;
    private String role;
    private String nickname;
    
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime joinTime;
}
