package com.xiao.yu.user.service;

import com.google.code.kaptcha.impl.DefaultKaptcha;
import com.xiao.yu.common.enums.ErrorCode;
import com.xiao.yu.common.exception.BusinessException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
public class CaptchaService {

    @Autowired
    private DefaultKaptcha captchaProducer;

    @Autowired
    private StringRedisTemplate redisTemplate;

    private static final String CAPTCHA_PREFIX = "captcha:";
    private static final long CAPTCHA_EXPIRE_TIME = 5;

    public Map<String, String> generateCaptcha() {
        try {
            String captchaText = captchaProducer.createText();
            BufferedImage image = captchaProducer.createImage(captchaText);
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            ImageIO.write(image, "jpg", outputStream);
            String base64Image = Base64.getEncoder().encodeToString(outputStream.toByteArray());
            String captchaKey = UUID.randomUUID().toString();
            redisTemplate.opsForValue().set(
                CAPTCHA_PREFIX + captchaKey,
                captchaText,
                CAPTCHA_EXPIRE_TIME,
                TimeUnit.MINUTES
            );
            Map<String, String> result = new HashMap<>();
            result.put("captchaKey", captchaKey);
            result.put("captchaImage", "data:image/jpeg;base64," + base64Image);
            return result;
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.SYS_INTERNAL_ERROR, "生成验证码失败", e);
        }
    }

    public boolean verifyCaptcha(String captchaKey, String captchaCode) {
        if (captchaKey == null || captchaCode == null) return false;
        String key = CAPTCHA_PREFIX + captchaKey;
        String storedCode = redisTemplate.opsForValue().get(key);
        if (storedCode == null) return false;
        redisTemplate.delete(key);
        return storedCode.equals(captchaCode.trim());
    }
}
