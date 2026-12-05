package com.xiao.yu.ai.service;

import com.xiao.yu.ai.config.AiConfig;
import com.xiao.yu.common.enums.ErrorCode;
import com.xiao.yu.common.exception.BusinessException;
import com.xiao.yu.framework.utils.RedisUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * AI 用量计量与配额控制。
 *
 * <p>用 Redis 计数器实现按天维度的调用配额，避免模型费用失控。
 * 计数失败时不阻断业务（Redis 不可用不应导致 AI 完全不可用），只记录告警日志。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiQuotaService {

    private static final String QUOTA_KEY_PREFIX = "ai:quota:";
    private static final String GLOBAL_KEY_PREFIX = "ai:quota:global:";
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");

    /** 全局计数器 TTL 设为 2 天，跨天自然过期 */
    private static final long TTL_SECONDS = 2 * 24 * 60 * 60L;

    private final RedisUtil redisUtil;
    private final AiConfig aiConfig;

    /**
     * 校验并占用一次配额。
     *
     * @param userId 用户 ID，null 表示按全局维度计数
     * @throws BusinessException 配额用尽时抛出
     */
    public void checkAndConsume(Long userId) {
        int quota = aiConfig.getDailyQuotaPerUser();
        if (quota <= 0) {
            // 0 或负数视为不限制
            return;
        }
        String key = buildKey(userId);
        long used;
        try {
            used = redisUtil.incrementString(key, TTL_SECONDS);
        } catch (Exception e) {
            log.warn("[AiQuota] 配额计数失败，放行本次调用: userId={}", userId, e);
            return;
        }
        if (used > quota) {
            log.warn("[AiQuota] 配额已用尽: userId={}, used={}, quota={}", userId, used, quota);
            throw new BusinessException(ErrorCode.AI_QUOTA_EXCEEDED,
                    "今日 AI 调用次数已达上限（" + quota + " 次），请明天再试");
        }
    }

    /** 读取当前已用次数，用于管理端展示 */
    public long getTodayUsage(Long userId) {
        try {
            String value = redisUtil.getString(buildKey(userId));
            return value == null ? 0L : Long.parseLong(value);
        } catch (Exception e) {
            log.warn("[AiQuota] 读取用量失败: userId={}", userId, e);
            return 0L;
        }
    }

    /** 读取全局当日总调用量 */
    public long getGlobalTodayUsage() {
        try {
            String value = redisUtil.getString(GLOBAL_KEY_PREFIX + today());
            return value == null ? 0L : Long.parseLong(value);
        } catch (Exception e) {
            log.warn("[AiQuota] 读取全局用量失败", e);
            return 0L;
        }
    }

    /** 成功后累加全局计数（与用户配额分开，配额在调用前占用） */
    public void recordGlobal() {
        try {
            redisUtil.incrementString(GLOBAL_KEY_PREFIX + today(), TTL_SECONDS);
        } catch (Exception e) {
            log.warn("[AiQuota] 全局用量计数失败", e);
        }
    }

    private String buildKey(Long userId) {
        return QUOTA_KEY_PREFIX + (userId == null ? "anonymous" : userId) + ":" + today();
    }

    private String today() {
        return LocalDate.now().format(DATE_FORMAT);
    }
}
