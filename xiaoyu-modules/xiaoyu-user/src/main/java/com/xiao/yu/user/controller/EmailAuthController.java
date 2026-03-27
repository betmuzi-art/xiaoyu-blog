package com.xiao.yu.user.controller;

import com.xiao.yu.common.result.Result;
import com.xiao.yu.user.dto.EmailCodeDto;
import com.xiao.yu.user.dto.EmailLoginDto;
import com.xiao.yu.user.dto.OAuthLoginResult;
import com.xiao.yu.user.dto.OAuthUserInfo;
import com.xiao.yu.user.entity.User;
import com.xiao.yu.user.enums.ProviderType;
import com.xiao.yu.user.service.EmailVerificationService;
import com.xiao.yu.user.service.OAuthService;
import com.xiao.yu.user.service.UserService;
import com.xiao.yu.framework.web.BaseController;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 邮箱验证码登录控制器
 *
 * 职责：
 * - 发送邮箱验证码
 * - 邮箱验证码登录
 */
@Slf4j
@RestController
@RequestMapping("/api/auth/email")
public class EmailAuthController extends BaseController {

    private final EmailVerificationService emailVerificationService;
    private final OAuthService oAuthService;
    private final UserService userService;

    public EmailAuthController(EmailVerificationService emailVerificationService, OAuthService oAuthService, UserService userService) {
        this.emailVerificationService = emailVerificationService;
        this.oAuthService = oAuthService;
        this.userService = userService;
    }

    /**
     * 发送邮箱验证码
     * POST /api/auth/email/sendCode
     */
    @PostMapping("/sendCode")
    public Result<Void> sendVerificationCode(@RequestBody EmailCodeDto dto) {
        try {
            emailVerificationService.sendVerificationCode(dto.getEmail());
            return Result.success(null);
        } catch (RuntimeException e) {
            log.warn("发送验证码失败, email={}, error={}", dto.getEmail(), e.getMessage());
            return Result.fail(e.getMessage());
        }
    }

    /**
     * 邮箱验证码登录
     * POST /api/auth/email/login
     */
    @PostMapping("/login")
    public Result<Map<String, Object>> loginByEmail(@RequestBody EmailLoginDto dto) {
        boolean verified = emailVerificationService.verifyCode(dto.getEmail(), dto.getCode());
        if (!verified) {
            return Result.fail("验证码错误或已过期");
        }

        OAuthUserInfo userInfo = new OAuthUserInfo();
        userInfo.setOpenId(dto.getEmail());
        userInfo.setNickname(dto.getEmail().substring(0, dto.getEmail().indexOf('@')));
        userInfo.setAvatarUrl(null);

        OAuthLoginResult loginResult = oAuthService.findOrCreateUser(ProviderType.EMAIL, userInfo);

        // 获取完整用户信息和角色（与正常登录返回字段对齐）
        User user = userService.getById(loginResult.getUserId());
        List<String> roles = userService.getUserRoles(loginResult.getUserId());

        Map<String, Object> data = new HashMap<>();
        data.put("token", loginResult.getToken());
        data.put("id", loginResult.getUserId());
        data.put("username", loginResult.getUsername());
        data.put("nickname", loginResult.getNickname());
        data.put("avatarUrl", loginResult.getAvatarUrl());
        data.put("color", user != null ? user.getAvatarColor() : null);
        data.put("signature", user != null ? user.getSignature() : null);
        data.put("title", user != null ? user.getTitle() : null);
        data.put("roles", roles != null ? roles : List.of("ROLE_USER"));
        data.put("newUser", loginResult.isNewUser());

        return Result.success(data);
    }

    /**
     * 绑定当前登录用户的邮箱登录方式
     * POST /api/auth/email/bind
     */
    @PostMapping("/bind")
    public Result<Void> bindEmail(@RequestBody EmailLoginDto dto) {
        boolean verified = emailVerificationService.verifyCode(dto.getEmail(), dto.getCode());
        if (!verified) {
            return Result.fail("验证码错误或已过期");
        }

        Long userId = getCurrentUserIdOrThrow();

        OAuthUserInfo userInfo = new OAuthUserInfo();
        userInfo.setOpenId(dto.getEmail());
        userInfo.setNickname(dto.getEmail().substring(0, dto.getEmail().indexOf('@')));
        userInfo.setAvatarUrl(null);

        oAuthService.bindToExistingUser(ProviderType.EMAIL, userInfo, userId);
        return Result.success(null);
    }
}
