package com.xiao.yu.common.service;

import java.util.Optional;

/**
 * 内容 AI 预审网关（定义在 common 层，避免业务模块与 ai 模块循环依赖）。
 *
 * <p>实现类位于 xiaoyu-ai 模块。业务模块通过 {@link Optional} 或
 * {@code ObjectProvider} 注入，未部署 ai 模块时自动跳过，不影响主链路。
 */
public interface AiAuditGateway {

    /**
     * 对文本做 AI 预审。
     *
     * @param content 待审文本
     * @param scene   场景：comment / message / article
     * @return 预审结论；AI 未启用或调用失败时返回 {@link Optional#empty()}
     */
    Optional<Verdict> review(String content, String scene);

    /**
     * 是否启用了严格模式（命中高风险即拦截）。
     * 默认 advisory 模式下发布链路不做拦截，仅后台展示建议。
     */
    boolean strictModeEnabled();

    /**
     * 预审结论
     *
     * @param risky      是否命中风险
     * @param level      风险等级 none/low/medium/high
     * @param reason     判定依据
     * @param suggestion 处置建议 pass/review/reject
     */
    record Verdict(boolean risky, String level, String reason, String suggestion) {

        /** 是否为高风险 */
        public boolean isHighRisk() {
            return "high".equalsIgnoreCase(level);
        }

        /** 是否建议拒绝 */
        public boolean shouldReject() {
            return "reject".equalsIgnoreCase(suggestion);
        }
    }
}
