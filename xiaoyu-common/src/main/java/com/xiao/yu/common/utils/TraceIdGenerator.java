package com.xiao.yu.common.utils;

import org.slf4j.MDC;

import java.util.UUID;

/**
 * TraceId 生成器
 * 基于 SLF4J MDC 实现，避免 ThreadLocal 在线程池环境下的内存泄漏风险
 */
public class TraceIdGenerator {
    
    private static final String TRACE_ID_KEY = "traceId";
    
    /**
     * 生成 TraceId 并存入 MDC
     */
    public static String generate() {
        String traceId = UUID.randomUUID().toString().replace("-", "");
        MDC.put(TRACE_ID_KEY, traceId);
        return traceId;
    }
    
    /**
     * 设置 TraceId
     */
    public static void set(String traceId) {
        MDC.put(TRACE_ID_KEY, traceId);
    }
    
    /**
     * 获取当前 TraceId，如果不存在则自动生成
     */
    public static String get() {
        String traceId = MDC.get(TRACE_ID_KEY);
        if (traceId == null) {
            traceId = generate();
        }
        return traceId;
    }
    
    /**
     * 清除 TraceId
     */
    public static void clear() {
        MDC.remove(TRACE_ID_KEY);
    }
}
