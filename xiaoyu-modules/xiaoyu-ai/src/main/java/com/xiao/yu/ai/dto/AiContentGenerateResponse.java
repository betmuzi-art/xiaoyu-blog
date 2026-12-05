package com.xiao.yu.ai.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * 文章摘要 / 关键词 / 标签生成结果
 */
@Data
@Builder
public class AiContentGenerateResponse {

    /** 摘要，150 字以内 */
    private String summary;

    /** SEO 关键词 */
    private List<String> keywords;

    /** 推荐标签 */
    private List<String> tags;

    /** 实际使用的模型 */
    private String model;

    /** 耗时（毫秒） */
    private long elapsedMs;
}
