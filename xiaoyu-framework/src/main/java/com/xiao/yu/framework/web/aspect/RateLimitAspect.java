package com.xiao.yu.framework.web.aspect;

import com.xiao.yu.common.utils.IpUtils;
import com.xiao.yu.framework.utils.RedisUtil;
import com.xiao.yu.common.annotation.RateLimit;
import com.xiao.yu.common.exception.BusinessException;
import com.xiao.yu.common.enums.ErrorCode;
import com.xiao.yu.common.enums.RateLimitType;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpServletRequest;
import java.lang.reflect.Method;

/**
 * 限流切面
 * 基于 Redis 实现分布式限流
 * 
 * 注意：用户ID获取通过可选的 UserIdProvider 接口实现，
 * 避免 framework 层直接依赖 Sa-Token
 */
@Aspect
@Component
@Slf4j
public class RateLimitAspect {

    @Autowired
    private RedisUtil redisUtil;

    @Autowired(required = false)
    private UserIdProvider userIdProvider;

    /**
     * 用户ID提供者接口
     * 由业务模块（如 user 模块）实现，注入到 Spring 容器
     */
    public interface UserIdProvider {
        String getCurrentUserId();
    }

    @Around("@annotation(com.xiao.yu.common.annotation.RateLimit)")
    public Object around(ProceedingJoinPoint point) throws Throwable {
        MethodSignature signature = (MethodSignature) point.getSignature();
        Method method = signature.getMethod();
        RateLimit rateLimit = method.getAnnotation(RateLimit.class);
        if (rateLimit == null) {
            return point.proceed();
        }

        RateLimitType type = rateLimit.type();
        int maxRequests = rateLimit.maxRequests();
        int timeWindow = rateLimit.timeWindow();
        String key = buildRateLimitKey(point, type);
        Long currentCount = incrementAndGet(key, timeWindow);

        if (currentCount > maxRequests) {
            log.warn("请求被限流: key={}, count={}, max={}", key, currentCount, maxRequests);
            throw new BusinessException(ErrorCode.SYS_RATE_LIMIT_EXCEEDED,
                "请求过于频繁，请" + timeWindow + "秒后再试");
        }

        log.debug("限流检查通过: key={}, count={}/{}", key, currentCount, maxRequests);
        return point.proceed();
    }

    private String buildRateLimitKey(ProceedingJoinPoint point, RateLimitType type) {
        String methodName = point.getSignature().getName();
        String className = point.getTarget().getClass().getSimpleName();
        String identifier;
        if (type == RateLimitType.IP) {
            identifier = getClientIp();
        } else if (type == RateLimitType.GLOBAL) {
            identifier = "global";
        } else {
            identifier = getUserId();
        }
        return String.format("rate_limit:%s:%s:%s:%s", type.getCode(), className, methodName, identifier);
    }

    private String getUserId() {
        if (userIdProvider != null) {
            try {
                String userId = userIdProvider.getCurrentUserId();
                if (userId != null) {
                    return userId;
                }
            } catch (Exception e) {
                log.debug("获取用户ID失败，降级为IP限流", e);
            }
        }
        return getClientIp();
    }

    private String getClientIp() {
        try {
            ServletRequestAttributes attributes =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attributes != null) {
                HttpServletRequest request = attributes.getRequest();
                return IpUtils.getClientIp(request);
            }
        } catch (Exception e) {
            log.error("获取客户端IP失败", e);
        }
        return "unknown";
    }

    /**
     * 原子性地增加计数并设置过期时间
     * 使用 Lua 脚本确保操作的原子性，避免竞态条件导致永久限流
     *
     * @param key 限流键
     * @param timeWindow 时间窗口（秒）
     * @return 当前计数
     */
    private Long incrementAndGet(String key, int timeWindow) {
        try {
            // Lua 脚本：原子性地执行 INCR + EXPIRE
            // 如果键不存在，INCR 会创建并设置为 1，然后设置过期时间
            // 如果键已存在，只执行 INCR
            String luaScript =
                "local count = redis.call('INCR', KEYS[1]) " +
                "if count == 1 then " +
                "    redis.call('EXPIRE', KEYS[1], ARGV[1]) " +
                "end " +
                "return count";

            Long count = redisUtil.executeLuaScript(luaScript, key, String.valueOf(timeWindow));
            return count != null ? count : 0L;
        } catch (Exception e) {
            log.error("限流计数失败: key={}", key, e);
            // 限流失败时返回 0，允许请求通过（fail-open 策略）
            return 0L;
        }
    }
}