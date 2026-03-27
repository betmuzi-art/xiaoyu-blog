package com.xiao.yu.framework.web.interceptor;

import com.xiao.yu.common.utils.TraceIdGenerator;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * TraceId 拦截器
 * 为每个请求生成或传递 TraceId
 */
@Component
@Slf4j
public class TraceIdInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String traceId = request.getHeader("X-Trace-Id");
        if (traceId == null || traceId.isEmpty()) {
            traceId = TraceIdGenerator.generate();
        } else {
            TraceIdGenerator.set(traceId);
        }
        response.setHeader("X-Trace-Id", traceId);
        log.debug("请求开始: method={}, uri={}, traceId={}",
                request.getMethod(), request.getRequestURI(), traceId);
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        log.debug("请求完成: method={}, uri={}, status={}, traceId={}",
                request.getMethod(), request.getRequestURI(), response.getStatus(), TraceIdGenerator.get());
        TraceIdGenerator.clear();
    }
}