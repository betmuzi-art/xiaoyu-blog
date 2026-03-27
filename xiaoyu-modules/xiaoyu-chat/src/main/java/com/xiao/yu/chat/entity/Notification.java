package com.xiao.yu.chat.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 通知实体类
 */
@Data
@TableName("tb_notification")
public class Notification {
    @TableId(type = IdType.AUTO)
    private Long id;
    
    /**
     * 接收通知的用户ID
     */
    private Long userId;
    
    /**
     * 触发通知的用户ID
     */
    private Long fromUserId;
    
    /**
     * 触发通知的用户昵称
     */
    private String fromUserNickname;
    
    /**
     * 通知类型：LIKE, COMMENT
     */
    private String type;
    
    /**
     * 相关的消息ID
     */
    private Long messageId;
    
    /**
     * 消息内容（截取前50字符）
     */
    private String messageContent;
    
    /**
     * 评论内容（如果是评论通知）
     */
    private String commentContent;
    
    /**
     * 是否已读
     */
    private Boolean isRead;
    
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
