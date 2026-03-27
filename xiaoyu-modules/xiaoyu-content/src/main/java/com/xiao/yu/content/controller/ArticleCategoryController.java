package com.xiao.yu.content.controller;

import com.xiao.yu.common.result.Result;
import com.xiao.yu.content.entity.ArticleCategory;
import com.xiao.yu.content.vo.ArticleCategoryVO;
import com.xiao.yu.content.service.ArticleCategoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 文章分类控制器
 */
@RestController
@RequestMapping("/api/article-category")
@RequiredArgsConstructor
public class ArticleCategoryController {

    private final ArticleCategoryService articleCategoryService;

    /**
     * 获取分类树（包含子分类）
     */
    @GetMapping("/tree")
    public Result<List<ArticleCategoryVO>> getCategoryTree() {
        List<ArticleCategoryVO> tree = articleCategoryService.getCategoryTree();
        return Result.success(tree);
    }

    /**
     * 获取所有启用的分类（扁平列表）
     */
    @GetMapping("/list")
    public Result<List<ArticleCategory>> getCategories() {
        List<ArticleCategory> categories = articleCategoryService.getEnabledCategories();
        return Result.success(categories);
    }

    /**
     * 根据slug获取分类详情
     */
    @GetMapping("/slug/{slug}")
    public Result<ArticleCategory> getCategoryBySlug(@PathVariable String slug) {
        ArticleCategory category = articleCategoryService.getCategoryBySlug(slug);
        if (category == null) {
            return Result.fail("分类不存在");
        }
        return Result.success(category);
    }

    /**
     * 获取热门分类
     */
    @GetMapping("/hot")
    public Result<List<ArticleCategoryVO>> getHotCategories(@RequestParam(defaultValue = "10") Integer limit) {
        List<ArticleCategoryVO> categories = articleCategoryService.getHotCategories(limit);
        return Result.success(categories);
    }

    /**
     * 根据ID获取分类详情
     */
    @GetMapping("/{id}")
    public Result<ArticleCategory> getCategoryById(@PathVariable Long id) {
        ArticleCategory category = articleCategoryService.getById(id);
        if (category == null) {
            return Result.fail("分类不存在");
        }
        return Result.success(category);
    }
}
