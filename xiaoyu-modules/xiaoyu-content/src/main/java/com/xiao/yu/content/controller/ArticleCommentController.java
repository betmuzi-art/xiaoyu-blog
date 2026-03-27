package com.xiao.yu.content.controller;

import com.xiao.yu.common.result.Result;
import com.xiao.yu.common.exception.ForbiddenException;
import com.xiao.yu.content.dto.CommentPublishDto;
import com.xiao.yu.content.vo.ArticleCommentVO;
import com.xiao.yu.content.service.ArticleCommentService;
import com.xiao.yu.user.service.PermissionService;
import com.xiao.yu.framework.web.BaseController;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 文章评论控制器
 */
@RestController
@RequestMapping("/api/article-comment")
@RequiredArgsConstructor
public class ArticleCommentController extends BaseController {

    private final ArticleCommentService articleCommentService;
    private final PermissionService permissionService;

    /**
     * 发布评论
     */
    @PostMapping
    public Result<Long> publishComment(@RequestBody @Valid CommentPublishDto dto) {
        Long userId = getCurrentUserIdOrThrow();
        if (!permissionService.hasPermission(userId, "article:comment")) {
            throw new ForbiddenException("您的角色暂无「评论文章」权限，请联系管理员开通");
        }
        Long commentId = articleCommentService.publishComment(dto, userId);
        return Result.success(commentId);
    }

    /**
     * 获取文章评论列表
     */
    @GetMapping("/article/{articleId}")
    public Result<List<ArticleCommentVO>> getArticleComments(@PathVariable Long articleId) {
        Long currentUserId = getCurrentUserId();
        List<ArticleCommentVO> comments = articleCommentService.getArticleComments(articleId, currentUserId);
        return Result.success(comments);
    }

    /**
     * 删除评论
     */
    @DeleteMapping("/{id}")
    public Result<Void> deleteComment(@PathVariable Long id) {
        Long userId = getCurrentUserIdOrThrow();
        articleCommentService.deleteComment(id, userId);
        return Result.success(null);
    }

    /**
     * 点赞评论
     */
    @PostMapping("/{id}/like")
    public Result<Void> likeComment(@PathVariable Long id) {
        Long userId = getCurrentUserIdOrThrow();
        articleCommentService.likeComment(id, userId);
        return Result.success(null);
    }

    /**
     * 取消点赞评论
     */
    @DeleteMapping("/{id}/like")
    public Result<Void> unlikeComment(@PathVariable Long id) {
        Long userId = getCurrentUserIdOrThrow();
        articleCommentService.unlikeComment(id, userId);
        return Result.success(null);
    }
}
