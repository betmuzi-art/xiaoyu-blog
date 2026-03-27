package com.xiao.yu.message.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xiao.yu.common.enums.ErrorCode;
import com.xiao.yu.common.exception.BusinessException;
import com.xiao.yu.common.result.PageResult;
import com.xiao.yu.content.entity.Article;
import com.xiao.yu.user.entity.User;
import com.xiao.yu.user.entity.UserFollow;
import com.xiao.yu.content.mapper.ArticleMapper;
import com.xiao.yu.user.mapper.UserFollowMapper;
import com.xiao.yu.user.mapper.UserMapper;
import com.xiao.yu.content.vo.ArticleBriefVO;
import com.xiao.yu.message.service.SocialService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SocialServiceImpl implements SocialService {

    private final UserFollowMapper followMapper;
    private final ArticleMapper articleMapper;
    private final UserMapper userMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void followUser(Long followerId, Long followingId) {
        if (followerId.equals(followingId)) throw new BusinessException(ErrorCode.SYS_PARAM_INVALID, "不能关注自己");
        Long count = followMapper.selectCount(new LambdaQueryWrapper<UserFollow>()
                .eq(UserFollow::getFollowerId, followerId).eq(UserFollow::getFollowingId, followingId));
        if (count > 0) return;
        UserFollow follow = UserFollow.builder().followerId(followerId).followingId(followingId).build();
        followMapper.insert(follow);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unfollowUser(Long followerId, Long followingId) {
        followMapper.delete(new LambdaQueryWrapper<UserFollow>()
                .eq(UserFollow::getFollowerId, followerId).eq(UserFollow::getFollowingId, followingId));
    }

    @Override
    public PageResult<ArticleBriefVO> getFollowFeed(Long userId, Integer page, Integer size) {
        List<Long> followingIds = getFollowings(userId);
        if (followingIds.isEmpty()) return new PageResult<ArticleBriefVO>(0L, 0L, List.of());

        Page<Article> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<Article> query = new LambdaQueryWrapper<>();
        query.in(Article::getAuthorId, followingIds).eq(Article::getStatus, 1).orderByDesc(Article::getCreateTime);
        Page<Article> result = articleMapper.selectPage(pageParam, query);
        if (result.getRecords().isEmpty()) return new PageResult<ArticleBriefVO>(result.getTotal(), result.getPages(), List.of());

        List<Long> authorIds = result.getRecords().stream().map(Article::getAuthorId).distinct().collect(Collectors.toList());
        Map<Long, User> authorMap = userMapper.selectBatchIds(authorIds).stream().collect(Collectors.toMap(User::getId, u -> u));

        List<ArticleBriefVO> vos = result.getRecords().stream().map(article -> {
            ArticleBriefVO vo = new ArticleBriefVO();
            vo.setId(article.getId()); vo.setTitle(article.getTitle()); vo.setSummary(article.getSummary());
            vo.setCover(article.getCover()); vo.setViews(article.getViews()); vo.setLikes(article.getLikes());
            vo.setComments(article.getComments()); vo.setCreateTime(article.getCreateTime()); vo.setAuthorId(article.getAuthorId());
            User author = authorMap.get(article.getAuthorId());
            if (author != null) { vo.setAuthorName(author.getNickname()); vo.setAuthorAvatar(author.getAvatarUrl()); }
            return vo;
        }).collect(Collectors.toList());

        return new PageResult<ArticleBriefVO>(result.getTotal(), result.getPages(), vos);
    }

    @Override
    public List<Long> getFollowings(Long userId) {
        return followMapper.selectList(new LambdaQueryWrapper<UserFollow>()
                .eq(UserFollow::getFollowerId, userId).select(UserFollow::getFollowingId))
                .stream().map(UserFollow::getFollowingId).collect(Collectors.toList());
    }
}
