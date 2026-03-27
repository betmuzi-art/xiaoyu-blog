package com.xiao.yu.chat.service.impl;

import com.xiao.yu.chat.service.OnlineStatusService;
import com.xiao.yu.chat.websocket.WebSocketSessionManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 在线状态服务实现
 * 基于 WebSocket 会话管理器实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OnlineStatusServiceImpl implements OnlineStatusService {
    
    private final WebSocketSessionManager sessionManager;
    
    @Override
    public boolean isUserOnline(Long userId) {
        if (userId == null) {
            return false;
        }
        
        boolean isOnline = sessionManager.isOnline(userId);
        log.debug("查询用户在线状态: userId={}, isOnline={}", userId, isOnline);
        return isOnline;
    }
}
