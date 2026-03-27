package com.xiao.yu.social.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 群聊消息已读状态VO
 */
@Data
public class GroupMessageReadVO {
    
    private Long messageId;
    private Integer readCount;
    private Integer totalCount;
    private List<Long> readUserIds;
    private List<ReadUserInfo> readUsers;
    
    @Data
    public static class ReadUserInfo {
        private Long userId;
        private String nickname;
        private String avatarUrl;
        private String avatarColor;
        private LocalDateTime readTime;
    }
}
