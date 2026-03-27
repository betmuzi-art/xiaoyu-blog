package com.xiao.yu.system.vo.adminchat;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AdminGroupMemberVO {
    private Long id;
    private Long groupId;
    private Long userId;
    private String role;
    private String nickname;
    private LocalDateTime joinTime;
    private String username;
    private String userNickname;
    private String avatarUrl;
    private String avatarColor;
}
