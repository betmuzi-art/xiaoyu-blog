package com.xiao.yu.content.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xiao.yu.content.entity.ArticleCategory;
import com.xiao.yu.content.mapper.ArticleCategoryMapper;
import com.xiao.yu.content.vo.ArticleCategoryVO;
import com.xiao.yu.content.service.ArticleCategoryService;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 文章分类服务实现
 */
@Service
public class ArticleCategoryServiceImpl extends ServiceImpl<ArticleCategoryMapper, ArticleCategory> 
        implements ArticleCategoryService {

    @Override
    public List<ArticleCategoryVO> getCategoryTree() {
        List<ArticleCategory> allCategories = getEnabledCategories();
        return buildCategoryTree(allCategories);
    }

    @Override
    public List<ArticleCategory> getEnabledCategories() {
        return baseMapper.selectList(
            new LambdaQueryWrapper<ArticleCategory>()
                .eq(ArticleCategory::getIsEnabled, true)
                .orderByAsc(ArticleCategory::getSortOrder)
                .orderByDesc(ArticleCategory::getCreateTime));
    }

    @Override
    public ArticleCategory getCategoryBySlug(String slug) {
        return baseMapper.selectOne(
            new LambdaQueryWrapper<ArticleCategory>()
                .eq(ArticleCategory::getSlug, slug)
                .eq(ArticleCategory::getIsEnabled, true));
    }

    @Override
    public List<ArticleCategoryVO> getHotCategories(Integer limit) {
        return baseMapper.selectList(
            new LambdaQueryWrapper<ArticleCategory>()
                .eq(ArticleCategory::getIsEnabled, true)
                .orderByDesc(ArticleCategory::getArticleCount)
                .last("LIMIT " + (limit != null ? limit : 10)))
            .stream().map(this::convertToVO).collect(Collectors.toList());
    }

    @Override
    public void updateArticleCount(Long categoryId) {
        ArticleCategory category = baseMapper.selectById(categoryId);
        if (category != null) { /* 由触发器自动维护 */ }
    }

    private List<ArticleCategoryVO> buildCategoryTree(List<ArticleCategory> categories) {
        List<ArticleCategoryVO> voList = categories.stream().map(this::convertToVO).collect(Collectors.toList());
        Map<Long, ArticleCategoryVO> categoryMap = voList.stream().collect(Collectors.toMap(ArticleCategoryVO::getId, vo -> vo));
        List<ArticleCategoryVO> rootCategories = new ArrayList<>();
        for (ArticleCategoryVO vo : voList) {
            if (vo.getParentId() == null) {
                rootCategories.add(vo);
            } else {
                ArticleCategoryVO parent = categoryMap.get(vo.getParentId());
                if (parent != null) {
                    if (parent.getChildren() == null) parent.setChildren(new ArrayList<>());
                    parent.getChildren().add(vo);
                }
            }
        }
        return rootCategories;
    }

    private ArticleCategoryVO convertToVO(ArticleCategory category) {
        ArticleCategoryVO vo = new ArticleCategoryVO();
        BeanUtils.copyProperties(category, vo);
        return vo;
    }
}
