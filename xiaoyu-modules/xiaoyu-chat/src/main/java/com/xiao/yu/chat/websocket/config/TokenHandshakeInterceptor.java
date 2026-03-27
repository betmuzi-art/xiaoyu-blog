package com.xiao.yu.chat.websocket.config;

import cn.dev33.satoken.stp.StpUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.Map;

/**
 * WebSocket 握手拦截器
 * 在握手阶段校验 token，无效 token 直接拒绝握手（不会触发前端 onopen）
 */
@Slf4j
@Component
public class TokenHandshakeInterceptor implements HandshakeInterceptor {

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                   WebSocketHandler wsHandler, Map<String, Object> attributes) {
        String token = WebSocketTokenUtils.extractToken(request);
        if (token == null || token.isBlank()) {
            log.warn("WebSocket 握手拒绝: 缺少认证子协议");
            return false;
        }

        try {
            Object loginId = StpUtil.getLoginIdByToken(token);
            if (loginId == null) {
                log.warn("WebSocket 握手拒绝: token 无效");
                return false;
            }
            Long userId = Long.parseLong(loginId.toString());
            attributes.put(WebSocketTokenUtils.USER_ID_ATTR, userId);
            log.info("WebSocket 握手通过: userId={}", userId);
            return true;
        } catch (Exception e) {
            log.error("WebSocket 握手异常", e);
            return false;
        }
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
                               WebSocketHandler wsHandler, Exception exception) {
    }
}
