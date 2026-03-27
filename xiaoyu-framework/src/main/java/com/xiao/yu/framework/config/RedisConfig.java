package com.xiao.yu.framework.config;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.jsontype.BasicPolymorphicTypeValidator;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/**
 * Redis 配置类
 * 
 * 设计原则：
 * 1. 使用 Jackson2JsonRedisSerializer 实现对象序列化
 * 2. 配置 StringRedisTemplate 用于简单 KV 操作
 * 3. 配置 RedisTemplate<String, Object> 用于复杂对象缓存
 * 4. 启用 Spring Cache 注解支持
 */
@Configuration
@EnableCaching
public class RedisConfig {

    /**
     * 创建 Jackson2JsonRedisSerializer 序列化器
     * 
     * 安全加固：
     * 1. 使用 BasicPolymorphicTypeValidator 替代 LaissezFaireSubTypeValidator
     * 2. 配置类型白名单，只允许项目包和 Java 基础类型
     * 3. 防止反序列化 RCE 攻击
     * 
     * 注意：修改此配置后，需要清理 Redis 缓存以避免反序列化错误
     * 执行命令：redis-cli FLUSHDB
     */
    private Jackson2JsonRedisSerializer<Object> jackson2JsonRedisSerializer() {
        Jackson2JsonRedisSerializer<Object> serializer = new Jackson2JsonRedisSerializer<>(Object.class);
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        objectMapper.setVisibility(PropertyAccessor.ALL, JsonAutoDetect.Visibility.ANY);
        objectMapper.configure(DeserializationFeature.USE_LONG_FOR_INTS, true);
        
        // 安全加固：使用类型白名单验证器，防止反序列化 RCE 攻击
        BasicPolymorphicTypeValidator typeValidator = BasicPolymorphicTypeValidator.builder()
            // 允许项目包下的所有类（包括 entity, vo, dto 等）
            .allowIfSubType("com.xiao.yu.")
            // 允许 java.util 包下的常用类（HashMap, ArrayList 等）
            .allowIfSubType("java.util.")
            // 允许 java.lang 包下的基础类型（Long, Integer, Boolean 等）
            .allowIfSubType("java.lang.")
            // 允许 java.time 包下的时间类型
            .allowIfSubType("java.time.")
            .build();
        
        objectMapper.activateDefaultTyping(
            typeValidator,
            ObjectMapper.DefaultTyping.NON_FINAL,
            JsonTypeInfo.As.PROPERTY
        );
        serializer.setObjectMapper(objectMapper);
        return serializer;
    }

    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory connectionFactory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);
        StringRedisSerializer stringSerializer = new StringRedisSerializer();
        Jackson2JsonRedisSerializer<Object> jsonSerializer = jackson2JsonRedisSerializer();
        template.setKeySerializer(stringSerializer);
        template.setHashKeySerializer(stringSerializer);
        template.setValueSerializer(jsonSerializer);
        template.setHashValueSerializer(jsonSerializer);
        template.afterPropertiesSet();
        return template;
    }

    @Bean
    public StringRedisTemplate stringRedisTemplate(RedisConnectionFactory connectionFactory) {
        return new StringRedisTemplate(connectionFactory);
    }

    @Bean
    public CacheManager cacheManager(RedisConnectionFactory connectionFactory) {
        Jackson2JsonRedisSerializer<Object> jsonSerializer = jackson2JsonRedisSerializer();
        StringRedisSerializer stringSerializer = new StringRedisSerializer();

        RedisCacheConfiguration defaultConfig = RedisCacheConfiguration.defaultCacheConfig()
            .entryTtl(Duration.ofMinutes(30))
            .serializeKeysWith(RedisSerializationContext.SerializationPair.fromSerializer(stringSerializer))
            .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(jsonSerializer))
            .disableCachingNullValues();

        Map<String, RedisCacheConfiguration> cacheConfigurations = new HashMap<>();
        cacheConfigurations.put("article", defaultConfig.entryTtl(Duration.ofHours(1)));
        cacheConfigurations.put("articleList", defaultConfig.entryTtl(Duration.ofMinutes(10)));
        cacheConfigurations.put("message", defaultConfig.entryTtl(Duration.ofMinutes(30)));
        cacheConfigurations.put("user", defaultConfig.entryTtl(Duration.ofHours(2)));
        cacheConfigurations.put("category", defaultConfig.entryTtl(Duration.ofHours(24)));
        cacheConfigurations.put("tag", defaultConfig.entryTtl(Duration.ofHours(24)));
        cacheConfigurations.put("comment", defaultConfig.entryTtl(Duration.ofMinutes(15)));
        cacheConfigurations.put("userRoles", defaultConfig.entryTtl(Duration.ofHours(2)));
        cacheConfigurations.put("userPermissions", defaultConfig.entryTtl(Duration.ofHours(1)));
        cacheConfigurations.put("userStats", defaultConfig.entryTtl(Duration.ofMinutes(10)));

        return RedisCacheManager.builder(connectionFactory)
            .cacheDefaults(defaultConfig)
            .withInitialCacheConfigurations(cacheConfigurations)
            .transactionAware()
            .build();
    }
}
