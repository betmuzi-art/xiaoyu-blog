package com.xiao.yu.message.task;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.xiao.yu.common.constants.RedisKeyConstants;
import com.xiao.yu.framework.utils.RedisUtil;
import com.xiao.yu.content.entity.Article;
import com.xiao.yu.content.entity.ArticleLike;
import com.xiao.yu.content.mapper.ArticleLikeMapper;
import com.xiao.yu.content.mapper.ArticleMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Slf4j
@Component
@RequiredArgsConstructor
public class LikeSyncTask {

    private final RedisUtil redisUtil;
    private final ArticleLikeMapper articleLikeMapper;
    private final ArticleMapper articleMapper;

    @Scheduled(cron = "0 */5 * * * ?")
    public void syncLikesToDatabase() {
        long startTime = System.currentTimeMillis();
        int likeCount = 0, unlikeCount = 0, errorCount = 0;
        try {
            log.info("[LikeSyncTask] 开始同步点赞数据到数据库...");
            Set<Object> pendingArticleIds = redisUtil.sMembers(RedisKeyConstants.ARTICLE_LIKE_PENDING);
            if (pendingArticleIds == null || pendingArticleIds.isEmpty()) { log.info("[LikeSyncTask] 没有需要同步的点赞数据"); return; }
            log.info("[LikeSyncTask] 待同步文章数: {}", pendingArticleIds.size());
            for (Object articleIdObj : pendingArticleIds) {
                Long articleId = toLong(articleIdObj);
                if (articleId == null) continue;
                try {
                    int[] result = syncArticleLikes(articleId);
                    likeCount += result[0]; unlikeCount += result[1];
                    redisUtil.sRemove(RedisKeyConstants.ARTICLE_LIKE_PENDING, articleIdObj);
                } catch (Exception e) { log.error("[LikeSyncTask] 同步文章 {} 点赞数据失败", articleId, e); errorCount++; }
            }
            long duration = System.currentTimeMillis() - startTime;
            log.info("[LikeSyncTask] 同步完成: likeCount={}, unlikeCount={}, errorCount={}, duration={}ms", likeCount, unlikeCount, errorCount, duration);
        } catch (Exception e) { log.error("[LikeSyncTask] 同步点赞数据失败", e); }
    }

    @Transactional(rollbackFor = Exception.class)
    public int[] syncArticleLikes(Long articleId) {
        String likeKey = RedisKeyConstants.buildArticleLikeKey(articleId);
        String unlikeKey = RedisKeyConstants.buildArticleUnlikeKey(articleId);
        int likeCount = 0, unlikeCount = 0;
        Set<Object> likedUserIds = redisUtil.sMembers(likeKey);
        if (likedUserIds != null && !likedUserIds.isEmpty()) {
            for (Object userIdObj : likedUserIds) {
                Long userId = toLong(userIdObj);
                if (userId == null) continue;
                boolean exists = articleLikeMapper.exists(new LambdaQueryWrapper<ArticleLike>().eq(ArticleLike::getArticleId, articleId).eq(ArticleLike::getUserId, userId));
                if (!exists) { ArticleLike like = ArticleLike.builder().articleId(articleId).userId(userId).build(); articleLikeMapper.insert(like); likeCount++; }
            }
            redisUtil.delete(likeKey);
        }
        Set<Object> unlikedUserIds = redisUtil.sMembers(unlikeKey);
        if (unlikedUserIds != null && !unlikedUserIds.isEmpty()) {
            for (Object userIdObj : unlikedUserIds) {
                Long userId = toLong(userIdObj);
                if (userId == null) continue;
                int deleted = articleLikeMapper.delete(new LambdaQueryWrapper<ArticleLike>().eq(ArticleLike::getArticleId, articleId).eq(ArticleLike::getUserId, userId));
                if (deleted > 0) unlikeCount++;
            }
            redisUtil.delete(unlikeKey);
        }
        if (likeCount > 0 || unlikeCount > 0) {
            long actualLikeCount = articleLikeMapper.selectCount(new LambdaQueryWrapper<ArticleLike>().eq(ArticleLike::getArticleId, articleId));
            articleMapper.update(null, new LambdaUpdateWrapper<Article>().eq(Article::getId, articleId).set(Article::getLikes, (int) actualLikeCount));
        }
        return new int[]{likeCount, unlikeCount};
    }

    private Long toLong(Object obj) {
        if (obj == null) return null;
        if (obj instanceof Long) return (Long) obj;
        if (obj instanceof Integer) return ((Integer) obj).longValue();
        try { return Long.parseLong(obj.toString()); } catch (NumberFormatException e) { return null; }
    }
}
