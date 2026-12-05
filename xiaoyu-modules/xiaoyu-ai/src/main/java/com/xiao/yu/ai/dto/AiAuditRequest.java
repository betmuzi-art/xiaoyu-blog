package com.xiao.yu.ai.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 内容 AI 预审请求
 */
@Data
public class AiAuditRequest {

    @NotBlank(message = "待审内容不能为空")
    private String content;

    /** 场景：comment 评论 / message 留言 / article 文章 */
    private String scene = "comment";
}
