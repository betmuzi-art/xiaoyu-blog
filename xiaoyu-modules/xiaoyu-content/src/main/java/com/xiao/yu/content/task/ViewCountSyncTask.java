package com.xiao.yu.content.task;

import com.xiao.yu.common.constants.RedisKeyConstants;
import com.xiao.yu.content.mapper.ArticleMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Periodically syncs Redis-based view increments into database counters.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ViewCountSyncTask {

    private final RedisTemplate<String, Object> redisTemplate;
    private final JdbcTemplate jdbcTemplate;
    private final ArticleMapper articleMapper;

    private List<String> scanKeys(String pattern) {
        List<String> keys = new ArrayList<>();
        ScanOptions options = ScanOptions.scanOptions().match(pattern).count(100).build();
        try (Cursor<String> cursor = redisTemplate.scan(options)) {
            while (cursor.hasNext()) {
                keys.add(cursor.next());
            }
        } catch (Exception e) {
            log.error("扫描 Redis 键失败, pattern={}", pattern, e);
        }
        return keys;
    }

    @Scheduled(fixedRate = 60000)
    public void syncMessageViewCount() {
        try {
            List<String> keys = scanKeys(RedisKeyConstants.MESSAGE_VIEWS + "*");
            if (keys.isEmpty()) {
                return;
            }

            int successCount = 0;
            int failCount = 0;
            for (String key : keys) {
                try {
                    Long messageId = Long.parseLong(key.replace(RedisKeyConstants.MESSAGE_VIEWS, ""));
                    Integer increment = popIncrement(key);
                    if (increment == null || increment <= 0) {
                        continue;
                    }

                    int updated = jdbcTemplate.update(
                            "UPDATE tb_message SET views = views + ? WHERE id = ?",
                            increment,
                            messageId
                    );
                    if (updated > 0) {
                        successCount++;
                    } else {
                        failCount++;
                    }
                } catch (Exception e) {
                    failCount++;
                    log.error("同步留言浏览量失败, key={}", key, e);
                }
            }

            if (successCount > 0 || failCount > 0) {
                log.info("Message view sync completed, success={}, fail={}", successCount, failCount);
            }
        } catch (Exception e) {
            log.error("Message view sync task failed", e);
        }
    }

    @Scheduled(fixedRate = 60000)
    public void syncArticleViewCount() {
        try {
            List<String> keys = scanKeys(RedisKeyConstants.ARTICLE_VIEWS + "*");
            if (keys.isEmpty()) {
                return;
            }

            int successCount = 0;
            int failCount = 0;
            for (String key : keys) {
                try {
                    Long articleId = Long.parseLong(key.replace(RedisKeyConstants.ARTICLE_VIEWS, ""));
                    Integer increment = popIncrement(key);
                    if (increment == null || increment <= 0) {
                        continue;
                    }

                    int updated = articleMapper.incrementViews(articleId, increment);
                    if (updated > 0) {
                        successCount++;
                    } else {
                        failCount++;
                    }
                } catch (Exception e) {
                    failCount++;
                    log.error("同步文章浏览量失败, key={}", key, e);
                }
            }

            if (successCount > 0 || failCount > 0) {
                log.info("Article view sync completed, success={}, fail={}", successCount, failCount);
            }
        } catch (Exception e) {
            log.error("Article view sync task failed", e);
        }
    }

    /**
     * Atomically reads and deletes a counter key to avoid losing increments
     * between separate GET and DEL calls.
     */
    private Integer popIncrement(String key) {
        String lua = "local val = redis.call('GET', KEYS[1]); " +
                "if val then redis.call('DEL', KEYS[1]); end; " +
                "return val";
        DefaultRedisScript<Object> script = new DefaultRedisScript<>();
        script.setScriptText(lua);
        script.setResultType(Object.class);
        Object value = redisTemplate.execute(script, Collections.singletonList(key));
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            long raw = number.longValue();
            if (raw > Integer.MAX_VALUE || raw < Integer.MIN_VALUE) {
                log.warn("View increment out of int range, key={}, value={}", key, raw);
                return null;
            }
            return (int) raw;
        }

        try {
            return Integer.parseInt(value.toString());
        } catch (NumberFormatException e) {
            log.warn("浏览量增量值无效, key={}, value={}", key, value);
            return null;
        }
    }
}
