package com.xiao.yu.ai.service;

import com.xiao.yu.ai.config.AiConfig;
import com.xiao.yu.common.enums.ErrorCode;
import com.xiao.yu.common.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * AI 可用性守卫。
 *
 * <p>把「总开关关闭」与「未填写密钥」区分开来，给出可操作的提示，
 * 避免后台只关了开关时却提示用户去填密钥。
 */
@Component
@RequiredArgsConstructor
public class AiGuard {

    private final AiConfig aiConfig;

    /**
     * 校验 AI 可用，不可用时抛出带明确原因的业务异常。
     */
    public void assertAvailable() {
        if (!aiConfig.isEnabled()) {
            throw new BusinessException(ErrorCode.AI_DISABLED, "AI 功能已关闭，请联系管理员开启");
        }
        if (!aiConfig.isConfigured()) {
            throw new BusinessException(ErrorCode.AI_NOT_CONFIGURED);
        }
    }

    /**
     * 校验某项能力开关。
     *
     * @param enabled     该能力是否启用
     * @param featureName 能力名称，用于提示
     */
    public void assertFeature(boolean enabled, String featureName) {
        if (!enabled) {
            throw new BusinessException(ErrorCode.AI_DISABLED, featureName + "功能未启用");
        }
    }
}
