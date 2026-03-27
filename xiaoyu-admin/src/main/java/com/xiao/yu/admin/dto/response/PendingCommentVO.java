package com.xiao.yu.admin.dto.response;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 待审核评论返回对象
 */
@Data
public class PendingCommentVO {

    /**
     * 评论ID
     */
    private Long id;

    /**
     * 评论类型：article/message
     */
    private String commentType;

    /**
     * 评论用户ID
     */
    private Long userId;

    /**
     * 文章ID（文章评论时有值）
     */
    private Long articleId;

    /**
     * 留言ID（留言评论时有值）
     */
    private Long messageId;

    /**
     * 评论内容
     */
    private String content;

    /**
     * 审核状态
     */
    private Integer status;

    /**
     * 提交时间
     */
    private LocalDateTime createTime;

    /**
     * 评论用户昵称
     */
    private String authorName;
}

