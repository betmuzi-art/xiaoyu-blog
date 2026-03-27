package com.xiao.yu.chat.service;

import com.xiao.yu.chat.vo.NotificationVO;

/**
 * 通知推送接口
 * 用于解耦 Service 层和 Web 层
 * Service 层依赖此接口，Web 层提供具体实现
 * 
 * 设计模式：依赖倒置原则（DIP）
 * - Service 层定义接口（抽象）
 * - Web 层实现接口（具体实现）
 * - Service 层依赖接口，而不是具体实现
 */
public interface NotificationPusher {
    
    void pushNotification(Long userId, NotificationVO notification);
    
    default void pushFriendRequestNotification(Long toUserId, Long fromUserId, String message) {
    }
    
    default void pushFriendAcceptNotification(Long toUserId, Long fromUserId, String message) {
    }
    
    default void pushNotificationWithRetry(Long userId, NotificationVO notification, int retryCount) {
        try {
            pushNotification(userId, notification);
        } catch (Exception e) {
            if (retryCount > 0) {
                pushNotificationWithRetry(userId, notification, retryCount - 1);
            }
        }
    }
}
