package com.xiao.yu.user.service;

import com.xiao.yu.user.dto.OAuthUserInfo;
import com.xiao.yu.user.enums.ProviderType;

/**
 * OAuth 策略接口
 */
public interface OAuthStrategy {
    ProviderType getProviderType();
    String buildAuthorizeUrl(String state, String redirectUri);
    OAuthUserInfo getUserInfoByCode(String code, String redirectUri);
}
