package com.xiao.yu.chat.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.xiao.yu.chat.dto.SocketMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;

/**
 * WebSocket 消息发送服务
 * 负责向客户端发送消息
 */
@Slf4j
@Component
public class WebSocketMessageSender {
    
    private final WebSocketSessionManager sessionManager;
    private final ObjectMapper objectMapper;
    
    public WebSocketMessageSender(WebSocketSessionManager sessionManager) {
        this.sessionManager = sessionManager;
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
    }
    
    /**
     * 发送消息给指定用户
     * @param userId 用户ID
     * @param type 消息类型
     * @param payload 消息负载
     * @return 是否发送成功
     */
    public boolean sendToUser(Long userId, String type, Object payload) {
        WebSocketSession session = sessionManager.get(userId);
        
        if (session == null || !session.isOpen()) {
            log.debug("用户不在线或会话已关闭: userId={}", userId);
            return false;
        }
        
        try {
            SocketMessage<?> message = new SocketMessage<>(type, payload);
            String json = objectMapper.writeValueAsString(message);
            session.sendMessage(new TextMessage(json));
            log.debug("WebSocket 消息发送成功: userId={}, type={}", userId, type);
            return true;
        } catch (IOException e) {
            log.error("WebSocket 消息发送失败: userId={}, type={}", userId, type, e);
            // 发送失败时移除会话
            sessionManager.remove(userId);
            return false;
        }
    }
    
    /**
     * 发送通知消息
     * @param userId 用户ID
     * @param notification 通知对象
     * @return 是否发送成功
     */
    public boolean sendNotification(Long userId, Object notification) {
        return sendToUser(userId, "NOTIFICATION", notification);
    }
    
    /**
     * 发送私聊消息
     * @param userId 用户ID
     * @param chatMessage 聊天消息
     * @return 是否发送成功
     */
    public boolean sendChatMessage(Long userId, Object chatMessage) {
        return sendToUser(userId, "CHAT_MSG", chatMessage);
    }
    
    /**
     * 发送群聊消息
     * @param userId 用户ID
     * @param groupMessage 群聊消息
     * @return 是否发送成功
     */
    public boolean sendGroupMessage(Long userId, Object groupMessage) {
        return sendToUser(userId, "GROUP_MSG", groupMessage);
    }
    
    /**
     * 发送消息给群组所有成员
     * @param groupId 群组ID
     * @param type 消息类型
     * @param payload 消息负载
     * @return 成功发送的数量
     */
    public int sendToGroup(Long groupId, String type, Object payload) {
        // 需要注入 GroupMemberMapper 来获取群成员列表
        // 这里先返回0，在 ReadReceiptMessageHandler 中使用循环方式
        log.warn("sendToGroup 方法需要在调用处手动循环发送");
        return 0;
    }
}
