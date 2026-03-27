package com.xiao.yu.chat.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xiao.yu.chat.entity.Notification;
import com.xiao.yu.user.entity.User;
import com.xiao.yu.chat.vo.NotificationVO;
import com.xiao.yu.chat.mapper.NotificationMapper;
import com.xiao.yu.user.mapper.UserMapper;
import com.xiao.yu.chat.service.NotificationService;
import com.xiao.yu.chat.service.NotificationPusher;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 通知服务实现类
 */
@Slf4j
@Service
public class NotificationServiceImpl extends ServiceImpl<NotificationMapper, Notification>
        implements NotificationService {

    private final UserMapper userMapper;

    @Autowired(required = false)
    private NotificationPusher notificationPusher;

    public NotificationServiceImpl(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    @Override
    public void createLikeNotification(Long messageId, Long messageUserId, Long fromUserId, String messageContent) {
        if (messageUserId.equals(fromUserId)) {
            return;
        }
        User fromUser = userMapper.selectById(fromUserId);
        if (fromUser == null) {
            return;
        }
        Notification notification = new Notification();
        notification.setUserId(messageUserId);
        notification.setFromUserId(fromUserId);
        notification.setFromUserNickname(fromUser.getNickname());
        notification.setType("LIKE");
        notification.setMessageId(messageId);
        notification.setMessageContent(truncateContent(messageContent, 50));
        notification.setIsRead(false);
        notification.setCreateTime(LocalDateTime.now());
        save(notification);
        if (notificationPusher != null) {
            try {
                NotificationVO vo = convertToVO(notification);
                notificationPusher.pushNotification(messageUserId, vo);
                log.debug("点赞通知推送成功: messageId={}, userId={}", messageId, messageUserId);
            } catch (Exception e) {
                log.error("点赞通知推送失败: messageId={}, userId={}, error={}",
                        messageId, messageUserId, e.getMessage());
            }
        } else {
            log.debug("通知推送器未配置，跳过推送");
        }
    }

    @Override
    public void createCommentNotification(Long messageId, Long messageUserId, Long fromUserId, String messageContent,
            String commentContent) {
        if (messageUserId.equals(fromUserId)) {
            return;
        }
        User fromUser = userMapper.selectById(fromUserId);
        if (fromUser == null) {
            return;
        }
        Notification notification = new Notification();
        notification.setUserId(messageUserId);
        notification.setFromUserId(fromUserId);
        notification.setFromUserNickname(fromUser.getNickname());
        notification.setType("COMMENT");
        notification.setMessageId(messageId);
        notification.setMessageContent(truncateContent(messageContent, 50));
        notification.setCommentContent(truncateContent(commentContent, 100));
        notification.setIsRead(false);
        notification.setCreateTime(LocalDateTime.now());
        save(notification);
        if (notificationPusher != null) {
            try {
                NotificationVO vo = convertToVO(notification);
                notificationPusher.pushNotification(messageUserId, vo);
                log.debug("评论通知推送成功: messageId={}, userId={}", messageId, messageUserId);
            } catch (Exception e) {
                log.error("评论通知推送失败: messageId={}, userId={}, error={}",
                        messageId, messageUserId, e.getMessage());
            }
        } else {
            log.debug("通知推送器未配置，跳过推送");
        }
    }

    @Override
    public void sendSystemMessage(Long userId, String content) {
        Notification notification = new Notification();
        notification.setUserId(userId);
        notification.setFromUserId(0L);
        notification.setFromUserNickname("系统通知");
        notification.setType("SYSTEM");
        notification.setMessageContent(truncateContent(content, 200));
        notification.setIsRead(false);
        notification.setCreateTime(LocalDateTime.now());
        save(notification);
        if (notificationPusher != null) {
            try {
                NotificationVO vo = convertToVO(notification);
                notificationPusher.pushNotification(userId, vo);
                log.debug("系统通知推送成功: userId={}, content={}", userId, content);
            } catch (Exception e) {
                log.error("系统通知推送失败: userId={}, error={}", userId, e.getMessage());
            }
        }
    }

    @Override
    public List<NotificationVO> getUserNotifications(Long userId, Integer page, Integer size) {
        Page<Notification> pageObj = new Page<>(page, size);
        LambdaQueryWrapper<Notification> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Notification::getUserId, userId)
                .orderByDesc(Notification::getCreateTime);
        Page<Notification> result = page(pageObj, wrapper);
        List<NotificationVO> voList = result.getRecords().stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());
        return voList;
    }

    @Override
    public void markAsRead(Long notificationId, Long userId) {
        LambdaQueryWrapper<Notification> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Notification::getId, notificationId)
                .eq(Notification::getUserId, userId);
        Notification notification = getOne(wrapper);
        if (notification != null) {
            notification.setIsRead(true);
            updateById(notification);
        }
    }

    @Override
    public void markAllAsRead(Long userId) {
        LambdaQueryWrapper<Notification> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Notification::getUserId, userId)
                .eq(Notification::getIsRead, false);
        Notification updateEntity = new Notification();
        updateEntity.setIsRead(true);
        update(updateEntity, wrapper);
    }

    @Override
    public Long getUnreadCount(Long userId) {
        LambdaQueryWrapper<Notification> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Notification::getUserId, userId)
                .eq(Notification::getIsRead, false);
        return count(wrapper);
    }

    private NotificationVO convertToVO(Notification notification) {
        NotificationVO vo = new NotificationVO();
        BeanUtils.copyProperties(notification, vo);
        if (notification.getCreateTime() != null) {
            vo.setCreateTime(notification.getCreateTime().toString());
        }
        String type = notification.getType();
        String nickname = notification.getFromUserNickname();
        if ("LIKE".equals(type)) {
            vo.setMessage(nickname + " 点赞了你的留言");
        } else if ("COMMENT".equals(type)) {
            vo.setMessage(nickname + " 评论了你的留言");
        } else {
            vo.setMessage("新通知");
        }
        return vo;
    }

    private String truncateContent(String content, int maxLength) {
        if (content == null) {
            return null;
        }
        if (content.length() <= maxLength) {
            return content;
        }
        return content.substring(0, maxLength) + "...";
    }
}
