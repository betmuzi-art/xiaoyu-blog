package com.xiao.yu.ai.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * AI 聊天伴侣对话请求
 */
@Data
public class AiCompanionChatRequest {

    @NotBlank(message = "消息内容不能为空")
    private String message;

    /** 会话标识，首次可不传，由服务端按用户维度生成 */
    private String conversationId;
}
