package com.xiao.yu.admin.controller;

import com.xiao.yu.admin.service.AdminCategoryService;
import com.xiao.yu.common.result.Result;
import com.xiao.yu.content.entity.ArticleCategory;
import com.xiao.yu.framework.web.BaseController;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 管理端分类管理控制器
 * 负责文章分类的增删改查
 */
@Slf4j
@RestController
@RequestMapping("/api/admin/categories")
@RequiredArgsConstructor
public class AdminCategoryController extends BaseController {

    private final AdminCategoryService adminCategoryService;

    /**
     * 获取所有文章分类
     * @return 文章分类列表
     */
    @GetMapping
    public Result<List<ArticleCategory>> getCategoryList() {
        return Result.success(adminCategoryService.getCategoryList());
    }

    /**
     * 创建文章分类
     * @param category 文章分类信息
     * @return 创建结果
     */
    @PostMapping
    public Result<Void> createCategory(@RequestBody ArticleCategory category) {
        adminCategoryService.createCategory(category);
        return Result.success(null);
    }

    /**
     * 更新文章分类
     * @param id 分类ID
     * @param category 文章分类信息
     * @return 更新结果
     */
    @PutMapping("/{id}")
    public Result<Void> updateCategory(@PathVariable Long id, @RequestBody ArticleCategory category) {
        adminCategoryService.updateCategory(id, category);
        return Result.success(null);
    }

    /**
     * 删除文章分类
     * @param id 分类ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    public Result<Void> deleteCategory(@PathVariable Long id) {
        adminCategoryService.deleteCategory(id);
        return Result.success(null);
    }
}
