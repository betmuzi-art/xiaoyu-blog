package com.xiao.yu.ai.service;

import com.xiao.yu.ai.client.OpenAiCompatibleClient;
import com.xiao.yu.ai.config.AiConfig;
import com.xiao.yu.ai.vo.AiStatusVO;
import com.xiao.yu.ai.vo.AiTestVO;
import com.xiao.yu.common.service.SysConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 管理端 AI 运营服务：状态总览、连通性测试、配置读写。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiAdminService {

    private final AiConfig aiConfig;
    private final OpenAiCompatibleClient aiClient;
    private final AiQuotaService quotaService;
    private final SysConfigService sysConfigService;

    /** 状态总览。不发起真实模型调用，避免每次打开页面都产生费用 */
    public AiStatusVO getStatus() {
        boolean enabled = aiConfig.isEnabled();
        boolean configured = aiConfig.isConfigured();

        Map<String, Boolean> features = new LinkedHashMap<>();
        features.put("summary", aiConfig.isSummaryEnabled());
        features.put("writingAssist", aiConfig.isWritingAssistEnabled());
        features.put("rag", aiConfig.isRagEnabled());
        features.put("audit", aiConfig.isAuditEnabled());
        features.put("companion", aiConfig.isChatCompanionEnabled());

        String message;
        if (!enabled) {
            message = "AI 功能已关闭";
        } else if (!configured) {
            message = "尚未配置 API Key";
        } else {
            message = "配置已就绪，可执行连通性测试";
        }

        return AiStatusVO.builder()
                .enabled(enabled)
                .configured(configured)
                .provider(aiConfig.getProvider())
                .model(aiConfig.getModel())
                .embeddingEnabled(aiConfig.isEmbeddingEnabled())
                .features(features)
                .todayCalls(quotaService.getGlobalTodayUsage())
                .healthy(null)
                .message(message)
                .build();
    }

    /** 连通性测试：发一次极短对话，验证地址、密钥与模型是否可用 */
    public AiTestVO testConnection() {
        if (!aiConfig.isEnabled()) {
            return AiTestVO.builder()
                    .success(false)
                    .message("AI 功能未启用，请先打开总开关")
                    .build();
        }
        if (!aiConfig.isConfigured()) {
            return AiTestVO.builder()
                    .success(false)
                    .message("尚未填写 API Key")
                    .build();
        }
        long start = System.currentTimeMillis();
        try {
            OpenAiCompatibleClient.ChatResult result = aiClient.chat(
                    "你是连通性检测助手，只需回复「OK」。",
                    "请回复 OK",
                    // 用极低输出上限，尽量少耗 token
                    0.0,
                    16);
            return AiTestVO.builder()
                    .success(true)
                    .model(result.model())
                    .elapsedMs(result.elapsedMs())
                    .reply(result.content())
                    .message("连接正常")
                    .build();
        } catch (Exception e) {
            long elapsed = System.currentTimeMillis() - start;
            log.warn("[AiAdmin] 连通性测试失败: {}", e.getMessage());
            return AiTestVO.builder()
                    .success(false)
                    .elapsedMs(elapsed)
                    .message(e.getMessage() == null ? "连接失败" : e.getMessage())
                    .build();
        }
    }

    /** 保存 ai 分组配置，处理密钥脱敏回填 */
    public void saveConfig(Map<String, String> configs) {
        if (configs == null || configs.isEmpty()) {
            return;
        }
        Map<String, String> toSave = new LinkedHashMap<>(configs);

        // 前端回传脱敏占位值时说明用户没改密钥，移除该字段以保留数据库原值
        if (AiConfig.looksMasked(toSave.get("apiKey"))) {
            toSave.remove("apiKey");
        }
        sysConfigService.saveGroupConfig(AiConfig.GROUP, toSave);
        log.info("[AiAdmin] 已保存 ai 配置: {} 项", toSave.size());
    }

    /** 读取配置给前端，密钥脱敏后再返回 */
    public Map<String, String> getConfigForAdmin() {
        Map<String, String> config = new LinkedHashMap<>(sysConfigService.getGroupConfig(AiConfig.GROUP));
        config.put("apiKey", AiConfig.maskApiKey(config.get("apiKey")));
        return config;
    }
}
