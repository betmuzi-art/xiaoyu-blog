package com.xiao.yu.framework.utils;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * Redis 工具类
 * 封装 RedisTemplate 常用操作，提供统一的缓存访问接口
 */
@Component
@RequiredArgsConstructor
public class RedisUtil {

    private final RedisTemplate<String, Object> redisTemplate;

    /**
     * 纯字符串模板，用于 Lua 脚本执行。
     *
     * <p>不能复用上面的 RedisTemplate：它的 value 序列化器是 Jackson，
     * 会把脚本参数序列化成带引号的字符串（如 "60"），
     * 导致 EXPIRE 收到 "60" 而非 60 并报 ERR value is not an integer。
     */
    private final StringRedisTemplate stringRedisTemplate;

    // ========== 通用操作 ==========

    /**
     * 获取缓存值（泛型）
     */
    @SuppressWarnings("unchecked")
    public <T> T get(String key) {
        return (T) redisTemplate.opsForValue().get(key);
    }

    /**
     * 设置缓存值（带过期时间，单位秒）
     */
    public void set(String key, Object value, long ttlSeconds) {
        redisTemplate.opsForValue().set(key, value, ttlSeconds, TimeUnit.SECONDS);
    }

    /**
     * 删除单个 key
     */
    public void delete(String key) {
        redisTemplate.delete(key);
    }

    /**
     * 删除多个 key
     */
    public void delete(String... keys) {
        redisTemplate.delete(Arrays.asList(keys));
    }

    /**
     * 判断 key 是否存在
     */
    public boolean hasKey(String key) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(key));
    }

    /**
     * 设置过期时间（单位秒）
     */
    public void expire(String key, long seconds) {
        redisTemplate.expire(key, seconds, TimeUnit.SECONDS);
    }

    /**
     * 递增
     */
    public Long increment(String key, long delta) {
        return redisTemplate.opsForValue().increment(key, delta);
    }

    /**
     * 递增并设置过期时间（用于频率限制等场景）
     * 如果 key 不存在会自动创建并设置过期时间
     */
    public long incrementString(String key, long ttlSeconds) {
        Long count = redisTemplate.opsForValue().increment(key, 1);
        if (count != null && count == 1) {
            redisTemplate.expire(key, ttlSeconds, TimeUnit.SECONDS);
        }
        return count != null ? count : 0;
    }

    /**
     * 批量获取
     */
    public List<Object> multiGet(List<String> keys) {
        return redisTemplate.opsForValue().multiGet(keys);
    }

    // ========== String 操作 ==========

    /**
     * 获取字符串值
     */
    public String getString(String key) {
        Object value = redisTemplate.opsForValue().get(key);
        return value != null ? value.toString() : null;
    }

    /**
     * 设置字符串值（带过期时间，单位秒）
     */
    public void setString(String key, String value, long ttlSeconds) {
        redisTemplate.opsForValue().set(key, value, ttlSeconds, TimeUnit.SECONDS);
    }

    // ========== Set 操作 ==========

    /**
     * 向 Set 中添加元素
     */
    public void sAdd(String key, Object... values) {
        redisTemplate.opsForSet().add(key, values);
    }

    /**
     * 获取 Set 所有成员
     */
    @SuppressWarnings("unchecked")
    public <T> Set<T> sMembers(String key) {
        Set<Object> members = redisTemplate.opsForSet().members(key);
        return members != null ? (Set<T>) members : Collections.emptySet();
    }

    /**
     * 从 Set 中移除元素
     */
    public void sRemove(String key, Object... values) {
        redisTemplate.opsForSet().remove(key, values);
    }

    /**
     * 判断元素是否在 Set 中
     */
    public boolean sIsMember(String key, Object value) {
        return Boolean.TRUE.equals(redisTemplate.opsForSet().isMember(key, value));
    }

    /**
     * 获取 Set 大小
     */
    public long sSize(String key) {
        Long size = redisTemplate.opsForSet().size(key);
        return size != null ? size : 0;
    }

    // ========== Hash 操作 ==========

    /**
     * 获取 Hash 中指定 field 的值
     */
    public Object hGet(String key, String field) {
        return redisTemplate.opsForHash().get(key, field);
    }

    /**
     * 设置 Hash 中指定 field 的值
     */
    public void hSet(String key, String field, Object value) {
        redisTemplate.opsForHash().put(key, field, value);
    }

    /**
     * 获取 Hash 所有键值对
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> hGetAll(String key) {
        Map<Object, Object> entries = redisTemplate.opsForHash().entries(key);
        return entries.entrySet().stream()
                .collect(Collectors.toMap(
                        e -> e.getKey().toString(),
                        Map.Entry::getValue
                ));
    }

    // ========== Lua 脚本操作 ==========

    /**
     * 执行 Lua 脚本
     *
     * @param script Lua 脚本内容
     * @param key Redis 键
     * @param args 脚本参数
     * @return 脚本执行结果
     */
    public Long executeLuaScript(String script, String key, String... args) {
        DefaultRedisScript<Long> redisScript = new DefaultRedisScript<>();
        redisScript.setScriptText(script);
        redisScript.setResultType(Long.class);

        List<String> keys = Collections.singletonList(key);
        // 使用 StringRedisTemplate 保证参数按原始字符串传递
        return stringRedisTemplate.execute(redisScript, keys, (Object[]) args);
    }
}
