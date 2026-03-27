package com.xiao.yu.user.service;

/**
 * 邮箱验证码服务接口
 */
public interface EmailVerificationService {
    void sendVerificationCode(String email);
    boolean verifyCode(String email, String code);
}
