package com.xiao.yu.ai.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * 内容 AI 预审结果
 */
@Data
@Builder
public class AiAuditResponse {

    /** 是否命中风险 */
    private boolean risky;

    /** 风险等级：none / low / medium / high */
    private String level;

    /** 风险类别 */
    private List<String> categories;

    /** 命中原因说明 */
    private String reason;

    /** 处置建议：pass / review / reject */
    private String suggestion;

    private String model;

    private long elapsedMs;
}
