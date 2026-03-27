package com.xiao.yu.user.dto;

import lombok.Data;

/**
 * OAuth 登录结果 DTO
 */
@Data
public class OAuthLoginResult {
    private String token;       // JWT Token
    private Long userId;
    private String username;
    private String nickname;
    private String avatarUrl;
    private boolean newUser;    // 是否新创建的用户
}
