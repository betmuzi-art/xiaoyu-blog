package com.xiao.yu.chat.websocket.pusher;

import cn.dev33.satoken.stp.StpUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.xiao.yu.chat.websocket.config.WebSocketTokenUtils;
import com.xiao.yu.chat.vo.NotificationVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;

import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
public class NotificationWebSocketHandler implements WebSocketHandler {

    private final ObjectMapper objectMapper;
    
    // 存储用户ID和WebSocket会话的映射
    private final ConcurrentHashMap<Long, WebSocketSession> userSessions = new ConcurrentHashMap<>();

    public NotificationWebSocketHandler() {
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        String token = WebSocketTokenUtils.extractToken(session);
        if (token == null || token.isBlank()) {
            log.warn("WebSocket 连接失败: 缺少认证子协议");
            session.close(CloseStatus.POLICY_VIOLATION.withReason("Missing auth protocol"));
            return;
        }

        try {
            Object loginId = StpUtil.getLoginIdByToken(token);
            if (loginId == null) {
                log.warn("WebSocket 连接失败: token 无效或已过期");
                session.close(CloseStatus.NOT_ACCEPTABLE.withReason("Token invalid or expired. Please login again."));
                return;
            }

            Long userId = Long.parseLong(loginId.toString());
            userSessions.put(userId, session);
            session.getAttributes().put(WebSocketTokenUtils.USER_ID_ATTR, userId);
            log.info("WebSocket 连接建立成功: userId={}, sessionId={}", userId, session.getId());
        } catch (Exception e) {
            log.error("WebSocket 连接失败: token 解析异常", e);
            session.close(CloseStatus.NOT_ACCEPTABLE.withReason("Token parse error. Please login again."));
        }
    }

    @Override
    public void handleMessage(WebSocketSession session, WebSocketMessage<?> message) throws Exception {
        // 处理客户端发送的消息（如心跳包）
        String payload = message.getPayload().toString();
        
        // 忽略心跳包的日志输出，避免日志刷屏
        if (!payload.contains("heartbeat")) {
            log.debug("收到WebSocket消息: {}", payload);
        }
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) throws Exception {
        log.error("WebSocket传输错误", exception);
        removeSession(session);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus closeStatus) throws Exception {
        log.info("WebSocket连接关闭: sessionId={}, 状态: {}", session.getId(), closeStatus);
        removeSession(session);
    }

    @Override
    public boolean supportsPartialMessages() {
        return false;
    }

    /**
     * 发送通知给指定用户
     */
    public void sendNotificationToUser(Long userId, NotificationVO notification) {
        WebSocketSession session = userSessions.get(userId);
        
        if (session != null && session.isOpen()) {
            try {
                String message = objectMapper.writeValueAsString(notification);
                session.sendMessage(new TextMessage(message));
                log.debug("WebSocket 消息发送成功: userId={}", userId);
            } catch (IOException e) {
                log.error("WebSocket 消息发送失败: userId={}", userId, e);
                removeSession(session);
            }
        } else {
            log.debug("用户不在线或会话已关闭: userId={}", userId);
        }
    }

    /**
     * 移除会话
     */
    private void removeSession(WebSocketSession session) {
        Long userId = (Long) session.getAttributes().get(WebSocketTokenUtils.USER_ID_ATTR);
        if (userId != null) {
            userSessions.remove(userId);
            log.info("移除WebSocket会话: userId={}", userId);
        }
    }
}
