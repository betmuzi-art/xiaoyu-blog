package com.xiao.yu.chat.websocket;

import com.xiao.yu.chat.websocket.config.WebSocketTokenUtils;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.SubProtocolCapable;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 全局 WebSocket 处理器
 * 基于策略模式实现消息分发
 */
@Slf4j
@Component
public class GlobalWebSocketHandler extends TextWebSocketHandler implements SubProtocolCapable {
    
    private final WebSocketSessionManager sessionManager;
    private final List<MessageHandler> messageHandlers;

    public GlobalWebSocketHandler(WebSocketSessionManager sessionManager,
                                  List<MessageHandler> messageHandlers) {
        this.sessionManager = sessionManager;
        this.messageHandlers = messageHandlers;
    }
    
    private final ObjectMapper objectMapper = new ObjectMapper();
    
    /**
     * 消息处理器注册表: type -> MessageHandler
     */
    private final Map<String, MessageHandler> handlerRegistry = new HashMap<>();
    
    /**
     * 初始化处理器注册表
     */
    @PostConstruct
    public void init() {
        for (MessageHandler handler : messageHandlers) {
            handlerRegistry.put(handler.getType(), handler);
            log.info("注册 WebSocket 消息处理器: type={}, handler={}", 
                    handler.getType(), handler.getClass().getSimpleName());
        }
    }
    
    @Override
    public void afterConnectionEstablished(@NonNull WebSocketSession session) throws Exception {
        Long userId = (Long) session.getAttributes().get(WebSocketTokenUtils.USER_ID_ATTR);
        if (userId == null) {
            log.warn("WebSocket 连接失败: 握手阶段未写入 userId");
            session.close(CloseStatus.POLICY_VIOLATION.withReason("Unauthenticated websocket"));
            return;
        }

        sessionManager.add(userId, session);
        log.info("WebSocket 连接建立成功: userId={}, sessionId={}", userId, session.getId());
    }
    
    @Override
    protected void handleTextMessage(@NonNull WebSocketSession session, @NonNull TextMessage message) throws Exception {
        String payload = message.getPayload();
        
        try {
            // 解析 JSON 消息
            JsonNode jsonNode = objectMapper.readTree(payload);
            
            // 获取消息类型
            JsonNode typeNode = jsonNode.get("type");
            if (typeNode == null) {
                log.warn("收到无效消息: 缺少 type 字段");
                return;
            }
            
            String type = typeNode.asText();
            
            // 获取用户ID
            Long userId = (Long) session.getAttributes().get(WebSocketTokenUtils.USER_ID_ATTR);
            if (userId == null) {
                log.warn("会话中缺少 userId");
                return;
            }
            
            log.debug("收到 WebSocket 消息: type={}, userId={}", type, userId);
            
            // 获取 payload
            JsonNode payloadNode = jsonNode.get("payload");
            
            // 查找对应的处理器
            MessageHandler handler = handlerRegistry.get(type);
            if (handler == null) {
                log.warn("未找到消息处理器: type={}, 可用处理器={}", type, handlerRegistry.keySet());
                return;
            }
            
            log.debug("找到消息处理器: type={}, handler={}", type, handler.getClass().getSimpleName());
            
            // 执行业务逻辑
            handler.handle(userId, payloadNode);
            
        } catch (Exception e) {
            log.error("处理 WebSocket 消息失败", e);
        }
    }
    
    @Override
    public void handleTransportError(@NonNull WebSocketSession session, @NonNull Throwable exception) throws Exception {
        log.error("WebSocket 传输错误: sessionId={}", session.getId(), exception);
        removeSession(session);
    }
    
    @Override
    public void afterConnectionClosed(@NonNull WebSocketSession session, @NonNull CloseStatus status) throws Exception {
        log.info("WebSocket 连接关闭: sessionId={}, 状态={}", session.getId(), status);
        removeSession(session);
    }

    /**
     * 移除会话
     */
    private void removeSession(WebSocketSession session) {
        Long userId = (Long) session.getAttributes().get(WebSocketTokenUtils.USER_ID_ATTR);
        if (userId != null) {
            sessionManager.remove(userId);
        }
    }

    @Override
    public List<String> getSubProtocols() {
        return Collections.singletonList(WebSocketTokenUtils.BASE_PROTOCOL);
    }
}
