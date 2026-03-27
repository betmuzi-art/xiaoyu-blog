package com.xiao.yu.user.dto;

import lombok.Data;

/**
 * 第三方平台用户信息 DTO
 */
@Data
public class OAuthUserInfo {
    private String openId;      // 第三方平台用户唯一标识
    private String nickname;    // 昵称
    private String avatarUrl;   // 头像 URL
}
