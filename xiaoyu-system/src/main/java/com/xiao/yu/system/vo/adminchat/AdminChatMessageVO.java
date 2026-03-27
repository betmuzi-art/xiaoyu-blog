package com.xiao.yu.system.vo.adminchat;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AdminChatMessageVO {
    private Long id;
    private Long senderId;
    private Long receiverId;
    private String sessionType;
    private String contentType;
    private String content;
    private Boolean isRead;
    private LocalDateTime createTime;
    private String senderNickname;
    private String senderAvatarColor;
    private String senderAvatarUrl;
    private String receiverName;
}
