package com.xiao.yu.ai.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 站内 RAG 问答请求
 */
@Data
public class AiRagAskRequest {

    @NotBlank(message = "问题不能为空")
    private String question;

    /** 检索片段数量，缺省取配置值 */
    private Integer topK;
}
