package com.xiao.yu.social.controller;

import com.xiao.yu.common.result.Result;
import com.xiao.yu.common.exception.ForbiddenException;
import com.xiao.yu.social.dto.SendFriendRequestDto;
import com.xiao.yu.social.vo.FriendRequestVO;
import com.xiao.yu.social.vo.FriendVO;
import com.xiao.yu.social.service.FriendService;
import com.xiao.yu.framework.web.BaseController;
import com.xiao.yu.user.service.PermissionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 好友管理 Controller
 */
@Slf4j
@RestController
@RequestMapping("/api/friend")
@CrossOrigin
public class FriendController extends BaseController {
    
    @Autowired
    private FriendService friendService;

    @Autowired
    private PermissionService permissionService;
    
    /**
     * 获取好友列表
     */
    @GetMapping("/list")
    public Result<List<FriendVO>> getFriendList() {
        Long userId = getCurrentUserIdOrThrow();
        List<FriendVO> friends = friendService.getFriendList(userId);
        return Result.success(friends);
    }
    
    /**
     * 发送好友请求
     */
    @PostMapping("/request")
    public Result<String> sendFriendRequest(@RequestBody SendFriendRequestDto dto) {
        Long userId = getCurrentUserIdOrThrow();
        if (!permissionService.hasPermission(userId, "friend:add")) {
            throw new ForbiddenException("当前角色无添加好友权限。");
        }
        
        log.info("收到好友请求: fromUserId={}, toUserId={}, message={}", userId, dto.getToUserId(), dto.getMessage());
        
        // 参数校验
        if (dto.getToUserId() == null) {
            return Result.fail("目标用户ID不能为空");
        }
        
        if (userId.equals(dto.getToUserId())) {
            return Result.fail("不能添加自己为好友");
        }
        
        friendService.sendFriendRequest(userId, dto.getToUserId(), dto.getMessage());
        return Result.success("好友请求已发送");
    }
    
    /**
     * 获取收到的好友请求列表
     */
    @GetMapping("/requests/received")
    public Result<List<FriendRequestVO>> getReceivedRequests() {
        Long userId = getCurrentUserIdOrThrow();
        List<FriendRequestVO> requests = friendService.getReceivedRequests(userId);
        return Result.success(requests);
    }
    
    /**
     * 获取发送的好友请求列表
     */
    @GetMapping("/requests/sent")
    public Result<List<FriendRequestVO>> getSentRequests() {
        Long userId = getCurrentUserIdOrThrow();
        List<FriendRequestVO> requests = friendService.getSentRequests(userId);
        return Result.success(requests);
    }
    
    /**
     * 接受好友请求
     */
    @PostMapping("/requests/{requestId}/accept")
    public Result<String> acceptFriendRequest(@PathVariable Long requestId) {
        Long userId = getCurrentUserIdOrThrow();
        friendService.acceptFriendRequest(requestId, userId);
        return Result.success("已接受好友请求");
    }
    
    /**
     * 拒绝好友请求
     */
    @PostMapping("/requests/{requestId}/reject")
    public Result<String> rejectFriendRequest(@PathVariable Long requestId) {
        Long userId = getCurrentUserIdOrThrow();
        friendService.rejectFriendRequest(requestId, userId);
        return Result.success("已拒绝好友请求");
    }
    
    /**
     * 删除好友
     */
    @DeleteMapping("/{friendId}")
    public Result<String> deleteFriend(@PathVariable Long friendId) {
        Long userId = getCurrentUserIdOrThrow();
        friendService.deleteFriend(userId, friendId);
        return Result.success("已删除好友");
    }
    
    /**
     * 检查是否为好友
     */
    @GetMapping("/check/{targetUserId}")
    public Result<Boolean> checkIsFriend(@PathVariable Long targetUserId) {
        Long userId = getCurrentUserIdOrThrow();
        boolean isFriend = friendService.isFriend(userId, targetUserId);
        return Result.success(isFriend);
    }
    
    /**
     * 获取未处理的好友申请数量
     */
    @GetMapping("/requests/pending-count")
    public Result<Integer> getPendingRequestCount() {
        Long userId = getCurrentUserIdOrThrow();
        int count = friendService.getPendingRequestCount(userId);
        return Result.success(count);
    }
}