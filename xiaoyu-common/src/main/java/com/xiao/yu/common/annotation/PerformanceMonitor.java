package com.xiao.yu.common.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 性能监控注解
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface PerformanceMonitor {
    /**
     * 慢方法阈值（毫秒）
     */
    long threshold() default 1000;
    
    /**
     * 方法描述
     */
    String description() default "";
}
