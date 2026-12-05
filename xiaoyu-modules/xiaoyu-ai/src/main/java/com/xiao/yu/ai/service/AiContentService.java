package com.xiao.yu.ai.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiao.yu.ai.client.OpenAiCompatibleClient;
import com.xiao.yu.ai.config.AiConfig;
import com.xiao.yu.ai.dto.AiContentGenerateRequest;
import com.xiao.yu.ai.dto.AiContentGenerateResponse;
import com.xiao.yu.ai.support.AiJsonParser;
import com.xiao.yu.common.enums.ErrorCode;
import com.xiao.yu.common.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 文章摘要 / 关键词 / 标签生成。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiContentService {

    /** 送入模型的正文字符上限，避免超长文章撑爆上下文与费用 */
    private static final int MAX_CONTENT_CHARS = 6000;

    private static final String SYSTEM_PROMPT = """
            你是中文技术博客的资深编辑。请阅读用户提供的文章，输出严格的 JSON，不要输出任何解释文字。
            JSON 结构：
            {
              "summary": "150 字以内的中文摘要，概括文章解决的问题与结论，不要出现『本文』开头的空话",
              "keywords": ["3-5 个用于 SEO 的中文关键词"],
              "tags": ["3-5 个适合作为博客标签的短词，2-8 个字，不含#号"]
            }
            要求：
            1. 全部使用中文，专有名词可保留英文。
            2. 摘要必须基于原文事实，禁止编造文中没有的信息。
            3. tags 侧重技术栈与主题，keywords 侧重搜索意图。
            """;

    private final OpenAiCompatibleClient aiClient;
    private final AiConfig aiConfig;
    private final AiGuard aiGuard;
    private final ObjectMapper objectMapper;

    /**
     * 生成摘要、关键词、标签。
     *
     * @param request 请求体
     * @return 生成结果，模型返回不合法时回退为基于原文的兜底摘要
     */
    public AiContentGenerateResponse generate(AiContentGenerateRequest request) {
        aiGuard.assertFeature(aiConfig.isSummaryEnabled(), "内容摘要");
        String content = request.getContent();
        if (content == null || content.isBlank()) {
            throw new BusinessException(ErrorCode.AI_INVALID_INPUT, "文章内容不能为空");
        }
        aiGuard.assertAvailable();

        String title = request.getTitle() == null ? "" : request.getTitle().trim();
        String truncated = truncate(content);

        String userPrompt = "标题：" + (title.isEmpty() ? "（未提供）" : title)
                + "\n\n正文：\n" + truncated;

        OpenAiCompatibleClient.ChatResult result = aiClient.chat(SYSTEM_PROMPT, userPrompt);

        JsonNode json = AiJsonParser.parseObject(result.content(), objectMapper);
        if (json == null) {
            // 模型没按格式返回时，至少保证摘要可用，不让前端空手而归
            log.warn("[AiContent] 模型未返回合法 JSON，使用兜底摘要");
            return AiContentGenerateResponse.builder()
                    .summary(buildFallbackSummary(result.content(), content))
                    .keywords(List.of())
                    .tags(List.of())
                    .model(result.model())
                    .elapsedMs(result.elapsedMs())
                    .build();
        }

        String summary = json.path("summary").asText("").trim();
        if (summary.isEmpty()) {
            summary = buildFallbackSummary(null, content);
        }

        List<String> keywords = Boolean.FALSE.equals(request.getWantKeywords())
                ? List.of()
                : readStringArray(json, "keywords", 8);
        List<String> tags = Boolean.FALSE.equals(request.getWantTags())
                ? List.of()
                : readStringArray(json, "tags", 8);

        return AiContentGenerateResponse.builder()
                .summary(summary)
                .keywords(keywords)
                .tags(tags)
                .model(result.model())
                .elapsedMs(result.elapsedMs())
                .build();
    }

    /** 读取字符串数组并去重、限长 */
    private List<String> readStringArray(JsonNode json, String field, int maxSize) {
        JsonNode node = json.path(field);
        if (!node.isArray()) {
            return List.of();
        }
        Set<String> values = new LinkedHashSet<>();
        for (JsonNode item : node) {
            String value = item.asText("").trim();
            // 去掉模型可能加上的 # 前缀与多余空白
            value = value.replaceAll("^#+", "").trim();
            if (!value.isEmpty() && value.length() <= 30) {
                values.add(value);
            }
            if (values.size() >= maxSize) {
                break;
            }
        }
        return new ArrayList<>(values);
    }

    /** 正文截断，保留语义完整性 */
    private String truncate(String content) {
        return content.length() <= MAX_CONTENT_CHARS
                ? content
                : content.substring(0, MAX_CONTENT_CHARS) + "\n\n（正文过长，以上为前部分内容）";
    }

    /** 兜底摘要：优先用模型输出，其次截取正文 */
    private String buildFallbackSummary(String modelOutput, String content) {
        String source = modelOutput != null && !modelOutput.isBlank() ? modelOutput : content;
        String cleaned = source.replaceAll("[#*`>\\[\\]]", " ")
                .replaceAll("\\s+", " ")
                .trim();
        return cleaned.length() <= 150 ? cleaned : cleaned.substring(0, 150) + "...";
    }
}
