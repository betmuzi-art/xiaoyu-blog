package com.xiao.yu.admin.controller;

import com.xiao.yu.admin.service.AdminArticleService;
import com.xiao.yu.common.result.Result;
import com.xiao.yu.framework.web.BaseController;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

/**
 * 管理端文章管理控制器
 * 负责文章的审核、置顶、精选、删除等功能
 */
@Slf4j
@RestController
@RequestMapping("/api/admin/articles")
@RequiredArgsConstructor
public class AdminArticleController extends BaseController {

    private final AdminArticleService adminArticleService;

    /**
     * 切换文章置顶状态
     * @param id 文章ID
     * @return 切换结果
     */
    @PutMapping("/{id}/toggle-top")
    public Result<Void> toggleArticleTop(@PathVariable Long id) {
        adminArticleService.toggleArticleTop(id);
        return Result.success(null);
    }

    /**
     * 切换文章精选状态
     * @param id 文章ID
     * @return 切换结果
     */
    @PutMapping("/{id}/toggle-featured")
    public Result<Void> toggleArticleFeatured(@PathVariable Long id) {
        adminArticleService.toggleArticleFeatured(id);
        return Result.success(null);
    }
}
