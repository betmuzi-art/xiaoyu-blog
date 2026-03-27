package com.xiao.yu.common.annotation;

import com.xiao.yu.common.enums.RateLimitType;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 限流注解
 * 用于限制接口的访问频率
 *
 * @author xiaoyu
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RateLimit {

    /**
     * 限流类型
     */
    RateLimitType type() default RateLimitType.USER;

    /**
     * 最大请求数
     */
    int maxRequests() default 100;

    /**
     * 时间窗口（秒）
     */
    int timeWindow() default 60;

    /**
     * 限流描述
     */
    String description() default "";
}
