package com.xiao.yu.ai.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 文章摘要 / 关键词 / 标签生成请求
 */
@Data
public class AiContentGenerateRequest {

    /** 文章标题 */
    private String title;

    /** Markdown 正文 */
    @NotBlank(message = "文章内容不能为空")
    private String content;

    /** 是否需要生成标签，默认需要 */
    private Boolean wantTags = true;

    /** 是否需要生成关键词，默认需要 */
    private Boolean wantKeywords = true;
}
