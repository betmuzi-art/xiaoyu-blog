package com.xiao.yu.user.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiao.yu.framework.utils.RedisUtil;
import com.xiao.yu.common.enums.ErrorCode;
import com.xiao.yu.common.exception.BusinessException;
import com.xiao.yu.user.dto.OAuthUserInfo;
import com.xiao.yu.user.enums.ProviderType;
import com.xiao.yu.user.service.OAuthStrategy;
import com.xiao.yu.user.config.OAuthProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

@Slf4j
@Service
public class WeChatMpStrategy implements OAuthStrategy {

    private static final String ACCESS_TOKEN_URL = "https://api.weixin.qq.com/cgi-bin/token";
    private static final String QR_CODE_CREATE_URL = "https://api.weixin.qq.com/cgi-bin/qrcode/create";
    private static final String QR_CODE_SHOW_URL = "https://mp.weixin.qq.com/cgi-bin/showqrcode";
    private static final String ACCESS_TOKEN_CACHE_KEY = "wechat:mp:access_token";
    private static final long ACCESS_TOKEN_CACHE_TTL = 7000;
    private static final int QR_CODE_EXPIRE_SECONDS = 300;

    private final OAuthProperties oAuthProperties;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final RedisUtil redisUtil;

    public WeChatMpStrategy(OAuthProperties oAuthProperties, ObjectMapper objectMapper, RedisUtil redisUtil) {
        this.oAuthProperties = oAuthProperties;
        this.restTemplate = new RestTemplate();
        this.objectMapper = objectMapper;
        this.redisUtil = redisUtil;
    }

    @Override
    public ProviderType getProviderType() { return ProviderType.WECHAT_MP; }

    @Override
    public String buildAuthorizeUrl(String state, String redirectUri) {
        throw new UnsupportedOperationException("微信公众号登录不支持标准 OAuth 授权 URL，请使用 createQrCode 方法");
    }

    @Override
    public OAuthUserInfo getUserInfoByCode(String code, String redirectUri) {
        throw new UnsupportedOperationException("微信公众号登录不支持通过授权码直接获取用户信息");
    }

    public Map<String, String> createQrCode(String sceneId) {
        try {
            return doCreateQrCode(sceneId, getAccessToken());
        } catch (BusinessException e) {
            if (isTokenExpiredError(e)) {
                log.warn("微信公众号 access_token 已过期，尝试刷新后重试");
                return doCreateQrCode(sceneId, refreshAccessToken());
            }
            throw e;
        }
    }

    private boolean isTokenExpiredError(BusinessException e) {
        String msg = e.getMessage();
        return msg != null && (msg.contains("40001") || msg.contains("42001") || msg.contains("access_token"));
    }

    private Map<String, String> doCreateQrCode(String sceneId, String accessToken) {
        String url = QR_CODE_CREATE_URL + "?access_token=" + accessToken;
        Map<String, Object> body = new HashMap<>();
        body.put("expire_seconds", QR_CODE_EXPIRE_SECONDS);
        body.put("action_name", "QR_STR_SCENE");
        Map<String, Object> actionInfo = new HashMap<>();
        Map<String, String> scene = new HashMap<>();
        scene.put("scene_str", sceneId);
        actionInfo.put("scene", scene);
        body.put("action_info", actionInfo);
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            String jsonBody = objectMapper.writeValueAsString(body);
            HttpEntity<String> request = new HttpEntity<>(jsonBody, headers);
            String response = restTemplate.postForObject(url, request, String.class);
            JsonNode json = objectMapper.readTree(response);
            if (json.has("errcode") && json.path("errcode").asInt() != 0)
                throw new BusinessException(ErrorCode.SYS_INTERNAL_ERROR, "微信公众号创建二维码失败: " + json.path("errmsg").asText());
            String ticket = json.path("ticket").asText("");
            if (ticket.isEmpty()) throw new BusinessException(ErrorCode.SYS_INTERNAL_ERROR, "微信公众号响应中未找到 ticket");
            Map<String, String> result = new HashMap<>();
            result.put("ticket", ticket);
            result.put("qrCodeUrl", QR_CODE_SHOW_URL + "?ticket=" + ticket);
            result.put("expireSeconds", String.valueOf(QR_CODE_EXPIRE_SECONDS));
            return result;
        } catch (RuntimeException e) { throw e; }
        catch (Exception e) { throw new BusinessException(ErrorCode.SYS_INTERNAL_ERROR, "创建微信公众号二维码失败", e); }
    }

    public Map<String, String> parseEventXml(String xml) {
        Map<String, String> result = new HashMap<>();
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document doc = builder.parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
            Element root = doc.getDocumentElement();
            String[] fields = {"ToUserName", "FromUserName", "CreateTime", "MsgType", "Event", "EventKey"};
            for (String field : fields) {
                NodeList nodes = root.getElementsByTagName(field);
                if (nodes.getLength() > 0) result.put(field, nodes.item(0).getTextContent());
            }
            String eventKey = result.get("EventKey");
            if (eventKey != null) {
                String event = result.getOrDefault("Event", "");
                if ("subscribe".equalsIgnoreCase(event) && eventKey.startsWith("qrscene_"))
                    result.put("SceneId", eventKey.substring("qrscene_".length()));
                else if ("SCAN".equalsIgnoreCase(event))
                    result.put("SceneId", eventKey);
            }
            return result;
        } catch (Exception e) { throw new BusinessException(ErrorCode.SYS_INTERNAL_ERROR, "解析微信事件 XML 失败", e); }
    }

    public boolean verifySignature(String signature, String timestamp, String nonce) {
        if (signature == null || timestamp == null || nonce == null) return false;
        String token = oAuthProperties.getWechatMp().getToken();
        String[] arr = {token, timestamp, nonce};
        Arrays.sort(arr);
        String content = String.join("", arr);
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-1");
            byte[] digest = md.digest(content.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) sb.append(String.format("%02x", b));
            return sb.toString().equals(signature);
        } catch (Exception e) { log.error("微信签名验证异常", e); return false; }
    }

    public String getAccessToken() {
        String cachedToken = redisUtil.get(ACCESS_TOKEN_CACHE_KEY);
        if (cachedToken != null) return cachedToken;
        return refreshAccessToken();
    }

    public String refreshAccessToken() {
        String url = ACCESS_TOKEN_URL + "?grant_type=client_credential&appid=" + oAuthProperties.getWechatMp().getAppId()
                + "&secret=" + oAuthProperties.getWechatMp().getAppSecret();
        String response = restTemplate.getForObject(url, String.class);
        try {
            JsonNode json = objectMapper.readTree(response);
            if (json.has("errcode") && json.path("errcode").asInt() != 0)
                throw new BusinessException(ErrorCode.SYS_INTERNAL_ERROR, "微信公众号获取 access_token 失败: " + json.path("errmsg").asText());
            String accessToken = json.path("access_token").asText("");
            if (accessToken.isEmpty()) throw new BusinessException(ErrorCode.SYS_INTERNAL_ERROR, "微信公众号响应中未找到 access_token");
            redisUtil.set(ACCESS_TOKEN_CACHE_KEY, accessToken, ACCESS_TOKEN_CACHE_TTL);
            return accessToken;
        } catch (RuntimeException e) { throw e; }
        catch (Exception e) { throw new BusinessException(ErrorCode.SYS_INTERNAL_ERROR, "获取微信公众号 access_token 失败", e); }
    }
}
