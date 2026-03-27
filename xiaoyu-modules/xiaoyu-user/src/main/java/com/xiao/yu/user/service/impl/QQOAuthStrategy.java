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

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Service
public class QQOAuthStrategy implements OAuthStrategy {

    private static final String AUTHORIZE_URL = "https://graph.qq.com/oauth2.0/authorize";
    private static final String TOKEN_URL = "https://graph.qq.com/oauth2.0/token";
    private static final String OPENID_URL = "https://graph.qq.com/oauth2.0/me";
    private static final String USER_INFO_URL = "https://graph.qq.com/user/get_user_info";
    private static final Pattern OPENID_PATTERN = Pattern.compile("\"openid\"\\s*:\\s*\"([^\"]+)\"");

    private final OAuthProperties oAuthProperties;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    public QQOAuthStrategy(OAuthProperties oAuthProperties, ObjectMapper objectMapper) {
        this.oAuthProperties = oAuthProperties;
        this.restTemplate = new RestTemplate();
        this.objectMapper = objectMapper;
    }

    @Override
    public ProviderType getProviderType() { return ProviderType.QQ; }

    @Override
    public String buildAuthorizeUrl(String state, String redirectUri) {
        return UriComponentsBuilder.fromHttpUrl(AUTHORIZE_URL)
                .queryParam("response_type", "code")
                .queryParam("client_id", oAuthProperties.getQq().getAppId())
                .queryParam("redirect_uri", redirectUri)
                .queryParam("state", state)
                .queryParam("scope", "get_user_info")
                .build().toUriString();
    }

    @Override
    public OAuthUserInfo getUserInfoByCode(String code, String redirectUri) {
        String accessToken = getAccessToken(code, redirectUri);
        String openId = getOpenId(accessToken);
        return getUserInfo(accessToken, openId);
    }

    private String getAccessToken(String code, String redirectUri) {
        String url = UriComponentsBuilder.fromHttpUrl(TOKEN_URL)
                .queryParam("grant_type", "authorization_code")
                .queryParam("client_id", oAuthProperties.getQq().getAppId())
                .queryParam("client_secret", oAuthProperties.getQq().getAppSecret())
                .queryParam("code", code)
                .queryParam("redirect_uri", redirectUri)
                .build().toUriString();
        String response = restTemplate.getForObject(url, String.class);
        if (response == null || response.contains("callback")) throw new BusinessException(ErrorCode.SYS_INTERNAL_ERROR, "QQ 获取 access_token 失败");
        for (String param : response.split("&")) {
            String[] kv = param.split("=", 2);
            if ("access_token".equals(kv[0]) && kv.length == 2) return kv[1];
        }
        throw new BusinessException(ErrorCode.SYS_INTERNAL_ERROR, "QQ 响应中未找到 access_token");
    }

    private String getOpenId(String accessToken) {
        String url = OPENID_URL + "?access_token=" + accessToken;
        String response = restTemplate.getForObject(url, String.class);
        if (response == null) throw new BusinessException(ErrorCode.SYS_INTERNAL_ERROR, "QQ 获取 openid 失败: 响应为空");
        Matcher matcher = OPENID_PATTERN.matcher(response);
        if (matcher.find()) return matcher.group(1);
        throw new BusinessException(ErrorCode.SYS_INTERNAL_ERROR, "QQ 响应中未找到 openid: " + response);
    }

    private OAuthUserInfo getUserInfo(String accessToken, String openId) {
        String url = UriComponentsBuilder.fromHttpUrl(USER_INFO_URL)
                .queryParam("access_token", accessToken)
                .queryParam("oauth_consumer_key", oAuthProperties.getQq().getAppId())
                .queryParam("openid", openId)
                .build().toUriString();
        String response = restTemplate.getForObject(url, String.class);
        try {
            JsonNode json = objectMapper.readTree(response);
            int ret = json.path("ret").asInt(-1);
            if (ret != 0) throw new BusinessException(ErrorCode.SYS_INTERNAL_ERROR, "QQ 获取用户信息失败: " + json.path("msg").asText());
            OAuthUserInfo userInfo = new OAuthUserInfo();
            userInfo.setOpenId(openId);
            userInfo.setNickname(json.path("nickname").asText(""));
            userInfo.setAvatarUrl(json.path("figureurl_qq_2").asText(json.path("figureurl_qq_1").asText("")));
            return userInfo;
        } catch (RuntimeException e) { throw e; }
        catch (Exception e) { throw new BusinessException(ErrorCode.SYS_INTERNAL_ERROR, "解析 QQ 用户信息失败", e); }
    }
}
