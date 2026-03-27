package com.xiao.yu.system.monitor;

import com.xiao.yu.framework.utils.RedisUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

@Service
@Slf4j
public class BusinessMetricsService implements com.xiao.yu.common.service.BusinessMetricsService {

    @Autowired private RedisUtil redisUtil;

    public void recordMessageSent(String sessionType) {
        try {
            String key = "metrics:message:sent:" + LocalDate.now();
            Object cv = redisUtil.hGet(key, sessionType);
            long count = 0L;
            if (cv instanceof Number) count = ((Number) cv).longValue();
            else if (cv != null) { try { count = Long.parseLong(cv.toString()); } catch (NumberFormatException ignored) {} }
            redisUtil.hSet(key, sessionType, count + 1);
            redisUtil.expire(key, 7 * 24 * 3600);
        } catch (Exception e) { log.error("记录消息发送量失败", e); }
    }

    public void recordUserActivity(Long userId) {
        try {
            String key = "metrics:user:active:" + LocalDate.now();
            redisUtil.sAdd(key, userId);
            redisUtil.expire(key, 7 * 24 * 3600);
        } catch (Exception e) { log.error("记录用户活跃指标失败", e); }
    }

    public long getTodayActiveUsers() {
        try { return redisUtil.sSize("metrics:user:active:" + LocalDate.now()); }
        catch (Exception e) { return 0; }
    }

    public Map<String, Long> getTodayMessageCount() {
        try {
            Map<String, Object> raw = redisUtil.hGetAll("metrics:message:sent:" + LocalDate.now());
            Map<String, Long> result = new HashMap<>();
            raw.forEach((k, v) -> {
                if (v instanceof Number) result.put(k, ((Number) v).longValue());
                else if (v != null) { try { result.put(k, Long.parseLong(v.toString())); } catch (NumberFormatException ignored) {} }
            });
            return result;
        } catch (Exception e) { return new HashMap<>(); }
    }

    @Scheduled(cron = "0 */5 * * * ?")
    public void reportBusinessMetrics() {
        try {
            long activeUsers = getTodayActiveUsers();
            Map<String, Long> messageCount = getTodayMessageCount();
            log.info("业务指标 - 活跃用户: {}, 消息量: {}", activeUsers, messageCount);
        } catch (Exception e) { log.error("上报业务指标失败", e); }
    }
}
