package com.xiao.yu.user.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiao.yu.common.enums.ErrorCode;
import com.xiao.yu.common.exception.BusinessException;
import com.xiao.yu.user.dto.OAuthUserInfo;
import com.xiao.yu.user.enums.ProviderType;
import com.xiao.yu.user.service.OAuthStrategy;
import com.xiao.yu.user.config.OAuthProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

@Slf4j
@Service
public class WeChatOAuthStrategy implements OAuthStrategy {

    private static final String AUTHORIZE_URL = "https://open.weixin.qq.com/connect/qrconnect";
    private static final String TOKEN_URL = "https://api.weixin.qq.com/sns/oauth2/access_token";
    private static final String USER_INFO_URL = "https://api.weixin.qq.com/sns/userinfo";

    private final OAuthProperties oAuthProperties;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    public WeChatOAuthStrategy(OAuthProperties oAuthProperties, ObjectMapper objectMapper) {
        this.oAuthProperties = oAuthProperties;
        this.restTemplate = new RestTemplate();
        this.objectMapper = objectMapper;
    }

    @Override
    public ProviderType getProviderType() { return ProviderType.WECHAT; }

    @Override
    public String buildAuthorizeUrl(String state, String redirectUri) {
        return UriComponentsBuilder.fromHttpUrl(AUTHORIZE_URL)
                .queryParam("appid", oAuthProperties.getWechat().getAppId())
                .queryParam("redirect_uri", redirectUri)
                .queryParam("response_type", "code")
                .queryParam("scope", "snsapi_login")
                .queryParam("state", state)
                .fragment("wechat_redirect")
                .build().toUriString();
    }

    @Override
    public OAuthUserInfo getUserInfoByCode(String code, String redirectUri) {
        JsonNode tokenResponse = getAccessTokenAndOpenId(code);
        String accessToken = tokenResponse.path("access_token").asText();
        String openId = tokenResponse.path("openid").asText();
        return getUserInfo(accessToken, openId);
    }

    private JsonNode getAccessTokenAndOpenId(String code) {
        String url = UriComponentsBuilder.fromHttpUrl(TOKEN_URL)
                .queryParam("appid", oAuthProperties.getWechat().getAppId())
                .queryParam("secret", oAuthProperties.getWechat().getAppSecret())
                .queryParam("code", code)
                .queryParam("grant_type", "authorization_code")
                .build().toUriString();
        String response = restTemplate.getForObject(url, String.class);
        try {
            JsonNode json = objectMapper.readTree(response);
            if (json.has("errcode") && json.path("errcode").asInt() != 0)
                throw new BusinessException(ErrorCode.SYS_INTERNAL_ERROR, "微信获取 access_token 失败: " + json.path("errmsg").asText());
            if (json.path("access_token").asText("").isEmpty() || json.path("openid").asText("").isEmpty())
                throw new BusinessException(ErrorCode.SYS_INTERNAL_ERROR, "微信响应中未找到 access_token 或 openid");
            return json;
        } catch (RuntimeException e) { throw e; }
        catch (Exception e) { throw new BusinessException(ErrorCode.SYS_INTERNAL_ERROR, "解析微信 token 响应失败", e); }
    }

    private OAuthUserInfo getUserInfo(String accessToken, String openId) {
        String url = UriComponentsBuilder.fromHttpUrl(USER_INFO_URL)
                .queryParam("access_token", accessToken)
                .queryParam("openid", openId)
                .queryParam("lang", "zh_CN")
                .build().toUriString();
        String response = restTemplate.getForObject(url, String.class);
        try {
            JsonNode json = objectMapper.readTree(response);
            if (json.has("errcode") && json.path("errcode").asInt() != 0)
                throw new BusinessException(ErrorCode.SYS_INTERNAL_ERROR, "微信获取用户信息失败: " + json.path("errmsg").asText());
            OAuthUserInfo userInfo = new OAuthUserInfo();
            userInfo.setOpenId(openId);
            userInfo.setNickname(json.path("nickname").asText(""));
            userInfo.setAvatarUrl(json.path("headimgurl").asText(""));
            return userInfo;
        } catch (RuntimeException e) { throw e; }
        catch (Exception e) { throw new BusinessException(ErrorCode.SYS_INTERNAL_ERROR, "解析微信用户信息失败", e); }
    }
}
