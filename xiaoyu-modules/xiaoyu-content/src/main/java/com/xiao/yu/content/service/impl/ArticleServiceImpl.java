package com.xiao.yu.content.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xiao.yu.common.enums.ErrorCode;
import com.xiao.yu.common.exception.BusinessException;
import com.xiao.yu.content.dto.ArticlePublishDto;
import com.xiao.yu.content.entity.*;
import com.xiao.yu.user.entity.User;
import com.xiao.yu.user.entity.UserFollow;
import com.xiao.yu.common.enums.ActionType;
import com.xiao.yu.content.entity.*;
import com.xiao.yu.content.enums.VersionContentType;
import com.xiao.yu.content.mapper.*;
import com.xiao.yu.content.service.ContentVersionService;
import com.xiao.yu.user.event.UserActivityEvent;
import com.xiao.yu.content.mapper.*;
import com.xiao.yu.user.mapper.UserMapper;
import com.xiao.yu.user.mapper.UserFollowMapper;
import com.xiao.yu.user.service.UserLevelPrivilegeService;
import com.xiao.yu.content.vo.ArticleBriefVO;
import com.xiao.yu.content.vo.ArticleDetailVO;
import com.xiao.yu.content.vo.TagVO;
import com.xiao.yu.content.service.ArticleService;
import com.xiao.yu.common.constants.RedisKeyConstants;
import com.xiao.yu.framework.utils.RedisUtil;
import com.xiao.yu.common.utils.ArticleHtmlSanitizer;
import com.xiao.yu.common.utils.SafeUrlUtils;
import com.xiao.yu.common.utils.SensitiveWordUtil;
import com.xiao.yu.common.service.SysConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ArticleServiceImpl extends ServiceImpl<ArticleMapper, Article> implements ArticleService {

    private final ArticleTagMapper articleTagMapper;
    private final TagMapper tagMapper;
    private final UserMapper userMapper;
    private final ArticleLikeMapper likeMapper;
    private final ArticleCollectionMapper collectionMapper;
    private final UserFollowMapper followMapper;
    private final ArticleCategoryMapper categoryMapper;

    private final ApplicationEventPublisher eventPublisher;
    private final RedisTemplate<String, Object> redisTemplate;
    private final SysConfigService sysConfigService;
    private final RedisUtil redisUtil;
    private final ContentVersionService contentVersionService;
    private final UserLevelPrivilegeService userLevelPrivilegeService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    @Caching(evict = {
            @CacheEvict(value = "article", key = "#dto.id", condition = "#dto.id != null"),
            @CacheEvict(value = "hotArticles", allEntries = true)
    })
    public Long publishArticle(ArticlePublishDto dto, Long userId) {
        String sensitiveWords = sysConfigService.getConfigValue("security", "sensitiveWords", "");
        boolean autoReplaceSensitiveWords = "true".equals(sysConfigService.getConfigValue("security", "sensitiveWordsAutoReplace", "false"));
        String sensitiveWordsReplaceChar = sysConfigService.getConfigValue("security", "sensitiveWordsReplaceChar", "*");
        if (autoReplaceSensitiveWords) {
            dto.setTitle(SensitiveWordUtil.replace(dto.getTitle(), sensitiveWords, sensitiveWordsReplaceChar));
            dto.setSummary(SensitiveWordUtil.replace(dto.getSummary(), sensitiveWords, sensitiveWordsReplaceChar));
            dto.setContentMd(SensitiveWordUtil.replace(dto.getContentMd(), sensitiveWords, sensitiveWordsReplaceChar));
            dto.setContentHtml(SensitiveWordUtil.replace(dto.getContentHtml(), sensitiveWords, sensitiveWordsReplaceChar));
        } else if (SensitiveWordUtil.containsAny(sensitiveWords, dto.getTitle(), dto.getSummary(), dto.getContentMd(), dto.getContentHtml())) {
            throw new BusinessException(ErrorCode.SYS_PARAM_INVALID, "发布失败：内容包含违规词汇");
        }

        dto.setContentHtml(ArticleHtmlSanitizer.sanitize(dto.getContentHtml()));

        boolean isUpdate = dto.getId() != null;
        Article existingArticle = null;
        if (isUpdate) {
            existingArticle = getById(dto.getId());
            if (existingArticle == null) {
                throw new BusinessException(ErrorCode.ARTICLE_NOT_FOUND);
            }
            if (!userId.equals(existingArticle.getAuthorId())) {
                throw new BusinessException(ErrorCode.SYS_FORBIDDEN, "无权修改该文章");
            }
        }
        String nextCover = normalizeImageUrl(dto.getCover());

        // Editing does not consume daily quota; only new publish requests are counted.
        if (!isUpdate) {
            userLevelPrivilegeService.ensureCanPublishArticle(userId);
        }

        String currentCover = existingArticle == null ? null : normalizeImageUrl(existingArticle.getCover());
        boolean coverChanged = !isUpdate
                ? nextCover != null
                : !Objects.equals(currentCover, nextCover);
        // Only enforce upload privilege when user introduces/changes a non-empty cover.
        if (coverChanged && nextCover != null) {
            userLevelPrivilegeService.ensureCanUploadImage(userId);
        }

        int articleStatus = dto.getStatus();
        boolean articleAuditEnabled = "true".equals(sysConfigService.getConfigValue("frontend", "articleAudit", "false"));
        if (articleAuditEnabled && !isUpdate && articleStatus == 1) {
            articleStatus = 0;
        }

        Article article;
        if (isUpdate) {
            article = existingArticle;
            article.setTitle(dto.getTitle());
            article.setSummary(dto.getSummary());
            article.setContentMd(dto.getContentMd());
            article.setContentHtml(dto.getContentHtml());
            article.setCover(nextCover);
            article.setCategoryId(dto.getCategoryId());
            article.setStatus(articleStatus);
            article.setReadTime(calculateReadTime(dto.getContentMd()));
        } else {
            article = Article.builder()
                    .title(dto.getTitle())
                    .summary(dto.getSummary())
                    .contentMd(dto.getContentMd())
                    .contentHtml(dto.getContentHtml())
                    .cover(nextCover)
                    .authorId(userId)
                    .categoryId(dto.getCategoryId())
                    .status(articleStatus)
                    .isTop(false)
                    .isOfficial(false)
                    .isFeatured(false)
                    .readTime(calculateReadTime(dto.getContentMd()))
                    .views(0)
                    .likes(0)
                    .collections(0)
                    .comments(0)
                    .build();
        }

        if (article.getSummary() == null || article.getSummary().isEmpty()) {
            String text = article.getContentMd().length() > 100 
                ? article.getContentMd().substring(0, 100) 
                : article.getContentMd();
            article.setSummary(text);
        }

        saveOrUpdate(article);

        if (!isUpdate) {
            contentVersionService.createInitialVersion(VersionContentType.ARTICLE, article.getId(), userId);
        } else {
            contentVersionService.saveVersion(VersionContentType.ARTICLE, article.getId(), userId, null);
        }

        if (dto.getId() != null) {
            articleTagMapper.delete(new LambdaQueryWrapper<ArticleTag>()
                    .eq(ArticleTag::getArticleId, dto.getId()));
        }

        if (dto.getTagIds() != null && !dto.getTagIds().isEmpty()) {
            List<ArticleTag> articleTags = dto.getTagIds().stream()
                    .map(tagId -> ArticleTag.builder()
                            .articleId(article.getId())
                            .tagId(tagId)
                            .build())
                    .collect(Collectors.toList());
            articleTags.forEach(articleTagMapper::insert);
        }

        if (!isUpdate && articleStatus == 1) {
            eventPublisher.publishEvent(new UserActivityEvent(this, userId, ActionType.PUBLISH_ARTICLE));
        }

        return article.getId();
    }

    private String normalizeImageUrl(String url) {
        if (!SafeUrlUtils.isBlankOrSafeHttpOrRelativeUrl(url)) {
            throw new BusinessException(ErrorCode.SYS_PARAM_INVALID, "文章封面地址不合法");
        }
        return SafeUrlUtils.normalizeHttpOrRelativeUrl(url);
    }

    @Override
    public ArticleDetailVO getArticleDetail(Long id, Long currentUserId) {
        Article article = getById(id);
        if (article == null) {
            throw new BusinessException(ErrorCode.ARTICLE_NOT_FOUND);
        }

        incrementArticleViewCountAsync(id);
        article.setViews(getActualArticleViewCount(id, article.getViews()));

        ArticleDetailVO vo = new ArticleDetailVO();
        BeanUtils.copyProperties(article, vo);
        vo.setContentHtml(ArticleHtmlSanitizer.sanitize(article.getContentHtml()));
        vo.setCover(SafeUrlUtils.normalizeHttpOrRelativeUrl(article.getCover()));
        vo.setLikes(getActualLikeCount(id, article.getLikes()));

        List<Long> authorIds = Collections.singletonList(article.getAuthorId());
        Map<Long, User> authorMap = userMapper.selectBatchIds(authorIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u));

        User author = authorMap.get(article.getAuthorId());
        if (author != null) {
            vo.setAuthorName(author.getNickname());
            vo.setAuthorAvatar(SafeUrlUtils.normalizeHttpOrRelativeUrl(author.getAvatarUrl()));
            vo.setAuthorLevel(author.getLevel());
        }

        if (article.getCategoryId() != null) {
            List<Long> categoryIds = Collections.singletonList(article.getCategoryId());
            Map<Long, ArticleCategory> categoryMap = categoryMapper.selectBatchIds(categoryIds).stream()
                    .collect(Collectors.toMap(ArticleCategory::getId, c -> c));
            ArticleCategory category = categoryMap.get(article.getCategoryId());
            if (category != null) {
                vo.setCategoryName(category.getName());
            }
        }

        if (currentUserId != null) {
            String likeKey = RedisKeyConstants.buildArticleLikeKey(id);
            String unlikeKey = RedisKeyConstants.buildArticleUnlikeKey(id);

            boolean likedInRedis = redisUtil.sIsMember(likeKey, currentUserId);
            boolean unlikedInRedis = redisUtil.sIsMember(unlikeKey, currentUserId);
            boolean likedInDb = likeMapper.exists(
                    new LambdaQueryWrapper<ArticleLike>()
                            .eq(ArticleLike::getArticleId, id)
                            .eq(ArticleLike::getUserId, currentUserId));

            if (likedInRedis) {
                vo.setHasLiked(true);
            } else if (unlikedInRedis) {
                vo.setHasLiked(false);
            } else {
                vo.setHasLiked(likedInDb);
            }

            boolean collectedInDb = collectionMapper.exists(
                    new LambdaQueryWrapper<ArticleCollection>()
                            .eq(ArticleCollection::getArticleId, id)
                            .eq(ArticleCollection::getUserId, currentUserId));
            vo.setHasCollected(collectedInDb);

            List<UserFollow> userFollows = followMapper.selectList(
                    new LambdaQueryWrapper<UserFollow>()
                            .eq(UserFollow::getFollowerId, currentUserId)
                            .eq(UserFollow::getFollowingId, article.getAuthorId())
                            .last("LIMIT 1"));
            vo.setHasFollowedAuthor(!userFollows.isEmpty());
        } else {
            vo.setHasLiked(false);
            vo.setHasCollected(false);
            vo.setHasFollowedAuthor(false);
        }

        vo.setTags(getArticleTags(id));
        return vo;
    }

    @Override
    public Page<ArticleBriefVO> getArticleList(Integer page, Integer size, Long categoryId, String keyword, String sortBy, Long currentUserId, String tagName) {
        log.info("ArticleService.getArticleList - categoryId: {}, keyword: {}, sortBy: {}, tagName: {}", categoryId, keyword, sortBy, tagName);
        
        Page<Article> articlePage = new Page<>(page, size);
        LambdaQueryWrapper<Article> wrapper = new LambdaQueryWrapper<Article>()
                .and(w -> {
                    w.eq(Article::getStatus, 1);
                    if (currentUserId != null) {
                        w.or(inner -> inner.eq(Article::getStatus, 0).eq(Article::getAuthorId, currentUserId));
                    }
                });
        
        if (tagName != null && !tagName.isEmpty()) {
            Tag tag = tagMapper.selectOne(new LambdaQueryWrapper<Tag>().eq(Tag::getName, tagName));
            if (tag != null) {
                List<Long> articleIds = articleTagMapper.selectList(
                        new LambdaQueryWrapper<ArticleTag>().eq(ArticleTag::getTagId, tag.getId())
                ).stream().map(ArticleTag::getArticleId).collect(Collectors.toList());
                if (!articleIds.isEmpty()) {
                    wrapper.in(Article::getId, articleIds);
                } else {
                    Page<ArticleBriefVO> emptyPage = new Page<>(page, size, 0);
                    emptyPage.setRecords(Collections.emptyList());
                    return emptyPage;
                }
            } else {
                Page<ArticleBriefVO> emptyPage = new Page<>(page, size, 0);
                emptyPage.setRecords(Collections.emptyList());
                return emptyPage;
            }
        }
        
        if (categoryId != null) {
            wrapper.eq(Article::getCategoryId, categoryId);
        }
        if (keyword != null && !keyword.isEmpty()) {
            wrapper.and(w -> w.like(Article::getTitle, keyword).or().like(Article::getSummary, keyword));
        }
        wrapper.orderByDesc(Article::getIsTop);
        if ("hot".equals(sortBy)) {
            wrapper.orderByDesc(Article::getLikes);
        } else if ("views".equals(sortBy)) {
            wrapper.orderByDesc(Article::getViews);
        } else {
            wrapper.orderByDesc(Article::getCreateTime);
        }
        
        Page<Article> result = baseMapper.selectPage(articlePage, wrapper);
        Page<ArticleBriefVO> voPage = new Page<>(result.getCurrent(), result.getSize(), result.getTotal());
        voPage.setRecords(batchConvertToBriefVO(result.getRecords()));
        return voPage;
    }

    @Override
    @Cacheable(value = "hotArticles", key = "#limit", unless = "#result.isEmpty()")
    public List<ArticleBriefVO> getFeaturedArticles(Integer limit) {
        List<Article> articles = baseMapper.selectList(
                new LambdaQueryWrapper<Article>()
                        .eq(Article::getStatus, 1)
                        .eq(Article::getIsFeatured, true)
                        .orderByDesc(Article::getCreateTime)
                        .last("LIMIT " + limit));
        return batchConvertToBriefVO(articles);
    }

    @Override
    public void likeArticle(Long articleId, Long userId) {
        String likeKey = RedisKeyConstants.buildArticleLikeKey(articleId);
        String unlikeKey = RedisKeyConstants.buildArticleUnlikeKey(articleId);
        if (redisUtil.sIsMember(likeKey, userId)) return;
        boolean existsInDb = likeMapper.exists(new LambdaQueryWrapper<ArticleLike>()
                .eq(ArticleLike::getArticleId, articleId).eq(ArticleLike::getUserId, userId));
        if (existsInDb && !redisUtil.sIsMember(unlikeKey, userId)) return;
        redisUtil.sAdd(likeKey, userId);
        redisUtil.sRemove(unlikeKey, userId);
        redisUtil.sAdd(RedisKeyConstants.ARTICLE_LIKE_PENDING, articleId);
    }

    @Override
    public void unlikeArticle(Long articleId, Long userId) {
        String likeKey = RedisKeyConstants.buildArticleLikeKey(articleId);
        String unlikeKey = RedisKeyConstants.buildArticleUnlikeKey(articleId);
        if (redisUtil.sIsMember(likeKey, userId)) {
            redisUtil.sRemove(likeKey, userId);
            redisUtil.sAdd(RedisKeyConstants.ARTICLE_LIKE_PENDING, articleId);
            return;
        }
        boolean existsInDb = likeMapper.exists(new LambdaQueryWrapper<ArticleLike>()
                .eq(ArticleLike::getArticleId, articleId).eq(ArticleLike::getUserId, userId));
        if (existsInDb) {
            redisUtil.sAdd(unlikeKey, userId);
            redisUtil.sAdd(RedisKeyConstants.ARTICLE_LIKE_PENDING, articleId);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void collectArticle(Long articleId, Long userId) {
        boolean exists = collectionMapper.exists(new LambdaQueryWrapper<ArticleCollection>()
                .eq(ArticleCollection::getArticleId, articleId).eq(ArticleCollection::getUserId, userId));
        if (exists) return;
        collectionMapper.insert(ArticleCollection.builder().articleId(articleId).userId(userId).build());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void uncollectArticle(Long articleId, Long userId) {
        collectionMapper.delete(new LambdaQueryWrapper<ArticleCollection>()
                .eq(ArticleCollection::getArticleId, articleId).eq(ArticleCollection::getUserId, userId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @Caching(evict = {
            @CacheEvict(value = "article", key = "#articleId"),
            @CacheEvict(value = "hotArticles", allEntries = true)
    })
    public void deleteArticle(Long articleId, Long userId) {
        Article article = getById(articleId);
        if (article == null) throw new BusinessException(ErrorCode.ARTICLE_NOT_FOUND);
        if (!article.getAuthorId().equals(userId)) throw new BusinessException(ErrorCode.SYS_FORBIDDEN, "无权删除该文章");
        baseMapper.update(null, new LambdaUpdateWrapper<Article>()
                .eq(Article::getId, articleId).set(Article::getStatus, 2));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = "hotArticles", allEntries = true)
    public void setArticleTopByAuthor(Long articleId, Long userId, Boolean top) {
        if (top == null) {
            throw new BusinessException(ErrorCode.SYS_PARAM_INVALID, "Missing required parameter: top");
        }

        Article article = getById(articleId);
        if (article == null) {
            throw new BusinessException(ErrorCode.ARTICLE_NOT_FOUND);
        }
        if (!article.getAuthorId().equals(userId)) {
            throw new BusinessException(ErrorCode.SYS_FORBIDDEN, "无权修改该文章");
        }

        boolean targetTop = Boolean.TRUE.equals(top);
        if (targetTop) {
            userLevelPrivilegeService.ensureCanPinArticle(userId);
        }

        update(new LambdaUpdateWrapper<Article>()
                .eq(Article::getId, articleId)
                .set(Article::getIsTop, targetTop));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = "hotArticles", allEntries = true)
    public void setArticleFeaturedByAuthor(Long articleId, Long userId, Boolean featured) {
        if (featured == null) {
            throw new BusinessException(ErrorCode.SYS_PARAM_INVALID, "Missing required parameter: featured");
        }

        Article article = getById(articleId);
        if (article == null) {
            throw new BusinessException(ErrorCode.ARTICLE_NOT_FOUND);
        }
        if (!article.getAuthorId().equals(userId)) {
            throw new BusinessException(ErrorCode.SYS_FORBIDDEN, "无权修改该文章");
        }

        boolean targetFeatured = Boolean.TRUE.equals(featured);
        if (targetFeatured) {
            userLevelPrivilegeService.ensureCanRecommend(userId);
        }

        update(new LambdaUpdateWrapper<Article>()
                .eq(Article::getId, articleId)
                .set(Article::getIsFeatured, targetFeatured));
    }

    private Integer calculateReadTime(String content) {
        if (content == null || content.isEmpty()) return 1;
        return Math.max(1, (int) Math.ceil(content.length() / 300.0));
    }

    private List<TagVO> getArticleTags(Long articleId) {
        List<ArticleTag> articleTags = articleTagMapper.selectList(
                new LambdaQueryWrapper<ArticleTag>().eq(ArticleTag::getArticleId, articleId));
        if (articleTags.isEmpty()) return Collections.emptyList();
        List<Long> tagIds = articleTags.stream().map(ArticleTag::getTagId).collect(Collectors.toList());
        return tagMapper.selectBatchIds(tagIds).stream().map(tag -> {
            TagVO vo = new TagVO();
            vo.setId(tag.getId());
            vo.setName(tag.getName());
            return vo;
        }).collect(Collectors.toList());
    }

    private List<ArticleBriefVO> batchConvertToBriefVO(List<Article> articles) {
        if (articles == null || articles.isEmpty()) return new ArrayList<>();
        List<Long> articleIds = articles.stream().map(Article::getId).collect(Collectors.toList());
        List<Long> authorIds = articles.stream().map(Article::getAuthorId).distinct().collect(Collectors.toList());
        List<Long> categoryIds = articles.stream().map(Article::getCategoryId).filter(id -> id != null).distinct().collect(Collectors.toList());

        Map<Long, User> authorMap = authorIds.isEmpty() ? Collections.emptyMap() :
                userMapper.selectBatchIds(authorIds).stream().collect(Collectors.toMap(User::getId, u -> u));
        Map<Long, ArticleCategory> categoryMap = categoryIds.isEmpty() ? Collections.emptyMap() :
                categoryMapper.selectBatchIds(categoryIds).stream().collect(Collectors.toMap(ArticleCategory::getId, c -> c));
        List<ArticleTag> allArticleTags = articleTagMapper.selectList(
                new LambdaQueryWrapper<ArticleTag>().in(ArticleTag::getArticleId, articleIds));
        Map<Long, List<ArticleTag>> articleTagMap = allArticleTags.stream().collect(Collectors.groupingBy(ArticleTag::getArticleId));
        Map<Long, Tag> tagMap = allArticleTags.isEmpty() ? Collections.emptyMap() :
                tagMapper.selectBatchIds(allArticleTags.stream().map(ArticleTag::getTagId).distinct().collect(Collectors.toList()))
                        .stream().collect(Collectors.toMap(Tag::getId, t -> t));

        final Map<Long, User> fAuthorMap = authorMap;
        final Map<Long, ArticleCategory> fCategoryMap = categoryMap;
        final Map<Long, Tag> fTagMap = tagMap;

        return articles.stream().map(article -> {
            ArticleBriefVO vo = new ArticleBriefVO();
            BeanUtils.copyProperties(article, vo);
            vo.setCover(SafeUrlUtils.normalizeHttpOrRelativeUrl(article.getCover()));
            vo.setLikes(getActualLikeCount(article.getId(), article.getLikes()));
            User a = fAuthorMap.get(article.getAuthorId());
            if (a != null) {
                vo.setAuthorName(a.getNickname());
                vo.setAuthorAvatar(SafeUrlUtils.normalizeHttpOrRelativeUrl(a.getAvatarUrl()));
                vo.setAuthorColor(a.getAvatarColor());
            }
            if (article.getCategoryId() != null) {
                ArticleCategory c = fCategoryMap.get(article.getCategoryId());
                if (c != null) { vo.setCategoryName(c.getName()); vo.setCategoryColor(c.getColor()); vo.setCategorySlug(c.getSlug()); }
            }
            List<ArticleTag> ats = articleTagMap.getOrDefault(article.getId(), new ArrayList<>());
            vo.setTags(ats.stream().map(at -> { Tag t = fTagMap.get(at.getTagId()); if (t != null) { TagVO tv = new TagVO(); tv.setId(t.getId()); tv.setName(t.getName()); return tv; } return null; }).filter(tv -> tv != null).collect(Collectors.toList()));
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    public Page<ArticleBriefVO> getUserArticles(Long authorId, Integer page, Integer size) {
        Page<Article> result = baseMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<Article>()
                        .eq(Article::getAuthorId, authorId)
                        .eq(Article::getStatus, 1)
                        .orderByDesc(Article::getIsTop)
                        .orderByDesc(Article::getCreateTime));
        Page<ArticleBriefVO> voPage = new Page<>(result.getCurrent(), result.getSize(), result.getTotal());
        voPage.setRecords(batchConvertToBriefVO(result.getRecords()));
        return voPage;
    }

    private void incrementArticleViewCountAsync(Long articleId) {
        try { redisTemplate.opsForValue().increment(RedisKeyConstants.ARTICLE_VIEWS + articleId); }
        catch (Exception e) { log.error("[ArticleService] 增加浏览量失败: articleId={}", articleId, e); }
    }

    private Integer getActualArticleViewCount(Long articleId, Integer dbViews) {
        try {
            Object ri = redisTemplate.opsForValue().get(RedisKeyConstants.ARTICLE_VIEWS + articleId);
            int base = dbViews != null ? dbViews : 0;
            return ri != null ? base + Integer.parseInt(ri.toString()) : base;
        } catch (Exception e) { return dbViews != null ? dbViews : 0; }
    }

    private Integer getActualLikeCount(Long articleId, Integer dbLikes) {
        try {
            long pl = redisUtil.sSize(RedisKeyConstants.buildArticleLikeKey(articleId));
            long pu = redisUtil.sSize(RedisKeyConstants.buildArticleUnlikeKey(articleId));
            if (pl == 0 && pu == 0) return Math.max(0, dbLikes != null ? dbLikes : 0);
            long dbCount = likeMapper.selectCount(new LambdaQueryWrapper<ArticleLike>().eq(ArticleLike::getArticleId, articleId));
            return Math.max(0, (int) (dbCount + pl - pu));
        } catch (Exception e) { return Math.max(0, dbLikes != null ? dbLikes : 0); }
    }
}
