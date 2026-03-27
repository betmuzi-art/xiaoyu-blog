package com.xiao.yu.common.utils;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;

import java.util.HashMap;
import java.util.Map;

/**
 * 结构化日志工具类
 */
@Slf4j
public class StructuredLogger {
    
    private static final ObjectMapper objectMapper = new ObjectMapper();
    
    /**
     * 记录业务操作日志
     */
    public static void logBusinessOperation(String operation, Long userId, Map<String, Object> params, boolean success) {
        Map<String, Object> logData = new HashMap<>();
        logData.put("operation", operation);
        logData.put("userId", userId);
        logData.put("params", params);
        logData.put("success", success);
        logData.put("timestamp", System.currentTimeMillis());
        
        try {
            // 使用 JSON 格式输出，便于日志分析
            log.info("BUSINESS_OP: {}", objectMapper.writeValueAsString(logData));
        } catch (JsonProcessingException e) {
            log.error("序列化日志数据失败", e);
        }
    }
    
    /**
     * 记录性能日志
     */
    public static void logPerformance(String method, long duration, Map<String, Object> context) {
        Map<String, Object> logData = new HashMap<>();
        logData.put("type", "performance");
        logData.put("method", method);
        logData.put("duration", duration);
        logData.put("context", context);
        logData.put("timestamp", System.currentTimeMillis());
        
        try {
            if (duration > 1000) {
                log.warn("SLOW_METHOD: {}", objectMapper.writeValueAsString(logData));
            } else {
                log.debug("PERFORMANCE: {}", objectMapper.writeValueAsString(logData));
            }
        } catch (JsonProcessingException e) {
            log.error("序列化日志数据失败", e);
        }
    }
    
    /**
     * 记录警告日志（用于业务异常等非致命错误）
     */
    public static void logWarn(String operation, String traceId, String errorCode, String errorMessage) {
        Map<String, Object> logData = new HashMap<>();
        logData.put("operation", operation);
        logData.put("traceId", traceId);
        logData.put("errorCode", errorCode);
        logData.put("errorMessage", errorMessage);
        logData.put("timestamp", System.currentTimeMillis());

        try {
            log.warn("WARN_OP: {}", objectMapper.writeValueAsString(logData));
        } catch (JsonProcessingException e) {
            log.error("序列化日志数据失败", e);
        }
    }

    /**
     * 记录错误日志
     */
    public static void logError(String operation, Long userId, String errorMessage, Exception e) {
        Map<String, Object> logData = new HashMap<>();
        logData.put("operation", operation);
        logData.put("userId", userId);
        logData.put("errorMessage", errorMessage);
        logData.put("exceptionType", e != null ? e.getClass().getSimpleName() : "Unknown");
        logData.put("timestamp", System.currentTimeMillis());
        
        try {
            log.error("ERROR_OP: {}", objectMapper.writeValueAsString(logData), e);
        } catch (JsonProcessingException ex) {
            log.error("序列化日志数据失败", ex);
        }
    }

    /**
     * 记录错误日志（含 traceId 和 errorCode）
     */
    public static void logError(String operation, String traceId, String errorCode, String errorMessage, Exception e) {
        Map<String, Object> logData = new HashMap<>();
        logData.put("operation", operation);
        logData.put("traceId", traceId);
        logData.put("errorCode", errorCode);
        logData.put("errorMessage", errorMessage);
        logData.put("exceptionType", e != null ? e.getClass().getSimpleName() : "Unknown");
        logData.put("timestamp", System.currentTimeMillis());

        try {
            log.error("ERROR_OP: {}", objectMapper.writeValueAsString(logData), e);
        } catch (JsonProcessingException ex) {
            log.error("序列化日志数据失败", ex);
        }
    }
}
