package com.xiao.yu.message.service;

import com.xiao.yu.common.result.PageResult;
import com.xiao.yu.content.vo.ArticleBriefVO;
import java.util.List;

/**
 * 社交服务接口 (关注、Feed)
 */
public interface SocialService {
    void followUser(Long followerId, Long followingId);
    void unfollowUser(Long followerId, Long followingId);
    PageResult<ArticleBriefVO> getFollowFeed(Long userId, Integer page, Integer size);
    List<Long> getFollowings(Long userId);
}
