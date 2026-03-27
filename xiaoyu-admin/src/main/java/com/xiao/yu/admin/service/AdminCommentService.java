package com.xiao.yu.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xiao.yu.admin.dto.response.PendingCommentVO;
import com.xiao.yu.admin.enums.AuditStatus;
import com.xiao.yu.admin.enums.CommentType;
import com.xiao.yu.common.exception.BusinessException;
import com.xiao.yu.common.result.PageResult;
import com.xiao.yu.content.entity.ArticleComment;
import com.xiao.yu.content.service.ArticleCommentService;
import com.xiao.yu.message.entity.Comment;
import com.xiao.yu.message.service.CommentService;
import com.xiao.yu.user.entity.User;
import com.xiao.yu.user.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 管理端评论服务
 * 处理评论的审核、查询和删除业务逻辑
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminCommentService {

    private final ArticleCommentService articleCommentService;
    private final CommentService commentService;
    private final UserService userService;

    /**
     * 删除文章评论
     * @param id 评论ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteArticleComment(Long id) {
        boolean success = articleCommentService.removeById(id);
        if (!success) {
            throw new BusinessException("删除失败，评论不存在");
        }
    }

    /**
     * 查询待审核评论（文章评论/留言评论）
     * @param type 评论类型
     * @param page 页码
     * @param pageSize 每页大小
     * @return 待审核评论分页结果
     */
    public PageResult<PendingCommentVO> getPendingComments(String type, Integer page, Integer pageSize) {
        if (!CommentType.isValid(type)) {
            throw new BusinessException("无效的评论类型");
        }

        CommentType commentType = CommentType.fromCode(type);
        if (commentType == CommentType.ARTICLE) {
            Page<ArticleComment> pageParam = new Page<>(page, pageSize);
            Page<ArticleComment> data = articleCommentService.page(pageParam,
                    new LambdaQueryWrapper<ArticleComment>()
                            .eq(ArticleComment::getStatus, AuditStatus.PENDING.getValue())
                            .eq(ArticleComment::getIsDeleted, false)
                            .orderByDesc(ArticleComment::getCreateTime));

            Map<Long, String> nicknameMap = getUserNicknameMap(
                    data.getRecords().stream().map(ArticleComment::getUserId).collect(Collectors.toSet()));

            List<PendingCommentVO> records = data.getRecords().stream().map(item -> {
                PendingCommentVO vo = new PendingCommentVO();
                vo.setId(item.getId());
                vo.setCommentType(CommentType.ARTICLE.getCode());
                vo.setUserId(item.getUserId());
                vo.setArticleId(item.getArticleId());
                vo.setContent(item.getContent());
                vo.setStatus(item.getStatus());
                vo.setCreateTime(item.getCreateTime());
                vo.setAuthorName(nicknameMap.getOrDefault(item.getUserId(), "未知用户"));
                return vo;
            }).toList();

            return PageResult.of(
                    records,
                    data.getTotal(),
                    data.getCurrent(),
                    data.getSize(),
                    data.getPages(),
                    data.hasPrevious(),
                    data.hasNext());
        }

        Page<Comment> pageParam = new Page<>(page, pageSize);
        Page<Comment> data = commentService.page(pageParam,
                new LambdaQueryWrapper<Comment>()
                        .eq(Comment::getStatus, AuditStatus.PENDING.getValue())
                        .orderByDesc(Comment::getCreateTime));

        Map<Long, String> nicknameMap = getUserNicknameMap(
                data.getRecords().stream().map(Comment::getUserId).collect(Collectors.toSet()));

        List<PendingCommentVO> records = data.getRecords().stream().map(item -> {
            PendingCommentVO vo = new PendingCommentVO();
            vo.setId(item.getId());
            vo.setCommentType(CommentType.MESSAGE.getCode());
            vo.setUserId(item.getUserId());
            vo.setMessageId(item.getMessageId());
            vo.setContent(item.getContent());
            vo.setStatus(item.getStatus());
            vo.setCreateTime(item.getCreateTime());
            vo.setAuthorName(nicknameMap.getOrDefault(item.getUserId(), "未知用户"));
            return vo;
        }).toList();

        return PageResult.of(
                records,
                data.getTotal(),
                data.getCurrent(),
                data.getSize(),
                data.getPages(),
                data.hasPrevious(),
                data.hasNext());
    }

    /**
     * 审核单条评论
     * @param type 评论类型
     * @param id 评论ID
     * @param status 审核状态
     */
    @Transactional(rollbackFor = Exception.class)
    public void auditComment(String type, Long id, Integer status) {
        if (!AuditStatus.isValid(status)) {
            throw new BusinessException("无效的审核状态");
        }
        if (!CommentType.isValid(type)) {
            throw new BusinessException("无效的评论类型");
        }

        CommentType commentType = CommentType.fromCode(type);
        if (commentType == CommentType.ARTICLE) {
            ArticleComment comment = articleCommentService.getById(id);
            if (comment == null) {
                throw new BusinessException("评论不存在");
            }
            comment.setStatus(status);
            articleCommentService.updateById(comment);
        } else {
            Comment comment = commentService.getById(id);
            if (comment == null) {
                throw new BusinessException("评论不存在");
            }
            comment.setStatus(status);
            commentService.updateById(comment);
        }
    }

    /**
     * 批量审核评论
     * @param type 评论类型
     * @param ids 评论ID列表
     * @param status 审核状态
     */
    @Transactional(rollbackFor = Exception.class)
    public void batchAuditComments(String type, List<Long> ids, Integer status) {
        if (!AuditStatus.isValid(status)) {
            throw new BusinessException("无效的审核状态");
        }
        if (!CommentType.isValid(type)) {
            throw new BusinessException("无效的评论类型");
        }

        CommentType commentType = CommentType.fromCode(type);
        if (commentType == CommentType.ARTICLE) {
            LambdaUpdateWrapper<ArticleComment> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.in(ArticleComment::getId, ids)
                    .set(ArticleComment::getStatus, status);
            articleCommentService.update(updateWrapper);
        } else {
            LambdaUpdateWrapper<Comment> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.in(Comment::getId, ids)
                    .set(Comment::getStatus, status);
            commentService.update(updateWrapper);
        }
    }

    /**
     * 删除留言评论
     * @param id 评论ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteMessageComment(Long id) {
        boolean success = commentService.removeById(id);
        if (!success) {
            throw new BusinessException("删除失败，评论不存在");
        }
    }

    /**
     * 批量获取用户昵称映射，避免审核列表中的 N+1 查询
     * @param userIds 用户ID集合
     * @return 用户昵称映射
     */
    private Map<Long, String> getUserNicknameMap(Set<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Map.of();
        }
        return userService.listByIds(userIds).stream().collect(Collectors.toMap(
                User::getId,
                user -> user.getNickname() != null ? user.getNickname() : user.getUsername(),
                (a, b) -> a
        ));
    }
}
