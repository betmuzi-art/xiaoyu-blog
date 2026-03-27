package com.xiao.yu.chat.websocket.config;

import com.xiao.yu.chat.websocket.GlobalWebSocketHandler;
import org.springframework.context.annotation.Configuration;
import org.springframework.lang.NonNull;
import org.springframework.util.StringUtils;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

/**
 * WebSocket 配置类
 * 使用全局处理器和策略模式实现消息分发
 */
@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final GlobalWebSocketHandler globalWebSocketHandler;
    private final TokenHandshakeInterceptor tokenHandshakeInterceptor;
    private final WebSocketProperties webSocketProperties;

    public WebSocketConfig(GlobalWebSocketHandler globalWebSocketHandler,
                           TokenHandshakeInterceptor tokenHandshakeInterceptor,
                           WebSocketProperties webSocketProperties) {
        this.globalWebSocketHandler = globalWebSocketHandler;
        this.tokenHandshakeInterceptor = tokenHandshakeInterceptor;
        this.webSocketProperties = webSocketProperties;
    }

    @Override
    public void registerWebSocketHandlers(@NonNull WebSocketHandlerRegistry registry) {
        String[] allowedOriginPatterns = webSocketProperties.getAllowedOriginPatterns().stream()
                .filter(StringUtils::hasText)
                .map(String::trim)
                .toArray(String[]::new);

        if (allowedOriginPatterns.length == 0) {
            throw new IllegalStateException("websocket.allowed-origin-patterns must not be empty");
        }

        // 注册全局 WebSocket 处理器
        // 安全加固：限制允许的来源，防止 CSRF 攻击
        registry.addHandler(globalWebSocketHandler, "/ws/connect")
                .addInterceptors(tokenHandshakeInterceptor)
                .setAllowedOriginPatterns(allowedOriginPatterns);
    }
}
