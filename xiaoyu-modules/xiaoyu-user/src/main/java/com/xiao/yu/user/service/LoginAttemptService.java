package com.xiao.yu.user.service;

import com.xiao.yu.common.service.SysConfigService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

/**
 * 登录尝试限制服务
 */
@Slf4j
@Service
public class LoginAttemptService {

    private final StringRedisTemplate redisTemplate;
    private final SysConfigService sysConfigService;

    public LoginAttemptService(StringRedisTemplate redisTemplate,
                               @Lazy SysConfigService sysConfigService) {
        this.redisTemplate = redisTemplate;
        this.sysConfigService = sysConfigService;
    }

    private static final String LOGIN_ATTEMPT_PREFIX = "login:attempt:";
    private static final String IP_LIMIT_PREFIX = "login:ip:";

    private int getMaxAttempts() {
        return Integer.parseInt(sysConfigService.getConfigValue("security", "maxLoginAttempts", "5"));
    }

    private long getLockTime() {
        return Long.parseLong(sysConfigService.getConfigValue("security", "lockTime", "30"));
    }

    private int getMaxIpAttempts() {
        return Integer.parseInt(sysConfigService.getConfigValue("security", "maxIpAttempts", "20"));
    }

    private long getIpLockTime() {
        return Long.parseLong(sysConfigService.getConfigValue("security", "ipLockTime", "60"));
    }

    public void loginFailed(String username, String ip) {
        String userKey = LOGIN_ATTEMPT_PREFIX + username;
        String attempts = redisTemplate.opsForValue().get(userKey);
        int count = attempts == null ? 0 : Integer.parseInt(attempts);
        count++;
        redisTemplate.opsForValue().set(userKey, String.valueOf(count), getLockTime(), TimeUnit.MINUTES);

        String ipKey = IP_LIMIT_PREFIX + ip;
        String ipAttempts = redisTemplate.opsForValue().get(ipKey);
        int ipCount = ipAttempts == null ? 0 : Integer.parseInt(ipAttempts);
        ipCount++;
        redisTemplate.opsForValue().set(ipKey, String.valueOf(ipCount), getIpLockTime(), TimeUnit.MINUTES);
    }

    public void loginSucceeded(String username) {
        String userKey = LOGIN_ATTEMPT_PREFIX + username;
        redisTemplate.delete(userKey);
    }

    public boolean isBlocked(String username) {
        String userKey = LOGIN_ATTEMPT_PREFIX + username;
        String attempts = redisTemplate.opsForValue().get(userKey);
        if (attempts == null) return false;
        return Integer.parseInt(attempts) >= getMaxAttempts();
    }

    public boolean isIpBlocked(String ip) {
        String ipKey = IP_LIMIT_PREFIX + ip;
        String attempts = redisTemplate.opsForValue().get(ipKey);
        if (attempts == null) return false;
        return Integer.parseInt(attempts) >= getMaxIpAttempts();
    }

    public int getRemainingAttempts(String username) {
        String userKey = LOGIN_ATTEMPT_PREFIX + username;
        String attempts = redisTemplate.opsForValue().get(userKey);
        if (attempts == null) return getMaxAttempts();
        int count = Integer.parseInt(attempts);
        return Math.max(0, getMaxAttempts() - count);
    }

    public long getLockTimeRemaining(String username) {
        String userKey = LOGIN_ATTEMPT_PREFIX + username;
        Long ttl = redisTemplate.getExpire(userKey, TimeUnit.SECONDS);
        return ttl != null ? ttl : 0;
    }
}
