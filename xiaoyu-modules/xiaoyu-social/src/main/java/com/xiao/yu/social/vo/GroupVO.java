package com.xiao.yu.social.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 群组信息 VO
 */
@Data
public class GroupVO {
    
    private Long id;
    private String name;
    private Long ownerId;
    private String avatarUrl;
    private String description;
    private Integer memberCount;
    private String myRole;
    private LocalDateTime createTime;
}
