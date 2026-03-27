package com.xiao.yu.content.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.xiao.yu.content.dto.CommentPublishDto;
import com.xiao.yu.content.entity.ArticleComment;
import com.xiao.yu.content.vo.ArticleCommentVO;

import java.util.List;

/**
 * 文章评论服务接口
 */
public interface ArticleCommentService extends IService<ArticleComment> {

    /**
     * 发布评论
     * 
     * @param dto    评论内容
     * @param userId 用户ID
     * @return 评论ID
     */
    Long publishComment(CommentPublishDto dto, Long userId);

    /**
     * 获取文章评论列表（树形结构）
     * 
     * @param articleId     文章ID
     * @param currentUserId 当前用户ID（可为null）
     * @return 评论列表
     */
    List<ArticleCommentVO> getArticleComments(Long articleId, Long currentUserId);

    /**
     * 删除评论
     * 
     * @param commentId 评论ID
     * @param userId    用户ID
     */
    void deleteComment(Long commentId, Long userId);

    /**
     * 点赞评论
     * 
     * @param commentId 评论ID
     * @param userId    用户ID
     */
    void likeComment(Long commentId, Long userId);

    /**
     * 取消点赞评论
     * 
     * @param commentId 评论ID
     * @param userId    用户ID
     */
    void unlikeComment(Long commentId, Long userId);
}
