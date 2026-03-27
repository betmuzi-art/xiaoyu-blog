package com.xiao.yu.chat.async;

import com.xiao.yu.social.entity.FriendRequest;
import com.xiao.yu.chat.service.NotificationPusher;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * 异步通知服务
 * 用于处理不需要在事务内执行的通知操作
 */
@Service
@Slf4j
public class AsyncNotificationService {
    
    @Autowired(required = false)
    private NotificationPusher notificationPusher;
    
    @Async("optimizedExecutor")
    public void sendFriendRequestNotification(Long toUserId, Long fromUserId, String message) {
        try {
            if (notificationPusher != null) {
                notificationPusher.pushFriendRequestNotification(toUserId, fromUserId, message);
                log.debug("好友请求通知已发送: from={}, to={}", fromUserId, toUserId);
            }
        } catch (Exception e) {
            log.error("发送好友请求通知失败: from={}, to={}", fromUserId, toUserId, e);
        }
    }
    
    @Async("optimizedExecutor")
    public void sendFriendAcceptNotification(FriendRequest request) {
        try {
            if (notificationPusher != null) {
                notificationPusher.pushFriendAcceptNotification(
                    request.getFromUserId(), 
                    request.getToUserId(),
                    "你的好友请求已被接受"
                );
                log.debug("好友接受通知已发送: requestId={}", request.getId());
            }
        } catch (Exception e) {
            log.error("发送好友接受通知失败: requestId={}", request.getId(), e);
        }
    }
    
    @Async("optimizedExecutor")
    public void sendGroupInviteNotification(Long groupId, Long inviterId, Long inviteeId) {
        try {
            if (notificationPusher != null) {
                log.debug("群组邀请通知已发送: group={}, inviter={}, invitee={}", 
                    groupId, inviterId, inviteeId);
            }
        } catch (Exception e) {
            log.error("发送群组邀请通知失败: group={}, inviter={}, invitee={}", 
                groupId, inviterId, inviteeId, e);
        }
    }
}
