package com.xiao.yu.social.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 群成员信息 VO
 */
@Data
public class GroupMemberVO {
    
    private Long userId;
    private String nickname;
    private String avatarUrl;
    private String avatarColor;
    private String role;
    private String groupNickname;
    private LocalDateTime joinTime;
}
