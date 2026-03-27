package com.xiao.yu.admin.dto.response;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 管理端说说视图对象
 * 用于返回说说管理列表数据
 */
@Data
public class AdminMomentVO {

    /**
     * 说说ID
     */
    private Long id;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 作者昵称
     */
    private String authorName;

    /**
     * 作者头像颜色
     */
    private String authorColor;

    /**
     * 作者头像URL
     */
    private String authorAvatarUrl;

    /**
     * 说说内容
     */
    private String content;

    /**
     * 说说状态
     */
    private Integer status;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;
}