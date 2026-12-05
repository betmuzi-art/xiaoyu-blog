package com.xiao.yu.ai.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * AI 写作助手请求
 */
@Data
public class AiAssistRequest {

    /**
     * 动作类型：
     * continue 续写 / polish 润色 / rewrite_title 改标题 /
     * shorten 缩写 / expand 扩写 / custom 自定义
     */
    @NotBlank(message = "动作类型不能为空")
    private String action;

    /** 文章标题，改标题场景可只传标题 */
    private String title;

    /** 正文片段或完整正文 */
    private String content;

    /** 自定义指令，action=custom 时必填 */
    private String instruction;
}
