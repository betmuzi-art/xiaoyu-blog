package com.xiao.yu.ai.dto;

import lombok.Builder;
import lombok.Data;

/**
 * AI 聊天伴侣对话结果
 */
@Data
@Builder
public class AiCompanionChatResponse {

    private String reply;

    private String conversationId;

    private String model;

    private long elapsedMs;
}
