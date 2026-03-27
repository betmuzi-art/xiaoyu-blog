package com.xiao.yu.chat.websocket.handler;

import com.fasterxml.jackson.databind.JsonNode;
import com.xiao.yu.chat.service.NotificationService;
import com.xiao.yu.chat.websocket.MessageHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 通知消息处理器
 * 
 * 处理前端发送的通知相关消息，例如：
 * - 标记通知为已读
 * - 标记所有通知为已读
 * - 确认收到通知（可选）
 * 
 * 主要作为服务端推送通道，前端通过此 Handler 接收实时通知
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationMessageHandler implements MessageHandler {
    
    private final NotificationService notificationService;
    
    @Override
    public void handle(Long userId, JsonNode payload) {
        log.debug("收到通知消息: userId={}, payload={}", userId, payload);
        
        // 解析消息类型
        JsonNode actionNode = payload.get("action");
        if (actionNode == null) {
            log.warn("通知消息缺少 action 字段: userId={}", userId);
            return;
        }
        
        String action = actionNode.asText();
        
        try {
            switch (action) {
                case "MARK_READ":
                    // 标记单个通知为已读
                    handleMarkRead(userId, payload);
                    break;
                    
                case "MARK_ALL_READ":
                    // 标记所有通知为已读
                    handleMarkAllRead(userId);
                    break;
                    
                case "ACK":
                    // 确认收到通知（可选，用于统计）
                    handleAcknowledge(userId, payload);
                    break;
                    
                default:
                    log.warn("未知的通知操作: action={}, userId={}", action, userId);
            }
        } catch (Exception e) {
            log.error("处理通知消息失败: userId={}, action={}", userId, action, e);
        }
    }
    
    /**
     * 处理标记已读
     */
    private void handleMarkRead(Long userId, JsonNode payload) {
        JsonNode notificationIdNode = payload.get("notificationId");
        if (notificationIdNode == null) {
            log.warn("标记已读消息缺少 notificationId: userId={}", userId);
            return;
        }
        
        Long notificationId = notificationIdNode.asLong();
        notificationService.markAsRead(notificationId, userId);
        log.debug("通知已标记为已读: notificationId={}, userId={}", notificationId, userId);
    }
    
    /**
     * 处理标记所有已读
     */
    private void handleMarkAllRead(Long userId) {
        notificationService.markAllAsRead(userId);
        log.debug("所有通知已标记为已读: userId={}", userId);
    }
    
    /**
     * 处理确认收到通知
     */
    private void handleAcknowledge(Long userId, JsonNode payload) {
        JsonNode notificationIdNode = payload.get("notificationId");
        if (notificationIdNode != null) {
            Long notificationId = notificationIdNode.asLong();
            log.debug("收到通知确认: notificationId={}, userId={}", notificationId, userId);
            // 这里可以添加统计逻辑，例如记录通知送达率
        }
    }
    
    @Override
    public String getType() {
        return "NOTIFICATION";
    }
}
