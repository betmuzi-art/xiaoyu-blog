package com.xiao.yu.user.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@TableName("sys_user")
public class User {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String username;
    private String password;
    private String nickname;
    private String avatarColor;
    private String avatarUrl; // 用户上传的头像图片URL

    /**
     * 个性签名
     */
    private String signature;

    /**
     * 经验值
     */
    private Integer experience;

    /**
     * 用户等级 (Lv1-Lv6)
     */
    private Integer level;

    @TableField("user_title")
    private String title;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /**
     * 用户角色列表（非数据库字段，用于接口返回）
     */
    @TableField(exist = false)
    private List<String> roles;

    /**
     * 下一等级值（非数据库字段，用于管理端展示）
     */
    @TableField(exist = false)
    private Integer nextLevel;

    /**
     * 下一等级名称（非数据库字段，用于管理端展示）
     */
    @TableField(exist = false)
    private String nextLevelName;

    /**
     * 当前签到天数（非数据库字段，用于管理端展示）
     */
    @TableField(exist = false)
    private Integer currentCheckInDays;

    /**
     * 当前文章数（非数据库字段，用于管理端展示）
     */
    @TableField(exist = false)
    private Integer currentArticleCount;

    /**
     * 当前评论数（非数据库字段，用于管理端展示）
     */
    @TableField(exist = false)
    private Integer currentCommentCount;

    /**
     * 下一等级缺失的条件列表（非数据库字段，用于管理端展示）
     */
    @TableField(exist = false)
    private List<String> missingUpgradeConditions;

    /**
     * 是否已满足下一等级升级条件（非数据库字段，用于管理端展示）
     */
    @TableField(exist = false)
    private Boolean canUpgrade;

    /**
     * 是否已满级（非数据库字段，用于管理端展示）
     */
    @TableField(exist = false)
    private Boolean maxLevel;

    /**
     * 等级说明摘要（非数据库字段，用于管理端展示）
     */
    @TableField(exist = false)
    private String levelRequirementSummary;
}
