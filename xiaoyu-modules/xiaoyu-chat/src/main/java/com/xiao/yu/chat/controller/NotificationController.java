package com.xiao.yu.chat.controller;

import com.xiao.yu.common.result.Result;
import com.xiao.yu.chat.vo.NotificationVO;
import com.xiao.yu.chat.service.NotificationService;
import com.xiao.yu.framework.web.BaseController;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 通知控制器
 * 提供通知管理功能
 */
@RestController
@RequestMapping("/api/notifications")
@CrossOrigin
public class NotificationController extends BaseController {

    @Autowired
    private NotificationService notificationService;

    /**
     * 获取通知列表
     */
    @GetMapping
    public Result<List<NotificationVO>> getNotifications(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size) {
        Long userId = getCurrentUserIdOrThrow();
        List<NotificationVO> notifications = notificationService.getUserNotifications(userId, page, size);
        return Result.success(notifications);
    }

    /**
     * 获取未读通知数量
     */
    @GetMapping("/unread-count")
    public Result<Long> getUnreadCount() {
        Long userId = getCurrentUserIdOrThrow();
        Long count = notificationService.getUnreadCount(userId);
        return Result.success(count);
    }

    /**
     * 标记通知为已读
     */
    @PutMapping("/{id}/read")
    public Result<String> markAsRead(@PathVariable Long id) {
        Long userId = getCurrentUserIdOrThrow();
        notificationService.markAsRead(id, userId);
        return Result.success();
    }

    /**
     * 标记所有通知为已读
     */
    @PutMapping("/read-all")
    public Result<String> markAllAsRead() {
        Long userId = getCurrentUserIdOrThrow();
        notificationService.markAllAsRead(userId);
        return Result.success();
    }
}