package com.xiao.yu.message.controller;

import com.xiao.yu.common.result.PageResult;
import com.xiao.yu.common.result.Result;
import com.xiao.yu.content.vo.ArticleBriefVO;
import com.xiao.yu.message.service.SocialService;
import com.xiao.yu.framework.web.BaseController;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * 社交控制器 (关注、Feed)
 */
@RestController
@RequestMapping("/api/social")
public class SocialController extends BaseController {

    @Autowired
    private SocialService socialService;

    @PostMapping("/follow/{userId}")
    public Result<Void> follow(@PathVariable Long userId) {
        Long currentUserId = getCurrentUserIdOrThrow();
        socialService.followUser(currentUserId, userId);
        return Result.success(null);
    }

    @PostMapping("/unfollow/{userId}")
    public Result<Void> unfollow(@PathVariable Long userId) {
        Long currentUserId = getCurrentUserIdOrThrow();
        socialService.unfollowUser(currentUserId, userId);
        return Result.success(null);
    }

    @GetMapping("/feed")
    public Result<PageResult<ArticleBriefVO>> getFeed(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {
        Long currentUserId = getCurrentUserIdOrThrow();
        size = Math.min(size, 50);
        PageResult<ArticleBriefVO> result = socialService.getFollowFeed(currentUserId, page, size);
        return Result.success(result);
    }
}
