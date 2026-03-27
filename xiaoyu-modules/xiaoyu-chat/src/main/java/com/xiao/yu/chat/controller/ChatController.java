package com.xiao.yu.chat.controller;

import com.xiao.yu.chat.service.ChatService;
import com.xiao.yu.chat.vo.ChatMessageVO;
import com.xiao.yu.chat.vo.ChatSessionVO;
import com.xiao.yu.common.annotation.PerformanceMonitor;
import com.xiao.yu.common.result.Result;
import com.xiao.yu.common.service.BusinessMetricsService;
import com.xiao.yu.framework.support.FeatureToggleService;
import com.xiao.yu.framework.web.BaseController;
import com.xiao.yu.social.service.FriendService;
import com.xiao.yu.social.vo.FriendVO;
import com.xiao.yu.social.vo.GroupMessageReadVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/chat")
@CrossOrigin
@RequiredArgsConstructor
public class ChatController extends BaseController {

    private final ChatService chatService;
    private final FriendService friendService;
    private final BusinessMetricsService businessMetricsService;
    private final FeatureToggleService featureToggleService;

    @GetMapping("/friends")
    public Result<List<FriendVO>> getFriendList() {
        featureToggleService.assertChatEnabled();
        Long userId = getCurrentUserIdOrThrow();
        return Result.success(friendService.getFriendList(userId));
    }

    @GetMapping("/history")
    @PerformanceMonitor(threshold = 500, description = "获取聊天历史")
    public Result<List<ChatMessageVO>> getChatHistory(
            @RequestParam Long targetId,
            @RequestParam String sessionType,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "50") Integer size) {
        featureToggleService.assertChatEnabled();
        Long userId = getCurrentUserIdOrThrow();
        businessMetricsService.recordUserActivity(userId);

        if (targetId == null) {
            return Result.fail("目标ID不能为空");
        }
        if (!"PRIVATE".equals(sessionType) && !"GROUP".equals(sessionType)) {
            return Result.fail("会话类型无效");
        }

        List<ChatMessageVO> messages = "PRIVATE".equals(sessionType)
                ? chatService.getPrivateChatHistory(userId, targetId, page, size)
                : chatService.getGroupChatHistory(userId, targetId, page, size);
        return Result.success(messages);
    }

    @GetMapping("/sessions")
    @PerformanceMonitor(threshold = 500, description = "获取会话列表")
    public Result<List<ChatSessionVO>> getChatSessions() {
        featureToggleService.assertChatEnabled();
        Long userId = getCurrentUserIdOrThrow();
        businessMetricsService.recordUserActivity(userId);
        return Result.success(chatService.getChatSessions(userId));
    }

    @PutMapping("/read")
    public Result<String> markMessagesAsRead(
            @RequestParam Long targetId,
            @RequestParam String sessionType) {
        featureToggleService.assertChatEnabled();
        Long userId = getCurrentUserIdOrThrow();
        boolean success = chatService.markMessagesAsRead(userId, targetId, sessionType);
        return success ? Result.success("已标记为已读") : Result.fail("标记失败");
    }

    @DeleteMapping("/sessions/{sessionId}")
    public Result<String> deleteSession(@PathVariable Long sessionId) {
        featureToggleService.assertChatEnabled();
        Long userId = getCurrentUserIdOrThrow();
        boolean success = chatService.deleteSession(userId, sessionId);
        return success ? Result.success("会话已删除") : Result.fail("删除失败");
    }

    @PutMapping("/sessions/{sessionId}/top")
    public Result<String> toggleSessionTop(@PathVariable Long sessionId, @RequestParam Boolean isTop) {
        featureToggleService.assertChatEnabled();
        Long userId = getCurrentUserIdOrThrow();
        boolean success = chatService.toggleSessionTop(userId, sessionId, isTop);
        if (!success) {
            return Result.fail("操作失败");
        }
        return Result.success(Boolean.TRUE.equals(isTop) ? "会话已置顶" : "已取消置顶");
    }

    @GetMapping("/unread-count")
    public Result<Integer> getUnreadCount(@RequestParam Long friendId) {
        featureToggleService.assertChatEnabled();
        Long userId = getCurrentUserIdOrThrow();
        return Result.success(chatService.getUnreadCount(userId, friendId));
    }

    @PostMapping("/group/read")
    public Result<String> markGroupMessageAsRead(@RequestParam Long messageId, @RequestParam Long groupId) {
        featureToggleService.assertChatEnabled();
        Long userId = getCurrentUserIdOrThrow();
        boolean success = chatService.markGroupMessageAsRead(messageId, groupId, userId);
        return success ? Result.success("已标记为已读") : Result.fail("标记失败");
    }

    @PostMapping("/group/read-batch")
    public Result<Integer> markGroupMessagesAsRead(@RequestBody List<Long> messageIds, @RequestParam Long groupId) {
        featureToggleService.assertChatEnabled();
        Long userId = getCurrentUserIdOrThrow();
        return Result.success(chatService.markGroupMessagesAsRead(messageIds, groupId, userId));
    }

    @GetMapping("/group/read-status")
    public Result<GroupMessageReadVO> getGroupMessageReadStatus(
            @RequestParam Long messageId,
            @RequestParam(defaultValue = "false") Boolean includeUserDetails) {
        featureToggleService.assertChatEnabled();
        GroupMessageReadVO status = chatService.getGroupMessageReadStatus(messageId, includeUserDetails);
        return status != null ? Result.success(status) : Result.fail("获取失败");
    }

    @GetMapping("/group/unread-count")
    public Result<Integer> getGroupUnreadCount(@RequestParam Long groupId) {
        featureToggleService.assertChatEnabled();
        Long userId = getCurrentUserIdOrThrow();
        return Result.success(chatService.getGroupUnreadCount(groupId, userId));
    }

    @PostMapping("/recall")
    public Result<ChatMessageVO> recallMessage(@RequestParam Long messageId) {
        featureToggleService.assertChatEnabled();
        Long userId = getCurrentUserIdOrThrow();
        ChatMessageVO result = chatService.recallMessage(messageId, userId);
        return result != null ? Result.success(result) : Result.fail("撤回失败，消息可能已超过2分钟或不存在");
    }
}
