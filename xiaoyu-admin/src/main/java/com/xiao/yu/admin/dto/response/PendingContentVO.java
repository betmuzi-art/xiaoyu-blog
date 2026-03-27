package com.xiao.yu.admin.dto.response;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 待审核内容返回对象
 */
@Data
public class PendingContentVO {

    /**
     * 内容ID
     */
    private Long id;

    /**
     * 内容类型：article/message
     */
    private String contentType;

    /**
     * 文章标题（仅文章有值）
     */
    private String title;

    /**
     * 文章摘要（仅文章有值）
     */
    private String summary;

    /**
     * 内容正文（仅留言有值）
     */
    private String content;

    /**
     * 作者ID（文章有值）
     */
    private Long authorId;

    /**
     * 用户ID（留言有值）
     */
    private Long userId;

    /**
     * 分类ID（文章有值）
     */
    private Long categoryId;

    /**
     * 作者昵称
     */
    private String authorName;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;
}

