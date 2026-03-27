package com.xiao.yu.framework.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;

/**
 * 线程池配置
 *
 * 设计原则：
 * 1. 根据任务类型（CPU 密集 vs IO 密集）设置不同的线程池
 * 2. 合理设置队列大小，避免 OOM
 * 3. 使用 CallerRunsPolicy 拒绝策略，保证消息不丢失
 * 4. 支持从配置文件动态调整参数
 */
@Slf4j
@Configuration
@EnableAsync
public class ThreadPoolConfig {

    // 消息持久化线程池配置
    @Value("${thread-pool.message-async.core-pool-size:16}")
    private int messageAsyncCorePoolSize;

    @Value("${thread-pool.message-async.max-pool-size:32}")
    private int messageAsyncMaxPoolSize;

    @Value("${thread-pool.message-async.queue-capacity:1000}")
    private int messageAsyncQueueCapacity;

    // 消息推送线程池配置
    @Value("${thread-pool.message-push.core-pool-size:8}")
    private int messagePushCorePoolSize;

    @Value("${thread-pool.message-push.max-pool-size:16}")
    private int messagePushMaxPoolSize;

    @Value("${thread-pool.message-push.queue-capacity:500}")
    private int messagePushQueueCapacity;

    // 会话更新线程池配置
    @Value("${thread-pool.session-update.core-pool-size:4}")
    private int sessionUpdateCorePoolSize;

    @Value("${thread-pool.session-update.max-pool-size:8}")
    private int sessionUpdateMaxPoolSize;

    @Value("${thread-pool.session-update.queue-capacity:2000}")
    private int sessionUpdateQueueCapacity;

    // 通用异步线程池配置
    @Value("${thread-pool.common-async.core-pool-size:4}")
    private int commonAsyncCorePoolSize;

    @Value("${thread-pool.common-async.max-pool-size:8}")
    private int commonAsyncMaxPoolSize;

    @Value("${thread-pool.common-async.queue-capacity:200}")
    private int commonAsyncQueueCapacity;

    /** 消息持久化线程池（IO 密集型） */
    @Bean(name = "messageAsyncExecutor")
    public Executor messageAsyncExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(messageAsyncCorePoolSize);
        executor.setMaxPoolSize(messageAsyncMaxPoolSize);
        executor.setQueueCapacity(messageAsyncQueueCapacity);
        executor.setThreadNamePrefix("msg-async-");
        executor.setKeepAliveSeconds(60);
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(60);
        executor.initialize();
        log.info("消息持久化线程池初始化完成: core={}, max={}, queue={}",
                executor.getCorePoolSize(), executor.getMaxPoolSize(), executor.getQueueCapacity());
        return executor;
    }

    /** 消息推送线程池（IO 密集型） */
    @Bean(name = "messagePushExecutor")
    public Executor messagePushExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(messagePushCorePoolSize);
        executor.setMaxPoolSize(messagePushMaxPoolSize);
        executor.setQueueCapacity(messagePushQueueCapacity);
        executor.setThreadNamePrefix("msg-push-");
        executor.setKeepAliveSeconds(60);
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.AbortPolicy());
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(30);
        executor.initialize();
        log.info("消息推送线程池初始化完成: core={}, max={}, queue={}",
                executor.getCorePoolSize(), executor.getMaxPoolSize(), executor.getQueueCapacity());
        return executor;
    }

    /** 会话更新线程池 */
    @Bean(name = "sessionUpdateExecutor")
    public Executor sessionUpdateExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(sessionUpdateCorePoolSize);
        executor.setMaxPoolSize(sessionUpdateMaxPoolSize);
        executor.setQueueCapacity(sessionUpdateQueueCapacity);
        executor.setThreadNamePrefix("session-update-");
        executor.setKeepAliveSeconds(60);
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(60);
        executor.initialize();
        log.info("会话更新线程池初始化完成: core={}, max={}, queue={}",
                executor.getCorePoolSize(), executor.getMaxPoolSize(), executor.getQueueCapacity());
        return executor;
    }

    /** 通用异步任务线程池 */
    @Bean(name = "commonAsyncExecutor")
    public Executor commonAsyncExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(commonAsyncCorePoolSize);
        executor.setMaxPoolSize(commonAsyncMaxPoolSize);
        executor.setQueueCapacity(commonAsyncQueueCapacity);
        executor.setThreadNamePrefix("common-async-");
        executor.setKeepAliveSeconds(60);
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(30);
        executor.initialize();
        log.info("通用异步线程池初始化完成: core={}, max={}, queue={}",
                executor.getCorePoolSize(), executor.getMaxPoolSize(), executor.getQueueCapacity());
        return executor;
    }
}