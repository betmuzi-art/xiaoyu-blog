package com.xiao.yu.social.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 好友申请 VO
 */
@Data
public class FriendRequestVO {
    
    private Long id;
    private Long fromUserId;
    private String fromUserNickname;
    private String fromUserAvatarUrl;
    private String fromUserAvatarColor;
    private String message;
    private Integer status;
    private LocalDateTime createTime;
}
