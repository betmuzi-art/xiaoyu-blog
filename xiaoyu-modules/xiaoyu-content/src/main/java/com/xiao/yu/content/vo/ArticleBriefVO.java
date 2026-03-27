package com.xiao.yu.content.vo;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 文章简要信息 VO（用于列表展示）
 */
@Data
public class ArticleBriefVO {

    private Long id;
    private String title;
    private String summary;
    private String cover;
    
    // 作者信息
    private Long authorId;
    private String authorName;
    private String authorAvatar;
    private String authorColor;
    
    // 分类信息
    private Long categoryId;
    private String categoryName;
    private String categoryColor;
    private String categorySlug;
    
    // 标签列表
    private List<TagVO> tags;
    
    // 统计数据
    private Integer views;
    private Integer likes;
    private Integer comments;
    private Integer collections;
    private Integer readTime;
    
    // 状态
    private Integer status;
    private Boolean isTop;
    private Boolean isOfficial;
    private Boolean isFeatured;
    
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
