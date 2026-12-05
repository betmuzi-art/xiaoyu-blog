package com.xiao.yu.ai.vo;

import lombok.Builder;
import lombok.Data;

/**
 * AI 连通性测试结果
 */
@Data
@Builder
public class AiTestVO {

    private boolean success;

    private String model;

    private long elapsedMs;

    /** 模型回显内容 */
    private String reply;

    /** 失败原因 */
    private String message;
}
