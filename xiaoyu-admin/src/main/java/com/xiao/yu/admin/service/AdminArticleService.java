package com.xiao.yu.admin.service;

import com.xiao.yu.common.exception.BusinessException;
import com.xiao.yu.content.entity.Article;
import com.xiao.yu.content.service.ArticleService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 管理端文章服务
 * 当前提供置顶/精选状态切换能力
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminArticleService {

    private final ArticleService articleService;

    /**
     * 切换文章置顶状态
     * @param id 文章ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void toggleArticleTop(Long id) {
        Article article = articleService.getById(id);
        if (article == null) {
            throw new BusinessException("文章不存在");
        }
        article.setIsTop(!Boolean.TRUE.equals(article.getIsTop()));
        articleService.updateById(article);
    }

    /**
     * 切换文章精选状态
     * @param id 文章ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void toggleArticleFeatured(Long id) {
        Article article = articleService.getById(id);
        if (article == null) {
            throw new BusinessException("文章不存在");
        }
        article.setIsFeatured(!Boolean.TRUE.equals(article.getIsFeatured()));
        articleService.updateById(article);
    }
}
