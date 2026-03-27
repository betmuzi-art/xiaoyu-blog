package com.xiao.yu.social.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 好友信息 VO
 */
@Data
public class FriendVO {
    
    private Long friendId;
    private String nickname;
    private String avatarUrl;
    private String avatarColor;
    private String remark;
    private Boolean isOnline;
    private String signature;
    private LocalDateTime createTime;
}
