package com.xiao.yu.content.dto;

import lombok.Data;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * 文章发布/更新 DTO
 */
@Data
public class ArticlePublishDto {

    /**
     * 文章ID (更新时必填)
     */
    private Long id;

    /**
     * 标题
     */
    @NotBlank(message = "标题不能为空")
    private String title;

    /**
     * 摘要 (可选, 若空则自动截取)
     */
    private String summary;

    /**
     * Markdown内容
     */
    @NotBlank(message = "内容不能为空")
    private String contentMd;

    /**
     * HTML内容
     */
    @NotBlank(message = "内容不能为空")
    private String contentHtml;

    /**
     * 封面图
     */
    private String cover;

    /**
     * 分类ID
     */
    private Long categoryId;

    /**
     * 标签ID列表
     */
    private List<Long> tagIds;

    /**
     * 状态: 0-草稿, 1-发布
     */
    @NotNull(message = "状态不能为空")
    private Integer status;
}
