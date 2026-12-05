package com.xiao.yu.ai.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiao.yu.ai.client.OpenAiCompatibleClient;
import com.xiao.yu.ai.config.AiConfig;
import com.xiao.yu.ai.dto.AiAuditRequest;
import com.xiao.yu.ai.dto.AiAuditResponse;
import com.xiao.yu.ai.support.AiJsonParser;
import com.xiao.yu.common.enums.ErrorCode;
import com.xiao.yu.common.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 内容 AI 预审。
 *
 * <p>定位是"辅助判定"，与既有敏感词硬拦截互补：
 * 敏感词负责确定性拦截，AI 负责语义层面的隐晦违规识别。
 * 默认 advisory 模式下仅提供建议，不改变审核结果。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiAuditService {

    /** 送审文本上限，避免超长文章消耗过多 token */
    private static final int MAX_AUDIT_CHARS = 4000;

    /** 合法风险等级 */
    private static final Set<String> LEVELS = Set.of("none", "low", "medium", "high");

    /** 合法处置建议 */
    private static final Set<String> SUGGESTIONS = Set.of("pass", "review", "reject");

    private static final String SYSTEM_PROMPT = """
            你是中文社区的内容审核助手。请判断给定文本是否含有违规风险，输出严格 JSON，不要输出解释文字。
            风险类别包含：涉政敏感、色情低俗、暴力血腥、违法犯罪、辱骂攻击、广告引流、隐私泄露、其他违规。
            JSON 结构：
            {
              "risky": true 或 false,
              "level": "none" | "low" | "medium" | "high",
              "categories": ["命中的风险类别，没有则空数组"],
              "reason": "简述判定依据，40 字以内；无风险时填空字符串",
              "suggestion": "pass" | "review" | "reject"
            }
            判定要求：
            1. 正常的技术讨论、批评意见、情绪化但无攻击性的表达不算违规。
            2. 仅当存在明确证据时才判定 risky=true，避免误伤正常用户。
            3. level 与 suggestion 要一致：high 对应 reject，medium 对应 review，low 对应 review 或 pass。
            """;

    private final OpenAiCompatibleClient aiClient;
    private final AiConfig aiConfig;
    private final AiGuard aiGuard;
    private final ObjectMapper objectMapper;

    /**
     * 对单条文本做风险预审。
     */
    public AiAuditResponse check(AiAuditRequest request) {
        aiGuard.assertFeature(aiConfig.isAuditEnabled(), "内容预审");
        String content = request.getContent();
        if (content == null || content.isBlank()) {
            throw new BusinessException(ErrorCode.AI_INVALID_INPUT, "待审内容不能为空");
        }
        aiGuard.assertAvailable();

        String scene = normalizeScene(request.getScene());
        String text = content.length() <= MAX_AUDIT_CHARS
                ? content
                : content.substring(0, MAX_AUDIT_CHARS);

        String userPrompt = "场景：" + scene + "\n\n文本：\n" + text;
        OpenAiCompatibleClient.ChatResult result = aiClient.chat(SYSTEM_PROMPT, userPrompt);

        JsonNode json = AiJsonParser.parseObject(result.content(), objectMapper);
        if (json == null) {
            // 解析失败时保守返回待人工复核，不擅自放行也不误判拦截
            log.warn("[AiAudit] 模型未返回合法 JSON，返回待复核结果");
            return AiAuditResponse.builder()
                    .risky(false)
                    .level("none")
                    .categories(List.of())
                    .reason("AI 未能给出结构化判定，建议人工复核")
                    .suggestion("review")
                    .model(result.model())
                    .elapsedMs(result.elapsedMs())
                    .build();
        }

        boolean risky = json.path("risky").asBoolean(false);
        String level = json.path("level").asText("none").toLowerCase();
        if (!LEVELS.contains(level)) {
            level = risky ? "medium" : "none";
        }
        String suggestion = json.path("suggestion").asText("pass").toLowerCase();
        if (!SUGGESTIONS.contains(suggestion)) {
            suggestion = risky ? "review" : "pass";
        }

        List<String> categories = new ArrayList<>();
        JsonNode categoriesNode = json.path("categories");
        if (categoriesNode.isArray()) {
            for (JsonNode item : categoriesNode) {
                String value = item.asText("").trim();
                if (!value.isEmpty()) {
                    categories.add(value);
                }
            }
        }

        return AiAuditResponse.builder()
                .risky(risky)
                .level(level)
                .categories(categories)
                .reason(json.path("reason").asText("").trim())
                .suggestion(suggestion)
                .model(result.model())
                .elapsedMs(result.elapsedMs())
                .build();
    }

    /** 场景名映射为模型可读的中文描述 */
    private String normalizeScene(String scene) {
        if (scene == null) {
            return "评论";
        }
        return switch (scene.trim().toLowerCase()) {
            case "message" -> "留言板留言";
            case "article" -> "博客文章";
            case "comment" -> "文章评论";
            default -> "评论";
        };
    }
}
