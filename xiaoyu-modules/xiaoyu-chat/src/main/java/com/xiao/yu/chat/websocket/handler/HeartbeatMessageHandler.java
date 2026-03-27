package com.xiao.yu.chat.websocket.handler;

import com.fasterxml.jackson.databind.JsonNode;
import com.xiao.yu.chat.websocket.MessageHandler;
import com.xiao.yu.chat.websocket.WebSocketMessageSender;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 心跳消息处理器
 * 
 * 处理客户端发送的心跳消息，保持连接活跃
 * 回复 Pong 消息给客户端
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class HeartbeatMessageHandler implements MessageHandler {
    
    private final WebSocketMessageSender messageSender;
    
    @Override
    public void handle(Long userId, JsonNode payload) {
        // 心跳消息不需要特殊处理，仅用于保持连接
        log.debug("收到心跳消息: userId={}", userId);
        
        // 回复 Pong 消息（可选）
        Map<String, Object> pongPayload = new HashMap<>();
        pongPayload.put("type", "PONG");
        pongPayload.put("timestamp", System.currentTimeMillis());
        
        messageSender.sendToUser(userId, "HEARTBEAT", pongPayload);
    }
    
    @Override
    public String getType() {
        return "HEARTBEAT";
    }
}
