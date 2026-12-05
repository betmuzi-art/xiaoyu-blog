package com.xiao.yu.ai.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiao.yu.ai.client.OpenAiCompatibleClient;
import com.xiao.yu.ai.config.AiConfig;
import com.xiao.yu.ai.dto.AiCompanionChatRequest;
import com.xiao.yu.ai.dto.AiCompanionChatResponse;
import com.xiao.yu.ai.vo.AiCompanionProfileVO;
import com.xiao.yu.common.enums.ErrorCode;
import com.xiao.yu.common.exception.BusinessException;
import com.xiao.yu.framework.utils.RedisUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * AI 聊天伴侣。
 *
 * <p>以"站内一个特殊好友"的形态存在，因此不需要在 chat 模块建表：
 * 对话历史按用户维度保存在 Redis 中，仅保留最近若干轮用于多轮上下文。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiCompanionService {

    /** 保留的历史轮数（一轮 = 用户 1 条 + 助手 1 条） */
    private static final int MAX_HISTORY_TURNS = 10;

    /** 会话历史缓存 TTL：7 天 */
    private static final long HISTORY_TTL = 7 * 24 * 60 * 60L;

    /** 单条消息上限，防止超长输入 */
    private static final int MAX_MESSAGE_CHARS = 2000;

    private static final String HISTORY_KEY_PREFIX = "ai:companion:history:";

    private final OpenAiCompatibleClient aiClient;
    private final AiConfig aiConfig;
    private final AiGuard aiGuard;
    private final RedisUtil redisUtil;
    private final ObjectMapper objectMapper;

    /** 获取机器人资料，用于前端决定是否展示入口 */
    public AiCompanionProfileVO getProfile() {
        boolean enabled = aiConfig.isChatCompanionEnabled() && aiConfig.isAvailable();
        return AiCompanionProfileVO.builder()
                .enabled(enabled)
                .name(aiConfig.getChatCompanionName())
                .avatarUrl("")
                .description("站内 AI 助手，可以陪你聊聊技术与日常")
                .build();
    }

    /**
     * 与机器人对话。
     *
     * @param request 请求体
     * @param userId  当前用户 ID
     */
    public AiCompanionChatResponse chat(AiCompanionChatRequest request, Long userId) {
        aiGuard.assertFeature(aiConfig.isChatCompanionEnabled(), "AI 聊天伴侣");
        aiGuard.assertAvailable();
        String message = request.getMessage();
        if (message == null || message.isBlank()) {
            throw new BusinessException(ErrorCode.AI_INVALID_INPUT, "消息内容不能为空");
        }
        if (message.length() > MAX_MESSAGE_CHARS) {
            throw new BusinessException(ErrorCode.AI_INVALID_INPUT,
                    "消息长度不能超过 " + MAX_MESSAGE_CHARS + " 字");
        }

        String conversationId = buildConversationId(request.getConversationId(), userId);
        List<HistoryEntry> history = loadHistory(conversationId);

        // system 人设 + 历史上下文 + 本轮用户输入
        List<OpenAiCompatibleClient.Message> messages = new ArrayList<>();
        messages.add(OpenAiCompatibleClient.Message.system(aiConfig.getChatCompanionPrompt()));
        for (HistoryEntry entry : history) {
            messages.add(new OpenAiCompatibleClient.Message(
                    "user".equals(entry.role())
                            ? OpenAiCompatibleClient.Role.USER
                            : OpenAiCompatibleClient.Role.ASSISTANT,
                    entry.content()));
        }
        messages.add(OpenAiCompatibleClient.Message.user(message.trim()));

        OpenAiCompatibleClient.ChatResult result = aiClient.chat(messages, null, null);

        history.add(new HistoryEntry("user", message.trim()));
        history.add(new HistoryEntry("assistant", result.content()));
        saveHistory(conversationId, history);

        return AiCompanionChatResponse.builder()
                .reply(result.content())
                .conversationId(conversationId)
                .model(result.model())
                .elapsedMs(result.elapsedMs())
                .build();
    }

    /** 清空当前用户的对话历史 */
    public void resetHistory(Long userId) {
        try {
            redisUtil.delete(HISTORY_KEY_PREFIX + userId);
        } catch (Exception e) {
            log.warn("[AiCompanion] 清空历史失败: userId={}", userId, e);
        }
    }

    /**
     * 会话 ID 归一化。
     *
     * <p>为避免越权读取他人上下文，会话 ID 强制以当前用户为前缀，
     * 前端传入的 conversationId 只做后缀区分（预留多会话能力）。
     */
    private String buildConversationId(String requested, Long userId) {
        if (userId == null) {
            throw new BusinessException(ErrorCode.SYS_UNAUTHORIZED);
        }
        if (requested == null || requested.isBlank()) {
            return String.valueOf(userId);
        }
        String suffix = requested.startsWith(String.valueOf(userId))
                ? requested.substring(String.valueOf(userId).length())
                : requested;
        String cleaned = suffix.replaceAll("[^a-zA-Z0-9_-]", "");
        return userId + (cleaned.isEmpty() ? "" : "_" + cleaned);
    }

    private List<HistoryEntry> loadHistory(String conversationId) {
        try {
            String json = redisUtil.getString(HISTORY_KEY_PREFIX + conversationId);
            if (json == null || json.isBlank()) {
                return new ArrayList<>();
            }
            HistoryEntry[] entries = objectMapper.readValue(json, HistoryEntry[].class);
            List<HistoryEntry> list = new ArrayList<>();
            for (HistoryEntry entry : entries) {
                if (entry != null && entry.content() != null && entry.role() != null) {
                    list.add(entry);
                }
            }
            return list;
        } catch (Exception e) {
            log.warn("[AiCompanion] 读取历史失败，按空历史处理: conversationId={}", conversationId, e);
            return new ArrayList<>();
        }
    }

    private void saveHistory(String conversationId, List<HistoryEntry> history) {
        // 只保留最近 N 轮，避免上下文无限增长
        int maxEntries = MAX_HISTORY_TURNS * 2;
        List<HistoryEntry> trimmed = history.size() <= maxEntries
                ? history
                : new ArrayList<>(history.subList(history.size() - maxEntries, history.size()));
        try {
            String json = objectMapper.writeValueAsString(trimmed);
            redisUtil.setString(HISTORY_KEY_PREFIX + conversationId, json, HISTORY_TTL);
        } catch (Exception e) {
            log.warn("[AiCompanion] 保存历史失败: conversationId={}", conversationId, e);
        }
    }

    /** 历史条目 */
    public record HistoryEntry(String role, String content) {
    }
}
