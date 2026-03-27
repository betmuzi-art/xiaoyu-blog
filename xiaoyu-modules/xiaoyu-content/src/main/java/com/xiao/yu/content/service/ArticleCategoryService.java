package com.xiao.yu.content.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.xiao.yu.content.entity.ArticleCategory;
import com.xiao.yu.content.vo.ArticleCategoryVO;

import java.util.List;

/**
 * 文章分类服务接口
 */
public interface ArticleCategoryService extends IService<ArticleCategory> {
    
    /**
     * 获取所有启用的分类（树形结构）
     */
    List<ArticleCategoryVO> getCategoryTree();
    
    /**
     * 获取所有启用的分类（扁平列表）
     */
    List<ArticleCategory> getEnabledCategories();
    
    /**
     * 根据slug获取分类
     */
    ArticleCategory getCategoryBySlug(String slug);
    
    /**
     * 获取热门分类（按文章数量排序）
     */
    List<ArticleCategoryVO> getHotCategories(Integer limit);
    
    /**
     * 更新分类的文章数量
     */
    void updateArticleCount(Long categoryId);
}
