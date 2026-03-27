package com.xiao.yu.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiao.yu.common.exception.BusinessException;
import com.xiao.yu.content.entity.ArticleCategory;
import com.xiao.yu.content.service.ArticleCategoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 管理端分类服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminCategoryService {

    private final ArticleCategoryService articleCategoryService;

    /**
     * 查询文章分类列表（按排序值升序）
     * @return 文章分类列表
     */
    public List<ArticleCategory> getCategoryList() {
        return articleCategoryService.list(
                new LambdaQueryWrapper<ArticleCategory>().orderByAsc(ArticleCategory::getSortOrder)
        );
    }

    /**
     * 创建文章分类
     * @param category 文章分类信息
     */
    @Transactional(rollbackFor = Exception.class)
    public void createCategory(ArticleCategory category) {
        category.setIsEnabled(true);
        articleCategoryService.save(category);
    }

    /**
     * 更新文章分类
     * @param id 分类ID
     * @param category 文章分类信息
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateCategory(Long id, ArticleCategory category) {
        category.setId(id);
        boolean success = articleCategoryService.updateById(category);
        if (!success) {
            throw new BusinessException("更新失败，分类不存在");
        }
    }

    /**
     * 删除文章分类
     * @param id 分类ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteCategory(Long id) {
        boolean success = articleCategoryService.removeById(id);
        if (!success) {
            throw new BusinessException("删除失败，分类不存在");
        }
    }
}
