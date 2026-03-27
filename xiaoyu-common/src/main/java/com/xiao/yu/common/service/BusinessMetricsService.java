package com.xiao.yu.common.service;

/**
 * 业务指标监控服务接口（定义在 common 层，避免跨模块循环依赖）
 * 实现类在 system 模块中
 */
public interface BusinessMetricsService {

    /**
     * 记录消息发送量
     */
    void recordMessageSent(String sessionType);

    /**
     * 记录用户活跃度
     */
    void recordUserActivity(Long userId);
}
