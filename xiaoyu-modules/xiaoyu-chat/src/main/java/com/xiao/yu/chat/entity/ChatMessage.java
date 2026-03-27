package com.xiao.yu.chat.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 聊天消息实体类
 */
@Data
@TableName("tb_chat_message")
public class ChatMessage {
    
    @TableId(type = IdType.AUTO)
    private Long id;
    
    /**
     * 发送者ID
     */
    private Long senderId;
    
    /**
     * 接收者ID（私聊为用户ID，群聊为群ID）
     */
    private Long receiverId;
    
    /**
     * 会话类型: PRIVATE-私聊, GROUP-群聊
     */
    private String sessionType;
    
    /**
     * 消息类型: TEXT-文本, IMAGE-图片, FILE-文件
     */
    private String contentType;
    
    /**
     * 消息内容
     */
    private String content;
    
    /**
     * 是否已读: 0-未读, 1-已读
     */
    private Boolean isRead;
    
    /**
     * 是否删除: 0-未删除, 1-已删除
     */
    private Boolean isDeleted;
    
    /**
     * 是否已撤回: 0-未撤回, 1-已撤回
     */
    private Boolean isRecalled;
    
    /**
     * 创建时间
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
