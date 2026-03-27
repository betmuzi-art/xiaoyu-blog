package com.xiao.yu.chat.vo;

import lombok.Data;

@Data
public class NotificationVO {
    private Long id;
    private String type;
    private String fromUserNickname;
    private Long messageId;
    private String messageContent;
    private String commentContent;
    private Boolean isRead;
    private String createTime;
    
    /**
     * 通知消息文本（由 Service 层组装）
     */
    private String message;
}
