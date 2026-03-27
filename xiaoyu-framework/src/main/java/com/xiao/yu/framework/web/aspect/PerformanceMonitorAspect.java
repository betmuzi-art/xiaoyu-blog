package com.xiao.yu.framework.web.aspect;

import com.xiao.yu.common.annotation.PerformanceMonitor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 性能监控切面
 */
@Aspect
@Component
@Slf4j
public class PerformanceMonitorAspect {

    @Around("@annotation(performanceMonitor)")
    public Object around(ProceedingJoinPoint point, PerformanceMonitor performanceMonitor) throws Throwable {
        String methodName = point.getSignature().toShortString();
        long startTime = System.currentTimeMillis();

        try {
            Object result = point.proceed();
            long duration = System.currentTimeMillis() - startTime;

            if (duration > performanceMonitor.threshold()) {
                log.warn("方法执行缓慢: method={}, duration={}ms, threshold={}ms, description={}",
                        methodName, duration, performanceMonitor.threshold(), performanceMonitor.description());
            } else {
                log.debug("方法执行完成: method={}, duration={}ms, description={}",
                        methodName, duration, performanceMonitor.description());
            }

            reportMetric("method.duration", duration, Map.of("method", methodName, "status", "success"));
            return result;

        } catch (Exception e) {
            long duration = System.currentTimeMillis() - startTime;
            log.error("方法执行失败: method={}, duration={}ms, description={}",
                    methodName, duration, performanceMonitor.description(), e);
            reportMetric("method.error", 1, Map.of("method", methodName, "error", e.getClass().getSimpleName()));
            throw e;
        }
    }

    private void reportMetric(String name, long value, Map<String, String> tags) {
        log.debug("指标已上报: name={}, value={}, tags={}", name, value, tags);
    }
}