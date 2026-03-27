package com.xiao.yu.chat.websocket.config;

import org.springframework.http.HttpHeaders;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.web.socket.WebSocketSession;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;

/**
 * WebSocket 鉴权工具类。
 *
 * 浏览器原生 WebSocket 不能自定义 Authorization 请求头，
 * 这里改为通过 Sec-WebSocket-Protocol 携带经过 Base64Url 编码的 token，
 * 避免 token 出现在 URL 查询参数、访问日志或代理日志中。
 */
public final class WebSocketTokenUtils {

    private static final String SEC_WEBSOCKET_PROTOCOL_HEADER = "Sec-WebSocket-Protocol";
    public static final String BASE_PROTOCOL = "xiaoyu-ws";
    public static final String AUTH_PROTOCOL_PREFIX = "auth.";
    public static final String USER_ID_ATTR = "userId";

    private WebSocketTokenUtils() {
    }

    public static String extractToken(ServerHttpRequest request) {
        return extractToken(request.getHeaders());
    }

    public static String extractToken(WebSocketSession session) {
        return extractToken(session.getHandshakeHeaders());
    }

    public static String extractToken(HttpHeaders headers) {
        List<String> protocols = headers.get(SEC_WEBSOCKET_PROTOCOL_HEADER);
        if (protocols == null || protocols.isEmpty()) {
            return null;
        }

        for (String protocolHeader : protocols) {
            if (protocolHeader == null || protocolHeader.isBlank()) {
                continue;
            }
            for (String protocol : protocolHeader.split(",")) {
                String candidate = protocol.trim();
                if (!candidate.startsWith(AUTH_PROTOCOL_PREFIX)) {
                    continue;
                }
                return decodeToken(candidate.substring(AUTH_PROTOCOL_PREFIX.length()));
            }
        }
        return null;
    }

    private static String decodeToken(String encodedToken) {
        if (encodedToken == null || encodedToken.isBlank()) {
            return null;
        }
        try {
            byte[] decoded = Base64.getUrlDecoder().decode(encodedToken);
            return new String(decoded, StandardCharsets.UTF_8);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }
}
