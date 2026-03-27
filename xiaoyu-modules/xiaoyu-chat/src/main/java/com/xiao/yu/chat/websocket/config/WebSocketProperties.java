package com.xiao.yu.chat.websocket.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * WebSocket 配置属性
 * 默认值保持与历史硬编码行为一致，避免升级后因未补充 yml 配置导致握手失败。
 */
@Data
@Component
@ConfigurationProperties(prefix = "websocket")
public class WebSocketProperties {

    /**
     * 允许发起 WebSocket 握手的来源列表。
     */
    private List<String> allowedOriginPatterns = new ArrayList<>(List.of(
            "https://www.yuforum.cn",
            "https://yuforum.cn",
            "http://localhost:5173",
            "http://localhost:5174",
            "http://localhost:3001",
            "http://127.0.0.1:5173",
            "http://127.0.0.1:5174",
            "http://127.0.0.1:3001"
    ));
}
