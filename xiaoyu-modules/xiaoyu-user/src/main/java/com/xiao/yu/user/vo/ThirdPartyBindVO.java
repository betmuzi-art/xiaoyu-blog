package com.xiao.yu.user.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 第三方账号绑定信息 VO
 */
@Data
public class ThirdPartyBindVO {
    private String providerType;
    private String providerNickname;
    private String providerAvatarUrl;
    private boolean bound;
    private LocalDateTime bindTime;
}
