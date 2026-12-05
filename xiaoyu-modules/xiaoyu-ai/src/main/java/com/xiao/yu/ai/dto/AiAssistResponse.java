package com.xiao.yu.ai.dto;

import lombok.Builder;
import lombok.Data;

/**
 * AI 写作助手结果
 */
@Data
@Builder
public class AiAssistResponse {

    /** 动作类型回显 */
    private String action;

    /** 处理后的文本 */
    private String result;

    private String model;

    private long elapsedMs;
}
