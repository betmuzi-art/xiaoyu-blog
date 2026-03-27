package com.xiao.yu.system.controller;

import com.xiao.yu.common.result.PageResult;
import com.xiao.yu.common.result.Result;
import com.xiao.yu.framework.web.BaseController;
import com.xiao.yu.system.dto.request.AdminBatchDeleteMessagesDto;
import com.xiao.yu.system.dto.request.AdminGroupUpdateDto;
import com.xiao.yu.system.service.AdminChatService;
import com.xiao.yu.system.vo.adminchat.AdminChatMessageVO;
import com.xiao.yu.system.vo.adminchat.AdminChatStatsVO;
import com.xiao.yu.system.vo.adminchat.AdminFriendRequestVO;
import com.xiao.yu.system.vo.adminchat.AdminFriendshipVO;
import com.xiao.yu.system.vo.adminchat.AdminGroupDetailVO;
import com.xiao.yu.system.vo.adminchat.AdminGroupMemberVO;
import com.xiao.yu.system.vo.adminchat.AdminGroupVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/chat")
@RequiredArgsConstructor
public class AdminChatController extends BaseController {

    private final AdminChatService adminChatService;

    @GetMapping("/stats")
    public Result<AdminChatStatsVO> getChatStats() {
        return Result.success(adminChatService.getChatStats());
    }

    @GetMapping("/groups")
    public Result<PageResult<AdminGroupVO>> getGroupList(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String keyword) {
        return Result.success(adminChatService.getGroupList(page, pageSize, keyword));
    }

    @GetMapping("/groups/{id}")
    public Result<AdminGroupDetailVO> getGroupDetail(@PathVariable Long id) {
        return Result.success(adminChatService.getGroupDetail(id));
    }

    @DeleteMapping("/groups/{id}")
    public Result<Void> dismissGroup(@PathVariable Long id) {
        adminChatService.dismissGroup(id);
        return Result.success(null);
    }

    @PutMapping("/groups/{id}")
    public Result<Void> updateGroup(@PathVariable Long id, @Valid @RequestBody AdminGroupUpdateDto dto) {
        adminChatService.updateGroup(id, dto);
        return Result.success(null);
    }

    @GetMapping("/groups/{groupId}/members")
    public Result<List<AdminGroupMemberVO>> getGroupMembers(@PathVariable Long groupId) {
        return Result.success(adminChatService.getGroupMembers(groupId));
    }

    @DeleteMapping("/groups/{groupId}/members/{userId}")
    public Result<Void> removeGroupMember(@PathVariable Long groupId, @PathVariable Long userId) {
        adminChatService.removeGroupMember(groupId, userId);
        return Result.success(null);
    }

    @GetMapping("/messages")
    public Result<PageResult<AdminChatMessageVO>> getMessageList(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String sessionType,
            @RequestParam(required = false) String contentType,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long senderId) {
        return Result.success(adminChatService.getMessageList(page, pageSize, sessionType, contentType, keyword, senderId));
    }

    @DeleteMapping("/messages/{id}")
    public Result<Void> deleteMessage(@PathVariable Long id) {
        adminChatService.deleteMessage(id);
        return Result.success(null);
    }

    @DeleteMapping("/messages/batch")
    public Result<Void> batchDeleteMessages(@Valid @RequestBody AdminBatchDeleteMessagesDto dto) {
        adminChatService.batchDeleteMessages(dto);
        return Result.success(null);
    }

    @GetMapping("/groups/{groupId}/messages")
    public Result<PageResult<AdminChatMessageVO>> getGroupChatHistory(
            @PathVariable Long groupId,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "30") Integer pageSize) {
        return Result.success(adminChatService.getGroupChatHistory(groupId, page, pageSize));
    }

    @GetMapping("/private-messages")
    public Result<PageResult<AdminChatMessageVO>> getPrivateChatHistory(
            @RequestParam Long userId,
            @RequestParam Long friendId,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "30") Integer pageSize) {
        return Result.success(adminChatService.getPrivateChatHistory(userId, friendId, page, pageSize));
    }

    @GetMapping("/friendships")
    public Result<PageResult<AdminFriendshipVO>> getFriendshipList(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String keyword) {
        return Result.success(adminChatService.getFriendshipList(page, pageSize, keyword));
    }

    @DeleteMapping("/friendships")
    public Result<Void> deleteFriendship(@RequestParam Long userId, @RequestParam Long friendId) {
        adminChatService.deleteFriendship(userId, friendId);
        return Result.success(null);
    }

    @GetMapping("/friend-requests")
    public Result<PageResult<AdminFriendRequestVO>> getFriendRequestList(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) Integer status) {
        return Result.success(adminChatService.getFriendRequestList(page, pageSize, status));
    }

    @DeleteMapping("/friend-requests/{id}")
    public Result<Void> deleteFriendRequest(@PathVariable Long id) {
        adminChatService.deleteFriendRequest(id);
        return Result.success(null);
    }
}
