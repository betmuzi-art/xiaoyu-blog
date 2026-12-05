package com.xiao.yu.ai.controller;

import com.xiao.yu.ai.dto.AiAssistRequest;
import com.xiao.yu.ai.dto.AiAssistResponse;
import com.xiao.yu.ai.dto.AiAuditRequest;
import com.xiao.yu.ai.dto.AiAuditResponse;
import com.xiao.yu.ai.dto.AiCompanionChatRequest;
import com.xiao.yu.ai.dto.AiCompanionChatResponse;
import com.xiao.yu.ai.dto.AiContentGenerateRequest;
import com.xiao.yu.ai.dto.AiContentGenerateResponse;
import com.xiao.yu.ai.dto.AiRagAskRequest;
import com.xiao.yu.ai.dto.AiRagAskResponse;
import com.xiao.yu.ai.service.AiAssistService;
import com.xiao.yu.ai.service.AiAuditService;
import com.xiao.yu.ai.service.AiCompanionService;
import com.xiao.yu.ai.service.AiContentService;
import com.xiao.yu.ai.service.AiQuotaService;
import com.xiao.yu.ai.service.AiRagService;
import com.xiao.yu.ai.vo.AiCompanionProfileVO;
import com.xiao.yu.common.annotation.RateLimit;
import com.xiao.yu.common.enums.RateLimitType;
import com.xiao.yu.common.result.Result;
import com.xiao.yu.framework.web.BaseController;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * AI 能力接口（前台使用）。
 *
 * <p>所有接口都需要登录（由 SaTokenConfig 的统一拦截处理），
 * 并按用户维度做每日配额控制与接口级限流，避免模型费用被滥用。
 */
@Slf4j
@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiController extends BaseController {

    private final AiContentService contentService;
    private final AiAssistService assistService;
    private final AiRagService ragService;
    private final AiAuditService auditService;
    private final AiCompanionService companionService;
    private final AiQuotaService quotaService;

    /**
     * 生成文章摘要、关键词、标签。
     */
    @PostMapping("/content/generate")
    @RateLimit(type = RateLimitType.USER, maxRequests = 20, timeWindow = 60, description = "AI 生成摘要")
    public Result<AiContentGenerateResponse> generateContent(
            @RequestBody @Valid AiContentGenerateRequest request) {
        Long userId = getCurrentUserIdOrThrow();
        quotaService.checkAndConsume(userId);
        AiContentGenerateResponse response = contentService.generate(request);
        quotaService.recordGlobal();
        return Result.success(response);
    }

    /**
     * AI 写作助手：续写 / 润色 / 改标题等。
     */
    @PostMapping("/content/assist")
    @RateLimit(type = RateLimitType.USER, maxRequests = 20, timeWindow = 60, description = "AI 写作助手")
    public Result<AiAssistResponse> assist(@RequestBody @Valid AiAssistRequest request) {
        Long userId = getCurrentUserIdOrThrow();
        quotaService.checkAndConsume(userId);
        AiAssistResponse response = assistService.assist(request);
        quotaService.recordGlobal();
        return Result.success(response);
    }

    /**
     * 站内 RAG 问答。
     */
    @PostMapping("/rag/ask")
    @RateLimit(type = RateLimitType.USER, maxRequests = 10, timeWindow = 60, description = "站内 AI 问答")
    public Result<AiRagAskResponse> ask(@RequestBody @Valid AiRagAskRequest request) {
        Long userId = getCurrentUserIdOrThrow();
        quotaService.checkAndConsume(userId);
        AiRagAskResponse response = ragService.ask(request, userId);
        quotaService.recordGlobal();
        return Result.success(response);
    }

    /**
     * 内容 AI 预审。
     *
     * <p>前台也可调用（例如发布前自检），因此不额外限制为管理员。
     */
    @PostMapping("/audit/check")
    @RateLimit(type = RateLimitType.USER, maxRequests = 20, timeWindow = 60, description = "AI 内容预审")
    public Result<AiAuditResponse> checkAudit(@RequestBody @Valid AiAuditRequest request) {
        Long userId = getCurrentUserIdOrThrow();
        quotaService.checkAndConsume(userId);
        AiAuditResponse response = auditService.check(request);
        quotaService.recordGlobal();
        return Result.success(response);
    }

    /**
     * 获取 AI 聊天伴侣资料。
     */
    @GetMapping("/companion/profile")
    public Result<AiCompanionProfileVO> companionProfile() {
        return Result.success(companionService.getProfile());
    }

    /**
     * 与 AI 聊天伴侣对话。
     */
    @PostMapping("/companion/chat")
    @RateLimit(type = RateLimitType.USER, maxRequests = 30, timeWindow = 60, description = "AI 聊天")
    public Result<AiCompanionChatResponse> companionChat(
            @RequestBody @Valid AiCompanionChatRequest request) {
        Long userId = getCurrentUserIdOrThrow();
        quotaService.checkAndConsume(userId);
        AiCompanionChatResponse response = companionService.chat(request, userId);
        quotaService.recordGlobal();
        return Result.success(response);
    }
}
