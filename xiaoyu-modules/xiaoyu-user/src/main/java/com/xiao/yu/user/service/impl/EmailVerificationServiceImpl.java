package com.xiao.yu.user.service.impl;

import com.xiao.yu.common.enums.ErrorCode;
import com.xiao.yu.common.exception.BusinessException;
import com.xiao.yu.framework.utils.RedisUtil;
import com.xiao.yu.user.service.EmailVerificationService;
import com.xiao.yu.common.service.SysConfigService;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
@Service
public class EmailVerificationServiceImpl implements EmailVerificationService {

    private static final String CODE_KEY_PREFIX = "email:code:";
    private static final String LIMIT_KEY_PREFIX = "email:limit:";
    private static final long CODE_TTL_SECONDS = 300;
    private static final long LIMIT_TTL_SECONDS = 60;

    private final RedisUtil redisUtil;
    private final JavaMailSender mailSender;
    private final SysConfigService sysConfigService;

    public EmailVerificationServiceImpl(RedisUtil redisUtil, JavaMailSender mailSender, SysConfigService sysConfigService) {
        this.redisUtil = redisUtil;
        this.mailSender = mailSender;
        this.sysConfigService = sysConfigService;
    }

    @Override
    public void sendVerificationCode(String email) {
        String limitKey = LIMIT_KEY_PREFIX + email;
        if (redisUtil.hasKey(limitKey)) {
            throw new BusinessException(ErrorCode.SYS_RATE_LIMIT_EXCEEDED, "请 60 秒后再试");
        }

        String code = String.format("%06d", ThreadLocalRandom.current().nextInt(1_000_000));
        String codeKey = CODE_KEY_PREFIX + email;
        redisUtil.set(codeKey, code, CODE_TTL_SECONDS);
        redisUtil.set(limitKey, "1", LIMIT_TTL_SECONDS);

        try {
            Map<String, String> config = sysConfigService.getGroupConfig("oauth");
            String fromEmail = config != null ? config.getOrDefault("emailUsername", "") : "";
            String fromName = config != null ? config.getOrDefault("emailFromName", "") : "";

            String htmlContent = buildHtmlContent(code, config);

            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");

            if (fromName != null && !fromName.isEmpty()) {
                helper.setFrom(fromEmail, fromName);
            } else {
                helper.setFrom(fromEmail);
            }
            helper.setTo(email);

            String subject = config != null ? config.getOrDefault("emailSubject", "") : "";
            helper.setSubject(subject.isEmpty() ? "邮箱验证码" : subject);
            helper.setText(htmlContent, true);

            mailSender.send(mimeMessage);
            log.info("验证码已发送至 {}", email);
        } catch (Exception e) {
            log.error("邮件发送失败: {}", e.getMessage(), e);
            throw new BusinessException(ErrorCode.SYS_INTERNAL_ERROR, "邮件发送失败，请稍后重试");
        }
    }

    @Override
    public boolean verifyCode(String email, String code) {
        String codeKey = CODE_KEY_PREFIX + email;
        String storedCode = redisUtil.get(codeKey);
        if (storedCode == null) return false;
        if (storedCode.equals(code)) {
            redisUtil.delete(codeKey);
            return true;
        }
        return false;
    }

    private String buildHtmlContent(String code, Map<String, String> config) {
        String customTemplate = config != null ? config.getOrDefault("emailTemplate", "") : "";
        if (customTemplate != null && !customTemplate.trim().isEmpty()) {
            return customTemplate.replace("{{code}}", code).replace("{{expireMinutes}}", String.valueOf(CODE_TTL_SECONDS / 60));
        }
        return DEFAULT_EMAIL_TEMPLATE.replace("{{code}}", code).replace("{{expireMinutes}}", String.valueOf(CODE_TTL_SECONDS / 60));
    }

    private static final String DEFAULT_EMAIL_TEMPLATE = """
            <!DOCTYPE html>
            <html>
            <head><meta charset="UTF-8"></head>
            <body style="margin:0;padding:0;background:#f4f5f7;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,sans-serif;">
              <table width="100%" cellpadding="0" cellspacing="0" style="padding:40px 0;">
                <tr><td align="center">
                  <table width="420" cellpadding="0" cellspacing="0" style="background:#fff;border-radius:16px;box-shadow:0 2px 12px rgba(0,0,0,0.08);overflow:hidden;">
                    <tr><td style="height:6px;background:linear-gradient(90deg,#6366f1,#8b5cf6,#ec4899);"></td></tr>
                    <tr><td style="padding:36px 36px 28px;">
                      <h2 style="margin:0 0 8px;font-size:20px;color:#1e293b;">邮箱验证码</h2>
                      <p style="margin:0 0 24px;font-size:14px;color:#64748b;line-height:1.6;">您正在进行身份验证，请使用以下验证码完成操作。</p>
                      <div style="text-align:center;margin:0 0 24px;">
                        <span style="display:inline-block;padding:14px 40px;font-size:32px;font-weight:700;letter-spacing:8px;color:#6366f1;background:#f1f0ff;border-radius:12px;border:2px dashed #c7d2fe;">{{code}}</span>
                      </div>
                      <p style="margin:0;font-size:13px;color:#94a3b8;line-height:1.6;">验证码 <strong>{{expireMinutes}} 分钟</strong>内有效，请勿泄露给他人。</p>
                    </td></tr>
                    <tr><td style="padding:16px 36px 24px;border-top:1px solid #f1f5f9;">
                      <p style="margin:0;font-size:12px;color:#cbd5e1;text-align:center;">如非本人操作，请忽略此邮件。</p>
                    </td></tr>
                  </table>
                </td></tr>
              </table>
            </body>
            </html>
            """;
}
