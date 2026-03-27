package com.xiao.yu.social.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 好友申请实体类
 */
@Data
@TableName("tb_friend_request")
public class FriendRequest {
    
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long fromUserId;
    private Long toUserId;
    private String message;
    private Integer status;
    
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
    
    @TableField(exist = false)
    private String fromUserNickname;
    
    @TableField(exist = false)
    private String toUserNickname;
    
    @TableField(exist = false)
    private String avatarUrl;
    
    @TableField(exist = false)
    private String avatarColor;
}
