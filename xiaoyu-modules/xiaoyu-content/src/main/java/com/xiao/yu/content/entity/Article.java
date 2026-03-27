package com.xiao.yu.content.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 文章实体类
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("tb_article")
public class Article {

    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 文章标题
     */
    private String title;

    /**
     * 文章摘要
     */
    private String summary;

    /**
     * Markdown内容
     */
    private String contentMd;

    /**
     * HTML内容
     */
    private String contentHtml;

    /**
     * 文章封面URL
     */
    private String cover;

    /**
     * 作者ID
     */
    private Long authorId;

    /**
     * 分类ID
     */
    private Long categoryId;

    /**
     * 浏览量
     */
    private Integer views;

    /**
     * 点赞数
     */
    private Integer likes;

    /**
     * 收藏数
     */
    private Integer collections;

    /**
     * 评论数
     */
    private Integer comments;

    /**
     * 状态: 0-草稿, 1-发布, 2-下架
     */
    private Integer status;

    /**
     * 是否置顶: 0-否, 1-是
     */
    private Boolean isTop;

    /**
     * 是否官方: 0-否, 1-是
     */
    private Boolean isOfficial;

    /**
     * 是否精选: 0-否, 1-是
     */
    private Boolean isFeatured;

    /**
     * 预计阅读时长(分钟)
     */
    private Integer readTime;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
