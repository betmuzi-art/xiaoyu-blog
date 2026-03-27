package com.xiao.yu.system.monitor;

import com.zaxxer.hikari.HikariDataSource;
import com.zaxxer.hikari.HikariPoolMXBean;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;

@Component
@Slf4j
public class DataSourceMonitor {

    @Autowired private DataSource dataSource;

    @Scheduled(fixedRate = 60000)
    public void monitorConnectionPool() {
        try {
            if (!(dataSource instanceof HikariDataSource)) return;
            HikariPoolMXBean pool = ((HikariDataSource) dataSource).getHikariPoolMXBean();
            if (pool == null) return;
            int active = pool.getActiveConnections();
            int idle = pool.getIdleConnections();
            int total = pool.getTotalConnections();
            int waiting = pool.getThreadsAwaitingConnection();
            log.info("连接池状态 - 活跃: {}, 空闲: {}, 总数: {}, 等待: {}", active, idle, total, waiting);
            if (total > 0 && (double) active / total > 0.8)
                log.warn("连接池使用率过高: {}%", active * 100 / total);
        } catch (Exception e) { log.error("监控数据源失败", e); }
    }
}
