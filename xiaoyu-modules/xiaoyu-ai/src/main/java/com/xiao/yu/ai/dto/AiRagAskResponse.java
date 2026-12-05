package com.xiao.yu.ai.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * 站内 RAG 问答结果
 */
@Data
@Builder
public class AiRagAskResponse {

    /** 回答正文（Markdown） */
    private String answer;

    /** 引用的站内文章 */
    private List<Reference> references;

    /** 检索模式：vector 向量检索 / keyword 关键词降级 */
    private String mode;

    private String model;

    private long elapsedMs;

    /**
     * 引用片段
     */
    @Data
    @Builder
    public static class Reference {
        private Long articleId;
        private String title;
        /** 命中片段摘要 */
        private String snippet;
        /** 相关度分数，0~1 */
        private double score;
    }
}
