package com.xiao.yu.chat.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 会话信息 VO
 */
@Data
public class ChatSessionVO {
    
    private Long id;
    private Long targetId;
    private String targetName;
    private String targetAvatarUrl;
    private String targetAvatarColor;
    private String sessionType;
    private String lastMessageContent;
    private LocalDateTime lastMessageTime;
    private Integer unreadCount;
    private Boolean isTop;
    private Boolean isMuted;
    private Boolean isOnline;
}
