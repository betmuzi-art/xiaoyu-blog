package com.xiao.yu.ai.vo;

import lombok.Builder;
import lombok.Data;

import java.util.Map;

/**
 * 管理端 AI 状态总览
 */
@Data
@Builder
public class AiStatusVO {

    /** 总开关是否打开 */
    private boolean enabled;

    /** 是否已配置密钥 */
    private boolean configured;

    private String provider;

    private String model;

    /** 是否启用向量检索 */
    private boolean embeddingEnabled;

    /** 各能力开关 */
    private Map<String, Boolean> features;

    /** 今日全局调用量 */
    private long todayCalls;

    /** 连通性状态：true 正常 / false 异常 / null 未检测 */
    private Boolean healthy;

    /** 状态说明 */
    private String message;
}
