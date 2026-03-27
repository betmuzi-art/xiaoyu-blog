package com.xiao.yu.content.vo;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 文章分类 VO
 */
@Data
public class ArticleCategoryVO {

    private Long id;
    private String name;
    private String slug;
    private String description;
    private String icon;
    private String color;
    private Long parentId;
    private Integer sortOrder;
    private Integer articleCount;
    private Boolean isEnabled;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    
    /**
     * 子分类列表（用于树形结构）
     */
    private List<ArticleCategoryVO> children;
}
