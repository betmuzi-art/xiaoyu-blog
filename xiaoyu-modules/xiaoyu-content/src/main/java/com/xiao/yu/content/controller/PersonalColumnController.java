package com.xiao.yu.content.controller;

import com.xiao.yu.common.result.Result;
import com.xiao.yu.common.exception.ForbiddenException;
import com.xiao.yu.content.vo.ArticleBriefVO;
import com.xiao.yu.content.vo.PersonalColumnVO;
import com.xiao.yu.content.service.PersonalColumnService;
import com.xiao.yu.framework.web.BaseController;
import com.xiao.yu.user.service.PermissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 个人专栏控制器
 */
@RestController
@RequestMapping("/api/column")
@RequiredArgsConstructor
public class PersonalColumnController extends BaseController {

    private final PersonalColumnService columnService;
    private final PermissionService permissionService;

    /**
     * 创建专栏
     */
    @PostMapping("/create")
    public Result<Long> createColumn(
            @RequestParam String name, 
            @RequestParam(required = false) String description,
            @RequestParam(required = false) String cover,
            @RequestParam(required = false, defaultValue = "1") Integer isPublic) {
        Long userId = getCurrentUserIdOrThrow();
        if (!permissionService.hasPermission(userId, "column:create")) {
            throw new ForbiddenException("当前角色无创建专栏权限。");
        }
        Long columnId = columnService.createColumn(name, description, cover, isPublic == 1, userId);
        return Result.success(columnId);
    }

    /**
     * 添加文章到专栏
     */
    @PostMapping("/{columnId}/article/{articleId}")
    public Result<Void> addArticle(
            @PathVariable Long columnId, 
            @PathVariable Long articleId) {
        Long userId = getCurrentUserIdOrThrow();
        columnService.addArticleToColumn(columnId, articleId, userId);
        return Result.success(null);
    }

    /**
     * 从专栏移除文章
     */
    @DeleteMapping("/{columnId}/article/{articleId}")
    public Result<Void> removeArticle(
            @PathVariable Long columnId,
            @PathVariable Long articleId) {
        Long userId = getCurrentUserIdOrThrow();
        columnService.removeArticleFromColumn(columnId, articleId, userId);
        return Result.success(null);
    }

    /**
     * 获取指定用户的专栏列表
     */
    @GetMapping("/user/{userId}")
    public Result<List<PersonalColumnVO>> getUserColumns(@PathVariable Long userId) {
        Long currentUserId = getCurrentUserId();
        List<PersonalColumnVO> columns = columnService.getUserColumns(userId, currentUserId);
        return Result.success(columns);
    }

    /**
     * 获取专栏详情
     */
    @GetMapping("/{columnId}")
    public Result<PersonalColumnVO> getColumnDetail(@PathVariable Long columnId) {
        Long currentUserId = getCurrentUserId();
        PersonalColumnVO column = columnService.getColumnDetail(columnId, currentUserId);
        return Result.success(column);
    }

    /**
     * 获取专栏下的文章列表
     */
    @GetMapping("/{columnId}/articles")
    public Result<List<ArticleBriefVO>> getColumnArticles(@PathVariable Long columnId) {
        List<ArticleBriefVO> articles = columnService.getColumnArticles(columnId);
        return Result.success(articles);
    }

    /**
     * 更新专栏信息
     */
    @PutMapping("/{columnId}")
    public Result<Void> updateColumn(
            @PathVariable Long columnId,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) String cover,
            @RequestParam(required = false) Integer isPublic) {
        Long userId = getCurrentUserIdOrThrow();
        columnService.updateColumn(columnId, name, description, cover, 
                isPublic != null ? isPublic == 1 : null, userId);
        return Result.success(null);
    }

    /**
     * 删除专栏
     */
    @DeleteMapping("/{columnId}")
    public Result<Void> deleteColumn(@PathVariable Long columnId) {
        Long userId = getCurrentUserIdOrThrow();
        columnService.deleteColumn(columnId, userId);
        return Result.success(null);
    }

    /**
     * 获取热门专栏列表
     */
    @GetMapping("/hot")
    public Result<List<PersonalColumnVO>> getHotColumns(
            @RequestParam(required = false, defaultValue = "10") Integer limit) {
        Long currentUserId = getCurrentUserId();
        List<PersonalColumnVO> columns = columnService.getHotColumns(limit, currentUserId);
        return Result.success(columns);
    }

    /**
     * 订阅专栏
     */
    @PostMapping("/{columnId}/subscribe")
    public Result<Void> subscribe(@PathVariable Long columnId) {
        Long userId = getCurrentUserIdOrThrow();
        try {
            columnService.subscribe(columnId, userId);
            return Result.success(null);
        } catch (Exception e) {
            return Result.fail(e.getMessage());
        }
    }

    /**
     * 取消订阅专栏
     */
    @DeleteMapping("/{columnId}/subscribe")
    public Result<Void> unsubscribe(@PathVariable Long columnId) {
        Long userId = getCurrentUserIdOrThrow();
        try {
            columnService.unsubscribe(columnId, userId);
            return Result.success(null);
        } catch (Exception e) {
            return Result.fail(e.getMessage());
        }
    }

    /**
     * 获取用户订阅的专栏列表
     */
    @GetMapping("/subscribed")
    public Result<List<PersonalColumnVO>> getSubscribedColumns() {
        Long userId = getCurrentUserIdOrThrow();
        List<PersonalColumnVO> columns = columnService.getSubscribedColumns(userId);
        return Result.success(columns);
    }
}
