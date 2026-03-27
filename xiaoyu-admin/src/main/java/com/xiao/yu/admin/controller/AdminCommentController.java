package com.xiao.yu.admin.controller;

import com.xiao.yu.admin.dto.request.CommentAuditDto;
import com.xiao.yu.admin.dto.response.PendingCommentVO;
import com.xiao.yu.admin.service.AdminCommentService;
import com.xiao.yu.common.result.PageResult;
import com.xiao.yu.common.result.Result;
import com.xiao.yu.framework.web.BaseController;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

/**
 * 管理端评论管理控制器
 * 提供评论的审核、删除和查询功能
 */
@Slf4j
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminCommentController extends BaseController {

    private final AdminCommentService adminCommentService;

    /**
     * 删除文章评论
     * @param id 评论ID
     * @return 删除结果
     */
    @DeleteMapping("/article-comments/{id}")
    public Result<Void> deleteArticleComment(@PathVariable Long id) {
        adminCommentService.deleteArticleComment(id);
        return Result.success(null);
    }

    /**
     * 分页查询待审核评论
     * @param type 评论类型
     * @param page 页码
     * @param pageSize 每页大小
     * @return 待审核评论分页结果
     */
    @GetMapping("/pending-comments")
    public Result<PageResult<PendingCommentVO>> getPendingComments(
            @RequestParam(defaultValue = "article") String type,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer pageSize) {
        return Result.success(adminCommentService.getPendingComments(type, page, pageSize));
    }

    /**
     * 审核单条评论
     * @param type 评论类型
     * @param id 评论ID
     * @param status 审核状态
     * @return 审核结果
     */
    @PutMapping("/comments/{type}/{id}/audit")
    public Result<Void> auditComment(
            @PathVariable String type,
            @PathVariable Long id,
            @RequestParam Integer status) {
        adminCommentService.auditComment(type, id, status);
        return Result.success(null);
    }

    /**
     * 批量审核评论
     * @param type 评论类型
     * @param dto 审核信息
     * @return 批量审核结果
     */
    @PutMapping("/comments/{type}/batch-audit")
    public Result<Void> batchAuditComments(
            @PathVariable String type,
            @Valid @RequestBody CommentAuditDto dto) {
        adminCommentService.batchAuditComments(type, dto.getIds(), dto.getStatus());
        return Result.success(null);
    }

    /**
     * 删除留言评论
     * @param id 评论ID
     * @return 删除结果
     */
    @DeleteMapping("/comments/{id}")
    public Result<Void> deleteMessageComment(@PathVariable Long id) {
        adminCommentService.deleteMessageComment(id);
        return Result.success(null);
    }
}

