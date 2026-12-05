package com.xiao.yu.ai.support;

import com.xiao.yu.common.service.SysConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * AI 配置项初始化器。
 *
 * <p>在应用启动后，为 sys_config 的 ai 分组补齐缺失的默认配置项。
 * 使用「只补缺失、不覆盖已有值」的幂等策略，避免重启把管理端改过的配置冲掉。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AiConfigInitializer {

    /** 配置键 -> [默认值, 说明] */
    private static final Map<String, String[]> DEFAULTS = buildDefaults();

    private final SysConfigService sysConfigService;

    private final Object initMonitor = new Object();

    private volatile boolean initialized;

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        ensureInitialized();
    }

    public void ensureInitialized() {
        if (initialized) {
            return;
        }
        synchronized (initMonitor) {
            if (initialized) {
                return;
            }
            try {
                Map<String, String> existing = sysConfigService.getGroupConfig("ai");
                Map<String, String> missing = new LinkedHashMap<>();
                for (Map.Entry<String, String[]> entry : DEFAULTS.entrySet()) {
                    if (!existing.containsKey(entry.getKey())) {
                        missing.put(entry.getKey(), entry.getValue()[0]);
                    }
                }
                if (missing.isEmpty()) {
                    log.info("[AiConfigInitializer] ai 分组配置已完整，共 {} 项", existing.size());
                } else {
                    sysConfigService.saveGroupConfig("ai", missing);
                    log.info("[AiConfigInitializer] 已补齐 {} 项 ai 配置: {}", missing.size(), missing.keySet());
                }
                initialized = true;
            } catch (Exception e) {
                // 初始化失败不应阻断启动，下次启动会重试
                log.error("[AiConfigInitializer] 初始化 ai 配置失败", e);
            }
        }
    }

    private static Map<String, String[]> buildDefaults() {
        Map<String, String[]> defaults = new LinkedHashMap<>();
        defaults.put("enabled", new String[]{"false", "AI 功能总开关"});
        defaults.put("provider", new String[]{"deepseek", "模型供应商标识"});
        defaults.put("baseUrl", new String[]{"https://api.deepseek.com/v1", "OpenAI 兼容接口地址"});
        defaults.put("apiKey", new String[]{"", "模型服务密钥，敏感信息"});
        defaults.put("model", new String[]{"deepseek-chat", "对话模型名称"});
        defaults.put("embeddingModel", new String[]{"", "向量模型名称，留空则 RAG 降级为关键词检索"});
        defaults.put("temperature", new String[]{"0.7", "采样温度，越大越发散"});
        defaults.put("maxTokens", new String[]{"1024", "单次输出 token 上限"});
        defaults.put("timeoutSeconds", new String[]{"60", "请求超时时间，单位秒"});
        defaults.put("summaryEnabled", new String[]{"true", "文章摘要/关键词/标签生成开关"});
        defaults.put("writingAssistEnabled", new String[]{"true", "AI 写作助手开关"});
        defaults.put("ragEnabled", new String[]{"true", "站内 RAG 问答开关"});
        defaults.put("auditEnabled", new String[]{"false", "内容 AI 预审开关"});
        defaults.put("auditMode", new String[]{"advisory", "预审模式：advisory 仅提示，strict 命中即拦截"});
        defaults.put("chatCompanionEnabled", new String[]{"false", "AI 聊天伴侣开关"});
        defaults.put("chatCompanionName", new String[]{"小羽", "AI 聊天伴侣昵称"});
        defaults.put("chatCompanionPrompt", new String[]{"", "AI 聊天伴侣人设提示词，留空使用内置默认"});
        defaults.put("ragTopK", new String[]{"5", "RAG 检索返回的片段数"});
        defaults.put("dailyQuotaPerUser", new String[]{"100", "每用户每日 AI 调用上限，0 表示不限制"});
        return defaults;
    }
}
