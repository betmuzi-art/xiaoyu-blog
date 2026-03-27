package com.xiao.yu.admin.dto.response;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 管理端友链申请视图对象
 * 用于返回友链申请管理列表数据
 */
@Data
public class AdminFriendLinkApplicationVO {

    /**
     * 申请ID
     */
    private Long id;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 申请人昵称
     */
    private String submitterName;

    /**
     * 申请人头像URL
     */
    private String submitterAvatarUrl;

    /**
     * 申请人头像颜色
     */
    private String submitterColor;

    /**
     * 审核人昵称
     */
    private String reviewerName;

    /**
     * 网站名称
     */
    private String siteName;

    /**
     * 网站URL
     */
    private String siteUrl;

    /**
     * 网站Logo
     */
    private String siteLogo;

    /**
     * 网站描述
     */
    private String siteDescription;

    /**
     * 联系人姓名
     */
    private String contactName;

    /**
     * 联系邮箱
     */
    private String contactEmail;

    /**
     * RSS地址
     */
    private String rssUrl;

    /**
     * 标签
     */
    private String tags;

    /**
     * 备注
     */
    private String remark;

    /**
     * 申请状态
     */
    private Integer status;

    /**
     * 是否已导入友链
     */
    private Boolean imported;

    /**
     * 审核时间
     */
    private LocalDateTime reviewedTime;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;
}