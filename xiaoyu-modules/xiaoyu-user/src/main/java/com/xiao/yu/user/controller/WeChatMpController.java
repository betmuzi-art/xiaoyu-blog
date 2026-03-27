package com.xiao.yu.user.controller;

import com.xiao.yu.common.result.Result;
import com.xiao.yu.framework.utils.RedisUtil;
import com.xiao.yu.user.dto.OAuthLoginResult;
import com.xiao.yu.user.dto.OAuthUserInfo;
import com.xiao.yu.user.enums.ProviderType;
import com.xiao.yu.user.service.OAuthService;
import com.xiao.yu.user.service.impl.WeChatMpStrategy;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.io.BufferedReader;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 微信公众号扫码登录控制器
 *
 * 职责：
 * - 生成带参数二维码供用户扫描
 * - 轮询扫码状态
 * - 接收微信事件推送
 * - 微信服务器验证
 */
@Slf4j
@RestController
@RequestMapping("/api/auth/wechat-mp")
public class WeChatMpController {

    private static final String SCENE_KEY_PREFIX = "wechat:mp:scene:";
    private static final String TEMP_CODE_PREFIX = "wechat:mp:temp:";
    private static final long SCENE_TTL = 300; // 5分钟
    private static final long TEMP_CODE_TTL = 60; // 临时码有效期 60 秒

    private final WeChatMpStrategy weChatMpStrategy;
    private final OAuthService oAuthService;
    private final RedisUtil redisUtil;

    public WeChatMpController(WeChatMpStrategy weChatMpStrategy, OAuthService oAuthService, RedisUtil redisUtil) {
        this.weChatMpStrategy = weChatMpStrategy;
        this.oAuthService = oAuthService;
        this.redisUtil = redisUtil;
    }

    /**
     * 获取公众号登录二维码
     * GET /api/auth/wechat-mp/qrcode
     */
    @GetMapping("/qrcode")
    public Result<Map<String, String>> getLoginQrCode() {
        try {
            String sceneId = UUID.randomUUID().toString().replace("-", "");

            // 存储场景状态到 Redis: waiting::
            redisUtil.setString(SCENE_KEY_PREFIX + sceneId, "waiting::", SCENE_TTL);

            // 调用微信 API 创建带参数二维码
            Map<String, String> qrResult = weChatMpStrategy.createQrCode(sceneId);

            Map<String, String> data = new HashMap<>();
            data.put("sceneId", sceneId);
            data.put("qrCodeUrl", qrResult.get("qrCodeUrl"));
            data.put("expireSeconds", String.valueOf(SCENE_TTL));

            return Result.success(data);
        } catch (Exception e) {
            log.error("生成微信公众号登录二维码失败", e);
            return Result.fail("生成二维码失败: " + e.getMessage());
        }
    }

    /**
     * 轮询扫码状态
     * GET /api/auth/wechat-mp/poll?sceneId=xxx
     * 扫码成功后返回一次性临时码（非真实 Token），前端需调用 /exchange 换取 Token
     */
    @GetMapping("/poll")
    public Result<Map<String, Object>> pollScanStatus(@RequestParam String sceneId) {
        String value = redisUtil.getString(SCENE_KEY_PREFIX + sceneId);

        Map<String, Object> data = new HashMap<>();

        if (value == null) {
            data.put("status", "expired");
            return Result.success(data);
        }

        // 解析值: {status}:{openid}:{tempCode}
        String[] parts = value.split(":", 3);
        String status = parts[0];
        data.put("status", status);

        if ("confirmed".equals(status) && parts.length == 3 && !parts[2].isEmpty()) {
            // 返回临时码，前端需调用 /exchange 接口换取真实 Token
            data.put("code", parts[2]);
        }

        return Result.success(data);
    }

