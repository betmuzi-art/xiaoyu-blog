package com.xiao.yu.chat.websocket.handler;

import com.fasterxml.jackson.databind.JsonNode;
import com.xiao.yu.chat.vo.ChatMessageVO;
import com.xiao.yu.chat.service.ChatService;
import com.xiao.yu.chat.cache.ImCacheService;
import com.xiao.yu.chat.websocket.MessageHandler;
import com.xiao.yu.chat.websocket.WebSocketMessageSender;
import com.xiao.yu.framework.support.FeatureToggleService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * 消息撤回处理器
 * 通过 WebSocket 实时通知相关用户消息已被撤回
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RecallMessageHandler implements MessageHandler {

    private final ChatService chatService;
    private final WebSocketMessageSender messageSender;
    private final ImCacheService cacheService;
    private final FeatureToggleService featureToggleService;

    @Override
    public void handle(Long userId, JsonNode payload) {
        try {
            if (!featureToggleService.isChatEnabled()) {
                log.warn("即时通讯功能已关闭，忽略撤回消息: userId={}", userId);
                return;
            }

            JsonNode messageIdNode = payload.get("messageId");
            if (messageIdNode == null) {
                log.warn("撤回消息缺少 messageId: userId={}", userId);
                return;
            }

            Long messageId = messageIdNode.asLong();

            // 调用服务层执行撤回
            ChatMessageVO result = chatService.recallMessage(messageId, userId);
            if (result == null) {
                log.warn("撤回失败: messageId={}, userId={}", messageId, userId);
                return;
            }

            // 构建撤回通知
            Map<String, Object> recallPayload = new HashMap<>();
            recallPayload.put("messageId", messageId);
            recallPayload.put("senderId", userId);
            recallPayload.put("receiverId", result.getReceiverId());
            recallPayload.put("sessionType", result.getSessionType());
            recallPayload.put("senderNickname", result.getSenderNickname());

            if ("PRIVATE".equals(result.getSessionType())) {
                // 私聊：通知对方和自己
                messageSender.sendToUser(result.getReceiverId(), "MSG_RECALL", recallPayload);
                messageSender.sendToUser(userId, "MSG_RECALL", recallPayload);
            } else if ("GROUP".equals(result.getSessionType())) {
                // 群聊：通知所有群成员
                Long groupId = result.getReceiverId();
                Set<Long> memberIds = cacheService.getGroupMemberIds(groupId);
                for (Long memberId : memberIds) {
                    messageSender.sendToUser(memberId, "MSG_RECALL", recallPayload);
                }
            }

            log.info("消息撤回通知已发送: messageId={}, sessionType={}", messageId, result.getSessionType());
        } catch (Exception e) {
            log.error("处理撤回消息失败: userId={}", userId, e);
        }
    }

    @Override
    public String getType() {
        return "MSG_RECALL";
    }
}
