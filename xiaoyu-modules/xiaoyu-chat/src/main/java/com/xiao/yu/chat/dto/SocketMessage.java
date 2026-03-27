package com.xiao.yu.chat.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * WebSocket 通用消息协议对象
 * 所有 WebSocket 通信必须遵循此格式
 *
 * @param <T> 业务数据类型
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SocketMessage<T> {
    
    /**
     * 消息类型 (枚举: HEARTBEAT, NOTIFICATION, CHAT_MSG, GROUP_MSG, FRIEND_REQ)
     */
    private String type;
    
    /**
     * 具体业务数据
     */
    private T payload;
}
