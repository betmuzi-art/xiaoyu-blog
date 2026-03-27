package com.xiao.yu.content.vo;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * 专栏详情 VO
 */
@Data
public class PersonalColumnVO {
    
    private Long id;
    private String name;
    private String description;
    private String cover;
    
    // 作者信息
    private Long authorId;
    private String authorName;
    private String authorAvatar;
    
    // 统计信息
    private Integer articleCount;
    private Integer subscriberCount;
    private Integer viewCount;
    
    // 状态
    private Boolean isPublic;
    private Boolean isSubscribed; // 当前用户是否已订阅
    
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
