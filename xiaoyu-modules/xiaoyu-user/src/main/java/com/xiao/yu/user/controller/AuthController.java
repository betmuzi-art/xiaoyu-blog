package com.xiao.yu.user.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.xiao.yu.common.result.Result;
import com.xiao.yu.common.service.SysConfigService;
import com.xiao.yu.common.utils.IpUtils;
import com.xiao.yu.framework.web.BaseController;
import com.xiao.yu.user.dto.LoginDto;
import com.xiao.yu.user.dto.RegisterDto;
import com.xiao.yu.user.entity.User;
import com.xiao.yu.user.service.CaptchaService;
import com.xiao.yu.user.service.LoginAttemptService;
import com.xiao.yu.user.service.LoginLogService;
import com.xiao.yu.user.service.PermissionService;
import com.xiao.yu.user.service.PublicMediaProxyService;
import com.xiao.yu.user.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController extends BaseController {

    private final PasswordEncoder passwordEncoder;
    private final UserService userService;
    private final CaptchaService captchaService;
    private final LoginAttemptService loginAttemptService;
    private final LoginLogService loginLogService;
    private final SysConfigService sysConfigService;
    private final PermissionService permissionService;
    private final PublicMediaProxyService publicMediaProxyService;

    @GetMapping("/captcha")
    public Result<Map<String, String>> getCaptcha() {
        return Result.success(captchaService.generateCaptcha());
    }

    @GetMapping("/site-config")
    public Result<Map<String, Object>> getSiteConfig() {
        Map<String, Object> result = new HashMap<>();
        Map<String, String> sitePublic = new HashMap<>(sysConfigService.getGroupConfig("site"));
        publicMediaProxyService.maskVideoConfig(sitePublic, "blogHeroBackgroundVideo");
        result.put("site", sitePublic);

        Map<String, String> frontendPublic = new HashMap<>(sysConfigService.getGroupConfig("frontend"));
        publicMediaProxyService.maskVideoConfig(frontendPublic, "galleryBannerVideo");
        result.put("frontend", frontendPublic);

        Map<String, String> securityPublic = new HashMap<>();
        securityPublic.put("captchaEnabled", sysConfigService.getConfigValue("security", "captchaEnabled", "true"));
        securityPublic.put("registerEnabled", sysConfigService.getConfigValue("security", "registerEnabled", "true"));
        securityPublic.put("passwordMinLength", sysConfigService.getConfigValue("security", "passwordMinLength", "6"));
        result.put("security", securityPublic);

        Map<String, String> oauthPublic = new HashMap<>();
        oauthPublic.put("qqEnabled", sysConfigService.getConfigValue("oauth", "qqEnabled", "false"));
        oauthPublic.put("wechatEnabled", sysConfigService.getConfigValue("oauth", "wechatEnabled", "false"));
        oauthPublic.put("wechatMpEnabled", sysConfigService.getConfigValue("oauth", "wechatMpEnabled", "false"));
        oauthPublic.put("emailEnabled", sysConfigService.getConfigValue("oauth", "emailEnabled", "true"));
        result.put("oauth", oauthPublic);
        return Result.success(result);
    }

    @GetMapping("/check-username")
    public Result<Boolean> checkUsername(@RequestParam String username) {
        if (username == null || username.trim().isEmpty()) {
            return Result.fail("用户名不能为空");
        }
        return Result.success(userService.getByUsername(username.trim()) == null);
    }

    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestBody LoginDto dto, HttpServletRequest request) {
        String username = dto.getUsername();
        String ip = IpUtils.getClientIp(request);
        String userAgent = request.getHeader("User-Agent");

        if (username == null || username.trim().isEmpty()) {
            loginLogService.recordLoginLog(username, ip, userAgent, false, "用户名为空");
            return Result.fail("用户名不能为空");
        }

        if (dto.getPassword() == null || dto.getPassword().trim().isEmpty()) {
            loginLogService.recordLoginLog(username, ip, userAgent, false, "密码为空");
            return Result.fail("密码不能为空");
        }

        if (loginAttemptService.isIpBlocked(ip)) {
            loginLogService.recordLoginLog(username, ip, userAgent, false, "IP被限制");
            return Result.fail("该 IP 地址登录尝试次数过多，请稍后再试");
        }

        if (loginAttemptService.isBlocked(username)) {
            long remainingTime = loginAttemptService.getLockTimeRemaining(username);
            loginLogService.recordLoginLog(username, ip, userAgent, false, "账号被锁定");
            return Result.fail("账号已被锁定，请在 " + (remainingTime / 60) + " 分钟后重试");
        }

        boolean captchaEnabled = "true".equals(sysConfigService.getConfigValue("security", "captchaEnabled", "true"));
        if (captchaEnabled && !captchaService.verifyCaptcha(dto.getCaptchaKey(), dto.getCaptcha())) {
            loginAttemptService.loginFailed(username, ip);
            int remaining = loginAttemptService.getRemainingAttempts(username);
            loginLogService.recordLoginLog(username, ip, userAgent, false, "验证码错误");
            return Result.fail("验证码错误，剩余尝试次数：" + remaining);
        }

        User user = userService.getByUsername(username);
        if (user == null || user.getPassword() == null || user.getPassword().isEmpty()) {
            return buildLoginFailureResult(username, ip, userAgent);
        }
        if (!passwordEncoder.matches(dto.getPassword(), user.getPassword())) {
            return buildLoginFailureResult(username, ip, userAgent);
        }

        StpUtil.login(user.getId());
        loginAttemptService.loginSucceeded(username);
        loginLogService.recordLoginLog(username, ip, userAgent, true, null);
        return Result.success(buildLoginPayload(user, StpUtil.getTokenValue()));
    }

    @PostMapping("/register")
    public Result<String> register(@RequestBody RegisterDto dto) {
        boolean registerEnabled = "true".equals(sysConfigService.getConfigValue("security", "registerEnabled", "true"));
        if (!registerEnabled) {
            return Result.fail("系统暂未开放注册");
        }

        String username = dto.getUsername();
        if (username == null || username.trim().isEmpty()) {
            return Result.fail("用户名不能为空");
        }
        if (dto.getPassword() == null || dto.getPassword().trim().isEmpty()) {
            return Result.fail("密码不能为空");
        }

        int minLen = Integer.parseInt(sysConfigService.getConfigValue("security", "passwordMinLength", "6"));
        if (dto.getPassword().length() < minLen) {
            return Result.fail("密码长度不能少于" + minLen + "位");
        }
        if (dto.getNickname() == null || dto.getNickname().trim().isEmpty()) {
            return Result.fail("昵称不能为空");
        }

        boolean captchaEnabled = "true".equals(sysConfigService.getConfigValue("security", "captchaEnabled", "true"));
        if (captchaEnabled && !captchaService.verifyCaptcha(dto.getCaptchaKey(), dto.getCaptcha())) {
            return Result.fail("验证码错误");
        }

        boolean success = userService.register(dto);
        return success ? Result.success("注册成功") : Result.fail("用户已存在");
    }

    @GetMapping("/me")
    public Result<Map<String, Object>> getCurrentUser() {
        Long userId = getCurrentUserIdOrThrow();
        User user = userService.getById(userId);
        if (user == null) {
            return Result.fail("用户不存在");
        }
        return Result.success(buildUserPayload(user));
    }

    @GetMapping("/stats")
    public Result<Map<String, Object>> getUserStats() {
        Long userId = getCurrentUserIdOrThrow();
        return Result.success(userService.getUserStats(userId));
    }

    @PostMapping("/logout")
    public Result<String> logout() {
        StpUtil.logout();
        return Result.success("退出成功");
    }

    @PostMapping("/refresh")
    public Result<Map<String, Object>> refreshToken() {
        getCurrentUserIdOrThrow();
        StpUtil.renewTimeout(86400);

        Map<String, Object> map = new HashMap<>();
        map.put("token", StpUtil.getTokenValue());
        return Result.success(map);
    }

    private Result<Map<String, Object>> buildLoginFailureResult(String username, String ip, String userAgent) {
        loginAttemptService.loginFailed(username, ip);
        int remaining = loginAttemptService.getRemainingAttempts(username);
        loginLogService.recordLoginLog(username, ip, userAgent, false, "账号或密码错误");
        return Result.fail(buildLoginFailureMessage(remaining));
    }

    private String buildLoginFailureMessage(int remaining) {
        if (remaining > 0) {
            return "账号或密码错误，剩余尝试次数：" + remaining;
        }
        return "登录失败次数过多，账号已被锁定 10 分钟";
    }

    private Map<String, Object> buildLoginPayload(User user, String token) {
        Map<String, Object> payload = buildUserPayload(user);
        payload.put("token", token);
        return payload;
    }

    private Map<String, Object> buildUserPayload(User user) {
        List<String> roles = userService.getUserRoles(user.getId());
        List<String> permissions = permissionService.getUserPermissions(user.getId());

        Map<String, Object> map = new HashMap<>();
        map.put("id", user.getId());
        map.put("username", user.getUsername());
        map.put("nickname", user.getNickname());
        map.put("color", user.getAvatarColor());
        map.put("avatarUrl", user.getAvatarUrl());
        map.put("avatarColor", user.getAvatarColor());
        map.put("signature", user.getSignature());
        map.put("title", user.getTitle());
        map.put("roles", roles);
        map.put("permissions", permissions);
        return map;
    }
}
