package com.xiao.yu.admin.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 管理端用户等级配置请求DTO
 * 用于用户等级的创建和更新操作
 */
@Data
public class AdminUserLevelDto {

    /**
     * 等级值
     */
    @NotNull(message = "等级值不能为空")
    @Min(value = 1, message = "等级值必须大于等于 1")
    private Integer level;

    /**
     * 等级名称
     */
    @NotBlank(message = "等级名称不能为空")
    @Size(max = 50, message = "等级名称长度不能超过 50")
    private String name;

    /**
     * 等级图标
     */
    @Size(max = 100, message = "等级图标长度不能超过 100")
    private String icon;

    /**
     * 等级颜色
     */
    @Size(max = 50, message = "等级颜色长度不能超过 50")
    private String color;

    /**
     * 最低积分
     */
    @NotNull(message = "最低积分不能为空")
    @Min(value = 0, message = "最低积分不能小于 0")
    private Integer minPoints;

    /**
     * 最低签到天数
     */
    @NotNull(message = "最低签到天数不能为空")
    @Min(value = 0, message = "最低签到天数不能小于 0")
    private Integer minCheckInDays;

    /**
     * 最低发文数
     */
    @NotNull(message = "最低发文数不能为空")
    @Min(value = 0, message = "最低发文数不能小于 0")
    private Integer minArticles;

    /**
     * 最低评论数
     */
    @NotNull(message = "最低评论数不能为空")
    @Min(value = 0, message = "最低评论数不能小于 0")
    private Integer minComments;

    /**
     * 等级特权
     */
    private String privileges;

    /**
     * 等级奖励
     */
    private String rewards;

    /**
     * 等级描述
     */
    @Size(max = 500, message = "等级描述长度不能超过 500")
    private String description;

    /**
     * 排序值
     */
    @NotNull(message = "排序值不能为空")
    @Min(value = 0, message = "排序值不能小于 0")
    private Integer sortOrder;

    /**
     * 启用状态
     */
    @NotNull(message = "启用状态不能为空")
    private Boolean isActive;
}
