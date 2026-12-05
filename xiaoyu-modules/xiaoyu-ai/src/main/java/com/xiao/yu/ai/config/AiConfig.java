package com.xiao.yu.ai.config;

import com.xiao.yu.common.service.SysConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * AI 配置读取器。
 *
 * <p>配置统一落在 sys_config 的 ai 分组，管理端修改后无需重启即可生效，
 * 因此这里不做本地缓存，每次按需读取（sys_config 查询成本低，且调用频率受配额约束）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AiConfig {

    /** sys_config 中的配置分组名 */
    public static final String GROUP = "ai";

    /** API Key 脱敏后返回给前端的掩码前缀 */
    private static final String MASK_PREFIX = "sk-****";

    /** yml 兜底配置出现时用于标记来源，便于排查 */
    private final SysConfigService sysConfigService;

    public String get(String key, String defaultValue) {
        try {
            String value = sysConfigService.getConfigValue(GROUP, key, defaultValue);
            return value == null || value.isBlank() ? defaultValue : value.trim();
        } catch (Exception e) {
            log.warn("[AiConfig] 读取配置失败，使用默认值: key={}, default={}", key, defaultValue, e);
            return defaultValue;
        }
    }

    public boolean getBoolean(String key, boolean defaultValue) {
        return Boolean.parseBoolean(get(key, Boolean.toString(defaultValue)));
    }

    public int getInt(String key, int defaultValue) {
        try {
            return Integer.parseInt(get(key, Integer.toString(defaultValue)));
        } catch (NumberFormatException e) {
            log.warn("[AiConfig] 配置不是合法整数，使用默认值: key={}, default={}", key, defaultValue);
            return defaultValue;
        }
    }

    public double getDouble(String key, double defaultValue) {
        try {
            return Double.parseDouble(get(key, Double.toString(defaultValue)));
        } catch (NumberFormatException e) {
            log.warn("[AiConfig] 配置不是合法小数，使用默认值: key={}, default={}", key, defaultValue);
            return defaultValue;
        }
    }

    /** AI 总开关 */
    public boolean isEnabled() {
        return getBoolean("enabled", false);
    }

    /** 是否已配置密钥（总开关之外的可用性判断） */
    public boolean isConfigured() {
        String apiKey = getApiKey();
        return apiKey != null && !apiKey.isBlank();
    }

    /** AI 是否真正可用：总开关打开且密钥已配置 */
    public boolean isAvailable() {
        return isEnabled() && isConfigured();
    }

    public String getProvider() {
        return get("provider", "deepseek");
    }

    public String getBaseUrl() {
        String baseUrl = get("baseUrl", "https://api.deepseek.com/v1");
        return baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }

    /** 明文 API Key，仅用于服务端发起请求，禁止直接返回前端 */
    public String getApiKey() {
        return get("apiKey", "");
    }

    public String getModel() {
        return get("model", "deepseek-chat");
    }

    public String getEmbeddingModel() {
        return get("embeddingModel", "");
    }

    /** 是否支持向量化（未配置向量模型时 RAG 降级为关键词检索） */
    public boolean isEmbeddingEnabled() {
        String model = getEmbeddingModel();
        return model != null && !model.isBlank();
    }

    public double getTemperature() {
        return getDouble("temperature", 0.7);
    }

    public int getMaxTokens() {
        return getInt("maxTokens", 1024);
    }

    public int getTimeoutSeconds() {
        return getInt("timeoutSeconds", 60);
    }

    public boolean isSummaryEnabled() {
        return getBoolean("summaryEnabled", true);
    }

    public boolean isWritingAssistEnabled() {
        return getBoolean("writingAssistEnabled", true);
    }

    public boolean isRagEnabled() {
        return getBoolean("ragEnabled", true);
    }

    public boolean isAuditEnabled() {
        return getBoolean("auditEnabled", false);
    }

    /** 审核模式：advisory 仅提示；strict 命中高风险即拦截 */
    public String getAuditMode() {
        return get("auditMode", "advisory");
    }

    public boolean isStrictAudit() {
        return "strict".equalsIgnoreCase(getAuditMode());
    }

    public boolean isChatCompanionEnabled() {
        return getBoolean("chatCompanionEnabled", false);
    }

    public String getChatCompanionName() {
        return get("chatCompanionName", "小羽");
    }

    public String getChatCompanionPrompt() {
        return get("chatCompanionPrompt", DEFAULT_COMPANION_PROMPT);
    }

    public int getRagTopK() {
        return Math.max(1, Math.min(getInt("ragTopK", 5), 20));
    }

    public int getDailyQuotaPerUser() {
        return getInt("dailyQuotaPerUser", 100);
    }

    /**
     * 把明文 key 脱敏后再返回给前端。
     * 保留前 3 位与后 4 位，中间统一替换，避免密钥泄漏到浏览器控制台。
     */
    public static String maskApiKey(String apiKey) {
        if (apiKey == null || apiKey.isBlank()) {
            return "";
        }
        if (apiKey.length() <= 8) {
            return MASK_PREFIX;
        }
        return apiKey.substring(0, 3) + "****" + apiKey.substring(apiKey.length() - 4);
    }

    /** 判断前端回传的是否为脱敏占位值（此时应保留数据库原值，不覆盖真实 key） */
    public static boolean looksMasked(String apiKey) {
        return apiKey != null && apiKey.contains("****");
    }

    /** 内置默认人设，管理端留空时使用 */
    private static final String DEFAULT_COMPANION_PROMPT =
            "你是博客社区里的 AI 助手，名字叫小羽。说话简洁、温和、有耐心。"
                    + "回答以中文为主，遇到技术问题给出可执行的步骤，不要编造不确定的信息。";
}
