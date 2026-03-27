package com.xiao.yu.chat.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 会话实体类
 * 用于记录最近联系人和未读消息数
 */
@Data
@TableName("tb_chat_session")
public class ChatSession {
    
    @TableId(type = IdType.AUTO)
    private Long id;
    
    /**
     * 用户ID
     */
    private Long userId;
    
    /**
     * 目标ID（私聊为好友ID，群聊为群ID）
     */
    private Long targetId;
    
    /**
     * 会话类型: PRIVATE-私聊, GROUP-群聊
     */
    private String sessionType;
    
    /**
     * 最后一条消息ID
     */
    private Long lastMessageId;
    
    /**
     * 最后一条消息内容（用于显示）
     */
    private String lastMessageContent;
    
    /**
     * 最后一条消息时间
     */
    private LocalDateTime lastMessageTime;
    
    /**
     * 未读消息数
     */
    private Integer unreadCount;
    
    /**
     * 是否置顶: 0-否, 1-是
     */
    private Boolean isTop;
    
    /**
     * 是否免打扰: 0-否, 1-是
     */
    private Boolean isMuted;
    
    /**
     * 创建时间
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    
    /**
     * 更新时间
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
