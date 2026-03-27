package com.xiao.yu.chat.websocket.pusher;

import com.xiao.yu.chat.vo.NotificationVO;
import com.xiao.yu.chat.service.NotificationPusher;
import com.xiao.yu.chat.websocket.WebSocketMessageSender;
import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * WebSocket 通知推送实现
 * 实现 Service 层定义的 NotificationPusher 接口
 * 
 * 这是解耦的关键：
 * - Service 层定义接口（抽象）
 * - Web 层提供实现（具体）
 * - Service 层依赖接口，不依赖 Web 层
 * 
 * 依赖关系：
 * Service (NotificationServiceImpl)
 *     ↓ 依赖接口
 * NotificationPusher (接口)
 *     ↑ 实现接口
 * Web (WebSocketNotificationPusher)
 *     ↓ 调用
 * WebSocketMessageSender
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WebSocketNotificationPusher implements NotificationPusher {
    
    private final WebSocketMessageSender messageSender;
    
    @Override
    public void pushNotification(Long userId, NotificationVO notification) {
        try {
            boolean success = messageSender.sendNotification(userId, notification);
            if (success) {
                log.debug("WebSocket 通知推送成功: userId={}, type={}, message={}", 
                    userId, notification.getType(), notification.getMessage());
            } else {
                log.debug("用户不在线，通知推送跳过: userId={}", userId);
            }
        } catch (Exception e) {
            log.error("WebSocket 通知推送失败: userId={}, type={}, error={}", 
                userId, notification.getType(), e.getMessage(), e);
            // 推送失败不影响业务流程，只记录日志
            // 通知已经保存到数据库，用户可以通过查询接口获取
        }
    }
}
