package com.xiao.yu.ai.service;

import com.xiao.yu.ai.client.OpenAiCompatibleClient;
import com.xiao.yu.ai.config.AiConfig;
import com.xiao.yu.ai.dto.AiRagAskRequest;
import com.xiao.yu.ai.dto.AiRagAskResponse;
import com.xiao.yu.common.enums.ErrorCode;
import com.xiao.yu.common.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 站内 RAG 问答。
 *
 * <p>流程：检索站内文章片段 → 组装上下文 → 让模型基于上下文作答。
 * 上下文为空时明确告知用户站内没有相关资料，避免模型凭空发挥。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiRagService {

    private static final String SYSTEM_PROMPT = """
            你是博客站内的知识问答助手。你只能依据【参考资料】回答用户问题。
            硬性要求：
            1. 如果参考资料不足以回答，直接说明「站内暂未找到相关资料」，不要编造答案或引用外部知识。
            2. 回答使用中文，条理清晰，可适当使用 Markdown 列表与代码块。
            3. 不要在回答里输出参考资料的编号标记，正文自然叙述即可。
            4. 保持简洁，通常不超过 400 字，必要时才展开细节。
            """;

    private static final String NO_DATA_ANSWER = "站内暂未找到与该问题相关的文章资料，可以换个说法再试，或直接在站内搜索相关关键词。";

    private final AiRetrievalService retrievalService;
    private final OpenAiCompatibleClient aiClient;
    private final AiConfig aiConfig;
    private final AiGuard aiGuard;

    /**
     * 回答站内问题。
     *
     * @param request 问答请求
     * @param userId  当前用户 ID，用于配额统计
     */
    public AiRagAskResponse ask(AiRagAskRequest request, Long userId) {
        aiGuard.assertFeature(aiConfig.isRagEnabled(), "站内问答");
        String question = request.getQuestion();
        if (question == null || question.isBlank()) {
            throw new BusinessException(ErrorCode.AI_INVALID_INPUT, "问题不能为空");
        }
        aiGuard.assertAvailable();

        int topK = request.getTopK() != null && request.getTopK() > 0
                ? Math.min(request.getTopK(), 20)
                : aiConfig.getRagTopK();

        AiRetrievalService.RetrievalResult retrieval = retrievalService.retrieve(question, topK);
        List<AiRetrievalService.Hit> hits = retrieval.hits();

        if (hits.isEmpty()) {
            return AiRagAskResponse.builder()
                    .answer(NO_DATA_ANSWER)
                    .references(List.of())
                    .mode(retrieval.mode())
                    .model(aiConfig.getModel())
                    .elapsedMs(0L)
                    .build();
        }

        String context = buildContext(hits);
        String userPrompt = "【参考资料】\n" + context + "\n\n【用户问题】\n" + question;
        OpenAiCompatibleClient.ChatResult result = aiClient.chat(SYSTEM_PROMPT, userPrompt);

        List<AiRagAskResponse.Reference> references = hits.stream()
                .map(hit -> AiRagAskResponse.Reference.builder()
                        .articleId(hit.articleId())
                        .title(hit.title())
                        .snippet(hit.snippet())
                        .score(Math.round(hit.score() * 1000) / 1000.0d)
                        .build())
                .collect(Collectors.toList());

        return AiRagAskResponse.builder()
                .answer(result.content())
                .references(references)
                .mode(retrieval.mode())
                .model(result.model())
                .elapsedMs(result.elapsedMs())
                .build();
    }

    /** 把命中片段拼成带编号的上下文 */
    private String buildContext(List<AiRetrievalService.Hit> hits) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < hits.size(); i++) {
            AiRetrievalService.Hit hit = hits.get(i);
            builder.append("[").append(i + 1).append("] 文章：").append(hit.title()).append("\n");
            builder.append(hit.snippet()).append("\n\n");
        }
        return builder.toString().trim();
    }
}
