package com.xiao.yu.user.service;

import com.xiao.yu.user.dto.OAuthLoginResult;
import com.xiao.yu.user.dto.OAuthUserInfo;
import com.xiao.yu.user.enums.ProviderType;
import com.xiao.yu.user.vo.ThirdPartyBindVO;

import java.util.List;

/**
 * OAuth 第三方登录服务接口
 */
public interface OAuthService {
    String generateAuthorizeUrl(String provider, Long bindUserId);
    OAuthLoginResult handleCallback(String provider, String code, String state);
    List<ThirdPartyBindVO> getBindList(Long userId);
    void unbind(Long userId, String provider);
    OAuthLoginResult findOrCreateUser(ProviderType providerType, OAuthUserInfo userInfo);
    void bindToExistingUser(ProviderType providerType, OAuthUserInfo userInfo, Long userId);
}
