package com.xiao.yu.content.vo;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 文章详情 VO
 */
@Data
public class ArticleDetailVO {

    private Long id;
    private String title;
    private String summary;
    private String contentMd;   // Markdown源码（编辑时使用）
    private String contentHtml; // 详情页展示HTML
    private String cover;

    // 作者信息
    private Long authorId;
    private String authorName;
    private String authorAvatar;
    private Integer authorLevel;

    // 分类与标签
    private Long categoryId;
    private String categoryName;
    private List<TagVO> tags;

    // 统计数据
    private Integer views;
    private Integer likes;
    private Integer collections;
    private Integer comments;

    // 状态与元数据
    private Boolean isTop;
    private Boolean isOfficial;
    private Boolean isFeatured;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    // 当前用户交互状态 (是否点赞、收藏、关注作者)
    private Boolean hasLiked;
    private Boolean hasCollected;
    private Boolean hasFollowedAuthor;
}
