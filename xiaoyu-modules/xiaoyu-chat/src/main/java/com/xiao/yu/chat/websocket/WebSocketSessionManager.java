package com.xiao.yu.chat.websocket;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketSession;

import java.util.concurrent.ConcurrentHashMap;

/**
 * WebSocket 会话管理器
 * 负责管理用户ID与WebSocket会话的映射关系
 */
@Slf4j
@Component
public class WebSocketSessionManager {
    
    /**
     * 存储 userId -> WebSocketSession 的映射
     */
    private final ConcurrentHashMap<Long, WebSocketSession> sessions = new ConcurrentHashMap<>();
    
    /**
     * 添加会话
     * @param userId 用户ID
     * @param session WebSocket会话
     */
    public void add(Long userId, WebSocketSession session) {
        sessions.put(userId, session);
        log.info("WebSocket 会话已添加: userId={}, sessionId={}", userId, session.getId());
    }
    
    /**
     * 移除会话
     * @param userId 用户ID
     */
    public void remove(Long userId) {
        WebSocketSession session = sessions.remove(userId);
        if (session != null) {
            log.info("WebSocket 会话已移除: userId={}, sessionId={}", userId, session.getId());
        }
    }
    
    /**
     * 获取会话
     * @param userId 用户ID
     * @return WebSocket会话，如果不存在则返回null
     */
    public WebSocketSession get(Long userId) {
        return sessions.get(userId);
    }
    
    /**
     * 检查用户是否在线
     * @param userId 用户ID
     * @return 是否在线
     */
    public boolean isOnline(Long userId) {
        WebSocketSession session = sessions.get(userId);
        return session != null && session.isOpen();
    }
    
    /**
     * 获取在线用户数量
     * @return 在线用户数
     */
    public int getOnlineCount() {
        return sessions.size();
    }
}
