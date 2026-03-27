package com.xiao.yu.system.controller;

import com.xiao.yu.common.result.Result;
import com.xiao.yu.chat.cache.ImCacheService;
import com.xiao.yu.framework.web.BaseController;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * 缓存管理控制器（仅用于开发/调试）
 * 
 * 功能：
 * 1. 手动清除各类缓存
 * 2. 查看缓存状态
 * 3. 预热缓存
 * 
 * 注意：生产环境应该通过权限控制或完全禁用此接口
 * 
 * @author 架构师
 */
@Slf4j
@RestController
@RequestMapping("/api/admin/cache")
public class CacheAdminController extends BaseController {
    
    @Autowired
    private ImCacheService cacheService;
    
    /**
     * 清除好友列表缓存
     * 
     * 使用场景：
     * - 好友关系异常时手动清除缓存
     * - 调试缓存问题
     * 
     * @param userId1 用户1 ID
     * @param userId2 用户2 ID（可选）
     * @return 操作结果
     */
    @PostMapping("/friend/invalidate")
    public Result<String> invalidateFriendCache(
            @RequestParam Long userId1,
            @RequestParam(required = false) Long userId2) {
        
        log.info("手动清除好友列表缓存: userId1={}, userId2={}", userId1, userId2);
        
        try {
            cacheService.invalidateFriendList(userId1, userId2);
            
            String message = userId2 != null 
                ? String.format("已清除用户 %d 和 %d 的好友列表缓存", userId1, userId2)
                : String.format("已清除用户 %d 的好友列表缓存", userId1);
            
            return Result.success(message);
        } catch (Exception e) {
            log.error("清除好友列表缓存失败", e);
            return Result.fail("清除缓存失败: " + e.getMessage());
        }
    }
    
    /**
     * 清除用户信息缓存
     * 
     * @param userId 用户 ID
     * @return 操作结果
     */
    @PostMapping("/user/invalidate")
    public Result<String> invalidateUserCache(@RequestParam Long userId) {
        log.info("手动清除用户信息缓存: userId={}", userId);
        
        try {
            cacheService.invalidateUserInfo(userId);
            return Result.success("已清除用户 " + userId + " 的信息缓存");
        } catch (Exception e) {
            log.error("清除用户信息缓存失败", e);
            return Result.fail("清除缓存失败: " + e.getMessage());
        }
    }
    
    /**
     * 清除群组相关缓存
     * 
     * @param groupId 群组 ID
     * @param userId 用户 ID（可选）
     * @return 操作结果
     */
    @PostMapping("/group/invalidate")
    public Result<String> invalidateGroupCache(
            @RequestParam Long groupId,
            @RequestParam(required = false) Long userId) {
        
        log.info("手动清除群组缓存: groupId={}, userId={}", groupId, userId);
        
        try {
            cacheService.invalidateGroupCache(groupId, userId);
            
            String message = userId != null
                ? String.format("已清除群组 %d 和用户 %d 的相关缓存", groupId, userId)
                : String.format("已清除群组 %d 的相关缓存", groupId);
            
            return Result.success(message);
        } catch (Exception e) {
            log.error("清除群组缓存失败", e);
            return Result.fail("清除缓存失败: " + e.getMessage());
        }
    }
    
    /**
     * 批量清除用户的所有缓存
     * 
     * @param userId 用户 ID
     * @return 操作结果
     */
    @PostMapping("/user/invalidate-all")
    public Result<String> invalidateAllUserCache(@RequestParam Long userId) {
        log.info("批量清除用户所有缓存: userId={}", userId);
        
        try {
            // 清除用户信息
            cacheService.invalidateUserInfo(userId);
            
            // 清除好友列表
            cacheService.invalidateFriendList(userId, null);
            
            // 清除群组列表
            cacheService.invalidateGroupCache(null, userId);
            
            // 清除在线状态
            cacheService.setUserOffline(userId);
            
            return Result.success("已清除用户 " + userId + " 的所有缓存");
        } catch (Exception e) {
            log.error("批量清除用户缓存失败", e);
            return Result.fail("清除缓存失败: " + e.getMessage());
        }
    }
}
