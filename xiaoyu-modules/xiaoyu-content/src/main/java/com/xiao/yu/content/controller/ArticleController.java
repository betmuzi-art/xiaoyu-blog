package com.xiao.yu.content.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xiao.yu.common.result.PageResult;
import com.xiao.yu.common.result.Result;
import com.xiao.yu.content.dto.ArticlePublishDto;
import com.xiao.yu.content.vo.ArticleBriefVO;
import com.xiao.yu.content.vo.ArticleDetailVO;
import com.xiao.yu.content.service.ArticleService;
import com.xiao.yu.user.service.PermissionService;
import com.xiao.yu.common.exception.ForbiddenException;
import com.xiao.yu.framework.web.BaseController;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

/**
 * 博客文章控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/article")
@RequiredArgsConstructor
public class ArticleController extends BaseController {

    private final ArticleService articleService;
    private final PermissionService permissionService;

    /**
     * 发布/更新文章
     */
    @PostMapping("/publish")
    public Result<Long> publish(@RequestBody @Valid ArticlePublishDto dto) {
        Long userId = getCurrentUserIdOrThrow();
        boolean editing = dto.getId() != null;
        String requiredPermission = editing ? "article:edit" : "article:publish";
        if (!permissionService.hasPermission(userId, requiredPermission)) {
            throw new ForbiddenException("您的角色暂无「发布文章」权限，请联系管理员开通");
        }
        Long articleId = articleService.publishArticle(dto, userId);
        return Result.success(articleId);
    }

    /**
     * 获取文章详情
     */
    @GetMapping("/{id}")
    public Result<ArticleDetailVO> getDetail(@PathVariable Long id) {
        Long currentUserId = getCurrentUserId();
        ArticleDetailVO vo = articleService.getArticleDetail(id, currentUserId);
        return Result.success(vo);
    }

    /**
     * 分页查询文章列表
     */
    @GetMapping("/list")
    public Result<PageResult<ArticleBriefVO>> getArticleList(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "12") Integer size,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) String tagName) {
        
        Long currentUserId = getCurrentUserId();
        
        // 添加日志查看接收到的参数
        log.info("获取文章列表 - page: {}, size: {}, categoryId: {}, keyword: {}, sortBy: {}, tagName: {}", 
                page, size, categoryId, keyword, sortBy, tagName);
        
        Page<ArticleBriefVO> mybatisPage = articleService.getArticleList(page, size, categoryId, keyword, sortBy, currentUserId, tagName);
        
        // 手动转换为 PageResult
        PageResult<ArticleBriefVO> result = new PageResult<>();
        result.setRecords(mybatisPage.getRecords());
        result.setTotal(mybatisPage.getTotal());
        result.setCurrent(mybatisPage.getCurrent());
        result.setSize(mybatisPage.getSize());
        result.setPages(mybatisPage.getPages());
        result.setHasPrevious(mybatisPage.hasPrevious());
        result.setHasNext(mybatisPage.hasNext());
        
        log.info("返回文章列表 - 总数: {}, 当前页: {}, 记录数: {}", 
                result.getTotal(), result.getCurrent(), result.getRecords().size());
        
        return Result.success(result);
    }

    /**
     * 获取精选文章
     */
    @GetMapping("/featured")
    public Result<java.util.List<ArticleBriefVO>> getFeaturedArticles(
            @RequestParam(defaultValue = "5") Integer limit) {
        java.util.List<ArticleBriefVO> articles = articleService.getFeaturedArticles(limit);
        return Result.success(articles);
    }

    /**
     * 点赞文章
     */
    @PostMapping("/{id}/like")
    public Result<Void> likeArticle(@PathVariable Long id) {
        Long userId = getCurrentUserIdOrThrow();
        articleService.likeArticle(id, userId);
        return Result.success(null);
    }

    /**
     * 取消点赞
     */
    @DeleteMapping("/{id}/like")
    public Result<Void> unlikeArticle(@PathVariable Long id) {
        Long userId = getCurrentUserIdOrThrow();
        articleService.unlikeArticle(id, userId);
        return Result.success(null);
    }

    /**
     * 收藏文章
     */
    @PostMapping("/{id}/collect")
    public Result<Void> collectArticle(@PathVariable Long id) {
        Long userId = getCurrentUserIdOrThrow();
        articleService.collectArticle(id, userId);
        return Result.success(null);
    }

    /**
     * 取消收藏
     */
    @DeleteMapping("/{id}/collect")
    public Result<Void> uncollectArticle(@PathVariable Long id) {
        Long userId = getCurrentUserIdOrThrow();
        articleService.uncollectArticle(id, userId);
        return Result.success(null);
    }

    /**
     * 删除文章
     */
    /**
     * Author self-service set article top flag.
     */
    @PutMapping("/{id}/top")
    public Result<Void> setArticleTop(@PathVariable Long id, @RequestParam Boolean value) {
        Long userId = getCurrentUserIdOrThrow();
        articleService.setArticleTopByAuthor(id, userId, value);
        return Result.success(null);
    }

    /**
     * Author self-service set article featured flag.
     */
    @PutMapping("/{id}/featured")
    public Result<Void> setArticleFeatured(@PathVariable Long id, @RequestParam Boolean value) {
        Long userId = getCurrentUserIdOrThrow();
        articleService.setArticleFeaturedByAuthor(id, userId, value);
        return Result.success(null);
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteArticle(@PathVariable Long id) {
        Long userId = getCurrentUserIdOrThrow();
        if (!permissionService.hasPermission(userId, "article:delete")) {
            throw new ForbiddenException("您的角色暂无「删除文章」权限，请联系管理员开通");
        }
        articleService.deleteArticle(id, userId);
        return Result.success(null);
    }

    /**
     * 获取指定用户的文章列表
     */
    @GetMapping("/user/{userId}")
    public Result<PageResult<ArticleBriefVO>> getUserArticles(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "12") Integer size) {
        
        Page<ArticleBriefVO> mybatisPage = articleService.getUserArticles(userId, page, size);
        
        // 手动转换为 PageResult
        PageResult<ArticleBriefVO> result = new PageResult<>();
        result.setRecords(mybatisPage.getRecords());
        result.setTotal(mybatisPage.getTotal());
        result.setCurrent(mybatisPage.getCurrent());
        result.setSize(mybatisPage.getSize());
        result.setPages(mybatisPage.getPages());
        result.setHasPrevious(mybatisPage.hasPrevious());
        result.setHasNext(mybatisPage.hasNext());
        
        return Result.success(result);
    }
}
