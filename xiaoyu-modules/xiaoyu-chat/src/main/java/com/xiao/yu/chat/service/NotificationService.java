package com.xiao.yu.chat.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.xiao.yu.chat.entity.Notification;
import com.xiao.yu.chat.vo.NotificationVO;

import java.util.List;

public interface NotificationService extends IService<Notification> {

    void createLikeNotification(Long messageId, Long messageUserId, Long fromUserId, String messageContent);
    void createCommentNotification(Long messageId, Long messageUserId, Long fromUserId, String messageContent,
            String commentContent);
    void sendSystemMessage(Long userId, String content);
    List<NotificationVO> getUserNotifications(Long userId, Integer page, Integer size);
    void markAsRead(Long notificationId, Long userId);
    void markAllAsRead(Long userId);
    Long getUnreadCount(Long userId);
}
