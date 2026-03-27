package com.xiao.yu.system.monitor;

import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicLong;

@Component
@Slf4j
public class ErrorRateMonitor {

    private final AtomicLong totalRequests = new AtomicLong(0);
    private final AtomicLong errorRequests = new AtomicLong(0);

    public void recordRequest(boolean success) {
        totalRequests.incrementAndGet();
        if (!success) errorRequests.incrementAndGet();
    }

    @Scheduled(fixedRate = 60000)
    public void checkErrorRate() {
        long total = totalRequests.getAndSet(0);
        long errors = errorRequests.getAndSet(0);
        if (total == 0) return;
        double errorRate = (double) errors / total;
        log.info("错误率统计 - 总请求: {}, 错误: {}, 错误率: {}%", total, errors, String.format("%.2f", errorRate * 100));
        if (errorRate > 0.05) log.error("错误率过高: {}%", String.format("%.2f", errorRate * 100));
    }
}
