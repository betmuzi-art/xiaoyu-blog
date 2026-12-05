package com.xiao.yu.ai.support;

import com.xiao.yu.ai.config.AiConfig;
import com.xiao.yu.ai.dto.AiAuditRequest;
import com.xiao.yu.ai.dto.AiAuditResponse;
import com.xiao.yu.ai.service.AiAuditService;
import com.xiao.yu.common.service.AiAuditGateway;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * {@link AiAuditGateway} 的 AI 模块实现。
 *
 * <p>所有异常在此吞掉并返回空结果：内容发布是主链路，
 * 不能因为 AI 服务抖动导致用户无法发布。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AiAuditGatewayImpl implements AiAuditGateway {

    private final AiAuditService auditService;
    private final AiConfig aiConfig;

    @Override
    public Optional<Verdict> review(String content, String scene) {
        if (!aiConfig.isAuditEnabled() || !aiConfig.isAvailable()) {
            return Optional.empty();
        }
        if (content == null || content.isBlank()) {
            return Optional.empty();
        }
        try {
            AiAuditRequest request = new AiAuditRequest();
            request.setContent(content);
            request.setScene(scene);
            AiAuditResponse response = auditService.check(request);
            return Optional.of(new Verdict(
                    response.isRisky(),
                    response.getLevel(),
                    response.getReason(),
                    response.getSuggestion()));
        } catch (Exception e) {
            // 预审失败不阻断发布，只留痕
            log.warn("[AiAuditGateway] 预审调用失败，跳过 AI 判定: scene={}, reason={}", scene, e.getMessage());
            return Optional.empty();
        }
    }

    @Override
    public boolean strictModeEnabled() {
        return aiConfig.isAuditEnabled() && aiConfig.isStrictAudit() && aiConfig.isAvailable();
    }
}
