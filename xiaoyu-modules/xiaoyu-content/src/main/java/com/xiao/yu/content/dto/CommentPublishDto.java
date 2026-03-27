package com.xiao.yu.content.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 评论发布 DTO
 */
@Data
public class CommentPublishDto {

    /**
     * 文章ID
     */
    private Long articleId;

    /**
     * 评论内容
     */
    @NotBlank(message = "评论内容不能为空")
    private String content;

    /**
     * 父评论ID (如果是回复)
     */
    private Long parentId;
}
