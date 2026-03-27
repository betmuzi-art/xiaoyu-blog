package com.xiao.yu.chat.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 聊天消息 VO
 */
@Data
public class ChatMessageVO {
    
    private Long id;
    private Long senderId;
    private String senderNickname;
    private String senderAvatarUrl;
    private String senderAvatarColor;
    private Long receiverId;
    private String sessionType;
    private String contentType;
    private String content;
    private Boolean isRead;
    private Integer readCount;
    private Integer totalCount;
    private Boolean hasRead;
    private LocalDateTime createTime;
    private Boolean isRecalled;
    private String tempId;
}