    /**
     * 微信公众号事件推送接收（微信服务器调用）
     * POST /api/auth/wechat-mp/event
     */
    @PostMapping("/event")
    public String handleWeChatEvent(HttpServletRequest request) {
        try {
            String signature = request.getParameter("signature");
            String timestamp = request.getParameter("timestamp");
            String nonce = request.getParameter("nonce");
            if (!weChatMpStrategy.verifySignature(signature, timestamp, nonce)) {
                log.warn("拒绝未通过签名校验的微信事件推送");
                return "";
            }

            // 读取请求体 XML
            StringBuilder sb = new StringBuilder();
            try (BufferedReader reader = request.getReader()) {
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line);
                }
            }
            String xml = sb.toString();
            log.debug("收到微信事件推送: {}", xml);

            // 解析 XML
            Map<String, String> eventMap = weChatMpStrategy.parseEventXml(xml);
            String msgType = eventMap.getOrDefault("MsgType", "");
            String event = eventMap.getOrDefault("Event", "");

            // 只处理 subscribe 和 SCAN 事件
            if (!"event".equalsIgnoreCase(msgType)) {
                return "success";
            }
            if (!"subscribe".equalsIgnoreCase(event) && !"SCAN".equalsIgnoreCase(event)) {
                return "success";
            }

            String openid = eventMap.get("FromUserName");
            String eventSceneId = eventMap.get("SceneId");

            if (openid == null || eventSceneId == null) {
                log.warn("微信事件缺少 openid 或 sceneId");
                return "success";
            }

            // 检查场景是否存在
            String sceneKey = SCENE_KEY_PREFIX + eventSceneId;
            String sceneValue = redisUtil.getString(sceneKey);
            if (sceneValue == null) {
                log.warn("场景已过期或不存在, sceneId={}", eventSceneId);
                return "success";
            }

            // 创建用户信息并查找/创建用户
            OAuthUserInfo userInfo = new OAuthUserInfo();
            userInfo.setOpenId(openid);
            OAuthLoginResult loginResult = oAuthService.findOrCreateUser(ProviderType.WECHAT_MP, userInfo);

            // 生成一次性临时码，将真实 Token 存入独立的 Redis key，避免明文暴露
            String tempCode = UUID.randomUUID().toString().replace("-", "");
            redisUtil.set(TEMP_CODE_PREFIX + tempCode, loginResult.getToken(), TEMP_CODE_TTL);

            // 更新 Redis 场景状态: confirmed:{openid}:{tempCode}
            redisUtil.setString(sceneKey, "confirmed:" + openid + ":" + tempCode, SCENE_TTL);

            log.info("微信公众号扫码登录成功, openid={}, sceneId={}", openid, eventSceneId);
        } catch (Exception e) {
            log.error("处理微信事件推送失败", e);
        }

        return "success";
    }

    /**
     * 微信服务器验证（GET 请求）
     * GET /api/auth/wechat-mp/event
     */
    @GetMapping("/event")
    public String verifyWeChatServer(@RequestParam String signature,
                                     @RequestParam String timestamp,
                                     @RequestParam String nonce,
                                     @RequestParam String echostr) {
        if (weChatMpStrategy.verifySignature(signature, timestamp, nonce)) {
            log.info("微信服务器验证成功");
            return echostr;
        }
        log.warn("微信服务器验证失败, signature={}", signature);
        return "";
    }

    /**
     * 用一次性临时码换取真实 Token（微信公众号扫码登录专用）
     * POST /api/auth/wechat-mp/exchange?code=xxx
     */
    @PostMapping("/exchange")
    public Result<Map<String, String>> exchangeToken(@RequestParam String code) {
        String token = redisUtil.get(TEMP_CODE_PREFIX + code);
        if (token == null) {
            return Result.fail("授权码无效或已过期");
        }
        // 一次性使用，立即删除
        redisUtil.delete(TEMP_CODE_PREFIX + code);

        Map<String, String> data = new HashMap<>();
        data.put("token", token);
        return Result.success(data);
    }
}
