package com.xiao.yu.content.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xiao.yu.common.enums.ErrorCode;
import com.xiao.yu.common.exception.BusinessException;
import com.xiao.yu.common.service.SysConfigService;
import com.xiao.yu.common.utils.SafeUrlUtils;
import com.xiao.yu.common.utils.SensitiveWordUtil;
import com.xiao.yu.content.entity.*;
import com.xiao.yu.user.entity.User;
import com.xiao.yu.content.mapper.*;
import com.xiao.yu.user.mapper.UserMapper;
import com.xiao.yu.content.entity.Article;
import com.xiao.yu.content.entity.ColumnArticleRel;
import com.xiao.yu.content.entity.ColumnSubscription;
import com.xiao.yu.content.entity.PersonalColumn;
import com.xiao.yu.content.mapper.ArticleMapper;
import com.xiao.yu.content.mapper.ColumnArticleRelMapper;
import com.xiao.yu.content.mapper.ColumnSubscriptionMapper;
import com.xiao.yu.content.mapper.PersonalColumnMapper;
import com.xiao.yu.content.vo.ArticleBriefVO;
import com.xiao.yu.content.vo.PersonalColumnVO;
import com.xiao.yu.content.service.ArticleService;
import com.xiao.yu.content.service.PersonalColumnService;
import com.xiao.yu.user.service.UserLevelPrivilegeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PersonalColumnServiceImpl extends ServiceImpl<PersonalColumnMapper, PersonalColumn>
        implements PersonalColumnService {

    private final ColumnArticleRelMapper relMapper;
    private final ColumnSubscriptionMapper subscriptionMapper;
    private final ArticleMapper articleMapper;
    private final UserMapper userMapper;
    private final ArticleService articleService;
    private final UserLevelPrivilegeService userLevelPrivilegeService;
    private final SysConfigService sysConfigService;

    @Override
    public Long createColumn(String name, String description, String cover, Boolean isPublic, Long userId) {
        userLevelPrivilegeService.ensureCanCreateColumn(userId);
        String sensitiveWords = sysConfigService.getConfigValue("security", "sensitiveWords", "");
        boolean autoReplaceSensitiveWords = "true".equals(sysConfigService.getConfigValue("security", "sensitiveWordsAutoReplace", "false"));
        String sensitiveWordsReplaceChar = sysConfigService.getConfigValue("security", "sensitiveWordsReplaceChar", "*");
        String columnName = autoReplaceSensitiveWords ? SensitiveWordUtil.replace(name, sensitiveWords, sensitiveWordsReplaceChar) : name;
        String columnDescription = autoReplaceSensitiveWords ? SensitiveWordUtil.replace(description, sensitiveWords, sensitiveWordsReplaceChar) : description;
        if (!autoReplaceSensitiveWords && SensitiveWordUtil.containsAny(sensitiveWords, columnName, columnDescription)) {
            throw new BusinessException(ErrorCode.SYS_PARAM_INVALID, "专栏内容包含违规词汇");
        }
        String normalizedCover = normalizeImageUrl(cover);
        if (normalizedCover != null) {
            userLevelPrivilegeService.ensureCanUploadImage(userId);
        }

        PersonalColumn column = PersonalColumn.builder()
                .name(columnName).description(columnDescription).cover(normalizedCover)
                .authorId(userId).isPublic(isPublic != null ? isPublic : true).build();
        save(column);
        return column.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addArticleToColumn(Long columnId, Long articleId, Long userId) {
        PersonalColumn column = getById(columnId);
        if (column == null || !column.getAuthorId().equals(userId))
            throw new BusinessException(ErrorCode.SYS_FORBIDDEN, "无权管理该专栏");
        Long count = relMapper.selectCount(new LambdaQueryWrapper<ColumnArticleRel>()
                .eq(ColumnArticleRel::getColumnId, columnId).eq(ColumnArticleRel::getArticleId, articleId));
        if (count > 0) return;
        relMapper.insert(ColumnArticleRel.builder().columnId(columnId).articleId(articleId).sort(0).build());
    }

    @Override
    public List<PersonalColumnVO> getUserColumns(Long userId, Long currentUserId) {
        return list(new LambdaQueryWrapper<PersonalColumn>()
                .eq(PersonalColumn::getAuthorId, userId).orderByDesc(PersonalColumn::getCreateTime))
                .stream().map(col -> buildColumnVO(col, currentUserId)).collect(Collectors.toList());
    }

    @Override
    public PersonalColumnVO getColumnDetail(Long columnId, Long currentUserId) {
        PersonalColumn column = getById(columnId);
        if (column == null) throw new BusinessException(ErrorCode.SYS_PARAM_INVALID, "专栏不存在");
        if (!column.getIsPublic() && (currentUserId == null || !column.getAuthorId().equals(currentUserId)))
            throw new BusinessException(ErrorCode.SYS_FORBIDDEN, "该专栏为私有");
        return buildColumnVO(column, currentUserId);
    }

    @Override
    public List<ArticleBriefVO> getColumnArticles(Long columnId) {
        List<ColumnArticleRel> rels = relMapper.selectList(new LambdaQueryWrapper<ColumnArticleRel>()
                .eq(ColumnArticleRel::getColumnId, columnId).orderByAsc(ColumnArticleRel::getSort).orderByDesc(ColumnArticleRel::getCreateTime));
        if (rels.isEmpty()) return new ArrayList<>();

        List<Long> articleIds = rels.stream().map(ColumnArticleRel::getArticleId).collect(Collectors.toList());
        List<Article> articles = articleMapper.selectBatchIds(articleIds);

        // 优化：批量查询作者信息，避免 N+1 查询
        List<Long> authorIds = articles.stream().map(Article::getAuthorId).distinct().collect(Collectors.toList());
        java.util.Map<Long, User> authorMap = userMapper.selectBatchIds(authorIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u));

        return articles.stream().map(article -> {
            ArticleBriefVO vo = new ArticleBriefVO();
            vo.setId(article.getId()); vo.setTitle(article.getTitle()); vo.setSummary(article.getSummary());
            vo.setCover(SafeUrlUtils.normalizeHttpOrRelativeUrl(article.getCover())); vo.setAuthorId(article.getAuthorId());

            User author = authorMap.get(article.getAuthorId());
            if (author != null) {
                vo.setAuthorName(author.getNickname() != null ? author.getNickname() : author.getUsername());
                vo.setAuthorAvatar(SafeUrlUtils.normalizeHttpOrRelativeUrl(author.getAvatarUrl()));
                vo.setAuthorColor(author.getAvatarColor());
            }

            vo.setCategoryId(article.getCategoryId()); vo.setViews(article.getViews()); vo.setLikes(article.getLikes());
            vo.setComments(article.getComments()); vo.setCollections(article.getCollections());
            vo.setIsTop(article.getIsTop()); vo.setIsOfficial(article.getIsOfficial());
            vo.setCreateTime(article.getCreateTime()); vo.setUpdateTime(article.getUpdateTime());
            return vo;
        }).collect(Collectors.toList());
    }

    @Override @Transactional(rollbackFor = Exception.class)
    public void removeArticleFromColumn(Long columnId, Long articleId, Long userId) {
        PersonalColumn column = getById(columnId);
        if (column == null || !column.getAuthorId().equals(userId)) throw new BusinessException(ErrorCode.SYS_FORBIDDEN, "无权管理该专栏");
        relMapper.delete(new LambdaQueryWrapper<ColumnArticleRel>().eq(ColumnArticleRel::getColumnId, columnId).eq(ColumnArticleRel::getArticleId, articleId));
    }

    @Override @Transactional(rollbackFor = Exception.class)
    public void updateColumn(Long columnId, String name, String description, String cover, Boolean isPublic, Long userId) {
        PersonalColumn column = getById(columnId);
        if (column == null || !column.getAuthorId().equals(userId)) throw new BusinessException(ErrorCode.SYS_FORBIDDEN, "无权管理该专栏");
        String sensitiveWords = sysConfigService.getConfigValue("security", "sensitiveWords", "");
        boolean autoReplaceSensitiveWords = "true".equals(sysConfigService.getConfigValue("security", "sensitiveWordsAutoReplace", "false"));
        String sensitiveWordsReplaceChar = sysConfigService.getConfigValue("security", "sensitiveWordsReplaceChar", "*");
        String nextName = autoReplaceSensitiveWords ? SensitiveWordUtil.replace(name, sensitiveWords, sensitiveWordsReplaceChar) : name;
        String nextDescription = autoReplaceSensitiveWords ? SensitiveWordUtil.replace(description, sensitiveWords, sensitiveWordsReplaceChar) : description;
        if (!autoReplaceSensitiveWords && SensitiveWordUtil.containsAny(sensitiveWords, nextName, nextDescription)) {
            throw new BusinessException(ErrorCode.SYS_PARAM_INVALID, "专栏内容包含违规词汇");
        }
        if (cover != null) {
            String nextCover = normalizeImageUrl(cover);
            String currentCover = normalizeImageUrl(column.getCover());
            if (nextCover != null && !Objects.equals(nextCover, currentCover)) {
                userLevelPrivilegeService.ensureCanUploadImage(userId);
            }
            column.setCover(nextCover);
        }
        if (nextName != null) column.setName(nextName); if (nextDescription != null) column.setDescription(nextDescription);
        if (isPublic != null) column.setIsPublic(isPublic);
        updateById(column);
    }

    @Override @Transactional(rollbackFor = Exception.class)
    public void deleteColumn(Long columnId, Long userId) {
        PersonalColumn column = getById(columnId);
        if (column == null || !column.getAuthorId().equals(userId)) throw new BusinessException(ErrorCode.SYS_FORBIDDEN, "无权管理该专栏");
        removeById(columnId);
        relMapper.delete(new LambdaQueryWrapper<ColumnArticleRel>().eq(ColumnArticleRel::getColumnId, columnId));
        subscriptionMapper.delete(new LambdaQueryWrapper<ColumnSubscription>().eq(ColumnSubscription::getColumnId, columnId));
    }

    @Override
    public List<PersonalColumnVO> getHotColumns(Integer limit, Long currentUserId) {
        return list(new LambdaQueryWrapper<PersonalColumn>().eq(PersonalColumn::getIsPublic, true)
                .orderByDesc(PersonalColumn::getCreateTime).last("LIMIT " + (limit != null ? limit : 10)))
                .stream().map(col -> buildColumnVO(col, currentUserId))
                .sorted((a, b) -> b.getSubscriberCount() - a.getSubscriberCount()).collect(Collectors.toList());
    }

    @Override @Transactional(rollbackFor = Exception.class)
    public void subscribe(Long columnId, Long userId) {
        if (getById(columnId) == null) throw new BusinessException(ErrorCode.SYS_PARAM_INVALID, "专栏不存在");
        if (isSubscribed(columnId, userId)) return;
        subscriptionMapper.insert(ColumnSubscription.builder().columnId(columnId).userId(userId).build());
    }

    @Override @Transactional(rollbackFor = Exception.class)
    public void unsubscribe(Long columnId, Long userId) {
        subscriptionMapper.delete(new LambdaQueryWrapper<ColumnSubscription>().eq(ColumnSubscription::getColumnId, columnId).eq(ColumnSubscription::getUserId, userId));
    }

    @Override
    public boolean isSubscribed(Long columnId, Long userId) {
        if (userId == null) return false;
        return subscriptionMapper.selectCount(new LambdaQueryWrapper<ColumnSubscription>().eq(ColumnSubscription::getColumnId, columnId).eq(ColumnSubscription::getUserId, userId)) > 0;
    }

    @Override
    public int getSubscriberCount(Long columnId) {
        return subscriptionMapper.selectCount(new LambdaQueryWrapper<ColumnSubscription>().eq(ColumnSubscription::getColumnId, columnId)).intValue();
    }

    @Override
    public List<PersonalColumnVO> getSubscribedColumns(Long userId) {
        List<ColumnSubscription> subs = subscriptionMapper.selectList(new LambdaQueryWrapper<ColumnSubscription>().eq(ColumnSubscription::getUserId, userId).orderByDesc(ColumnSubscription::getCreateTime));
        if (subs.isEmpty()) return new ArrayList<>();
        return listByIds(subs.stream().map(ColumnSubscription::getColumnId).collect(Collectors.toList()))
                .stream().map(col -> buildColumnVO(col, userId)).collect(Collectors.toList());
    }

    private String normalizeImageUrl(String url) {
        if (!SafeUrlUtils.isBlankOrSafeHttpOrRelativeUrl(url)) {
            throw new BusinessException(ErrorCode.SYS_PARAM_INVALID, "专栏封面地址不合法");
        }
        return SafeUrlUtils.normalizeHttpOrRelativeUrl(url);
    }

    private PersonalColumnVO buildColumnVO(PersonalColumn column, Long currentUserId) {
        PersonalColumnVO vo = new PersonalColumnVO();
        vo.setId(column.getId()); vo.setName(column.getName()); vo.setDescription(column.getDescription());
        vo.setCover(SafeUrlUtils.normalizeHttpOrRelativeUrl(column.getCover())); vo.setAuthorId(column.getAuthorId()); vo.setIsPublic(column.getIsPublic());
        vo.setCreateTime(column.getCreateTime());
        User author = userMapper.selectById(column.getAuthorId());
        if (author != null) {
            vo.setAuthorName(author.getNickname() != null ? author.getNickname() : author.getUsername());
            vo.setAuthorAvatar(SafeUrlUtils.normalizeHttpOrRelativeUrl(author.getAvatarUrl()));
        }
        vo.setArticleCount(relMapper.selectCount(new LambdaQueryWrapper<ColumnArticleRel>().eq(ColumnArticleRel::getColumnId, column.getId())).intValue());
        vo.setSubscriberCount(getSubscriberCount(column.getId()));
        vo.setIsSubscribed(currentUserId != null ? isSubscribed(column.getId(), currentUserId) : false);
        return vo;
    }
}
