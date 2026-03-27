package com.xiao.yu.user.controller;

import com.xiao.yu.common.result.Result;
import com.xiao.yu.framework.utils.RedisUtil;
import com.xiao.yu.user.dto.OAuthLoginResult;
import com.xiao.yu.user.vo.ThirdPartyBindVO;
import com.xiao.yu.user.service.OAuthService;
import com.xiao.yu.user.config.OAuthProperties;
import com.xiao.yu.framework.web.BaseController;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * OAuth 第三方登录控制器
 *
 * 职责：
 * - 获取第三方授权 URL
 * - 处理 OAuth 回调（使用一次性临时码，不在 URL 中暴露真实 Token）
 * - 临时码换取 Token
 * - 查询第三方账号绑定列表
 * - 解绑第三方账号
 */
@Slf4j
@RestController
@RequestMapping("/api/auth/oauth")
public class OAuthController extends BaseController {

    /** 临时授权码 Redis 前缀 */
    private static final String TEMP_CODE_PREFIX = "oauth:temp:";
    /** 临时授权码有效期（秒） */
    private static final long TEMP_CODE_TTL = 60;

    private final OAuthService oAuthService;
    private final OAuthProperties oAuthProperties;
    private final RedisUtil redisUtil;

    public OAuthController(OAuthService oAuthService, OAuthProperties oAuthProperties, RedisUtil redisUtil) {
        this.oAuthService = oAuthService;
        this.oAuthProperties = oAuthProperties;
        this.redisUtil = redisUtil;
    }

    /**
     * 获取第三方授权 URL
     * GET /api/auth/oauth/{provider}/authorize
     */
    @GetMapping("/{provider}/authorize")
    public Result<Map<String, String>> getAuthorizeUrl(
            @PathVariable String provider,
            @RequestParam(required = false) String bindUserId,
            @RequestParam(required = false, defaultValue = "false") boolean bind) {

        Long bindUserIdLong = null;
        if (bindUserId != null && !bindUserId.isEmpty()) {
            try {
                bindUserIdLong = Long.parseLong(bindUserId);
            } catch (NumberFormatException e) {
                return Result.fail("无效的用户ID");
            }
        }

        boolean bindMode = bind || bindUserIdLong != null;
        Long trustedBindUserId = null;
        if (bindMode) {
            Long currentUserId = getCurrentUserIdOrThrow();
            if (bindUserIdLong != null && !Objects.equals(bindUserIdLong, currentUserId)) {
                log.warn("检测到非法 OAuth 绑定请求: currentUserId={}, requestedBindUserId={}, provider={}",
                        currentUserId, bindUserIdLong, provider);
                return Result.fail("非法的绑定请求");
            }
            trustedBindUserId = currentUserId;
        }

        String authorizeUrl = oAuthService.generateAuthorizeUrl(provider, trustedBindUserId);
        Map<String, String> data = new HashMap<>();
        data.put("authorizeUrl", authorizeUrl);
        return Result.success(data);
    }

    /**
     * OAuth 回调处理
     * GET /api/auth/oauth/{provider}/callback?code=xxx&state=yyy
     * 登录模式: 重定向到前端 /auth/callback?code=xxx（传递一次性临时码，非真实 Token）
     * 绑定模式: 重定向到前端 /settings/bindResult?success=true
     */
    @GetMapping("/{provider}/callback")
    public void handleCallback(
            @PathVariable String provider,
            @RequestParam String code,
            @RequestParam String state,
            HttpServletResponse response) throws IOException {

        String frontendBase = oAuthProperties.getFrontendBaseUrl();
        try {
            OAuthLoginResult result = oAuthService.handleCallback(provider, code, state);

            // 生成一次性临时码，存入 Redis（有效期 60 秒），避免在 URL 中暴露真实 Token
            String tempCode = UUID.randomUUID().toString().replace("-", "");
            redisUtil.set(TEMP_CODE_PREFIX + tempCode, result.getToken(), TEMP_CODE_TTL);

            String redirectUrl = frontendBase + "/auth/callback?code=" + tempCode;
            response.sendRedirect(redirectUrl);
        } catch (Exception e) {
            log.error("OAuth 回调处理失败, provider={}, error={}", provider, e.getMessage(), e);
            String errorMsg = URLEncoder.encode(e.getMessage(), StandardCharsets.UTF_8);
            String redirectUrl = frontendBase + "/login?error=" + errorMsg;
            response.sendRedirect(redirectUrl);
        }
    }

    /**
     * 用一次性临时码换取真实 Token
     * POST /api/auth/oauth/exchange?code=xxx
     * 临时码使用后立即销毁，防止重放攻击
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

    /**
     * 获取当前用户的第三方绑定列表（需认证）
     * GET /api/auth/oauth/bindList
     */
    @GetMapping("/bindList")
    public Result<List<ThirdPartyBindVO>> getBindList() {
        Long userId = getCurrentUserIdOrThrow();
        List<ThirdPartyBindVO> bindList = oAuthService.getBindList(userId);
        return Result.success(bindList);
    }

    /**
     * 解绑第三方账号（需认证）
     * DELETE /api/auth/oauth/unbind/{provider}
     */
    @DeleteMapping("/unbind/{provider}")
    public Result<Void> unbind(@PathVariable String provider) {
        Long userId = getCurrentUserIdOrThrow();
        oAuthService.unbind(userId, provider);
        return Result.success(null);
    }
}
