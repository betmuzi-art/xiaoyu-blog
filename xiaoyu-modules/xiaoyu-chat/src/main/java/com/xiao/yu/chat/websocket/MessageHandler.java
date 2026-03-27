package com.xiao.yu.chat.websocket;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * WebSocket 消息处理器接口
 * 所有具体的消息处理器必须实现此接口
 */
public interface MessageHandler {
    
    /**
     * 处理消息
     * @param userId 用户ID
     * @param payload 消息负载
     */
    void handle(Long userId, JsonNode payload);
    
    /**
     * 获取处理器支持的消息类型
     * @return 消息类型 (如: HEARTBEAT, NOTIFICATION, CHAT_MSG, GROUP_MSG, FRIEND_REQ)
     */
    String getType();
}
