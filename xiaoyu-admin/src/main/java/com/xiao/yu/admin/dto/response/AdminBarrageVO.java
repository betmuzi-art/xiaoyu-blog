package com.xiao.yu.admin.dto.response;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 管理端弹幕视图对象
 * 用于返回弹幕管理列表数据
 */
@Data
public class AdminBarrageVO {

    /**
     * 弹幕ID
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
     * 弹幕内容
     */
    private String content;

    /**
     * 弹幕状态
     */
    private Integer status;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;
}