package com.xiao.yu.admin.dto.response;

import lombok.Data;

/**
 * 管理端用户经验调整结果视图对象
 */
@Data
public class UserExperienceAdjustVO {

    /**
     * 用户 ID
     */
    private Long userId;

    /**
     * 用户名
     */
    private String username;

    /**
     * 昵称
     */
    private String nickname;

    /**
     * 调整类型：ADD / DEDUCT
     */
    private String type;

    /**
     * 本次调整的经验值
     */
    private Integer changeAmount;

    /**
     * 调整前经验值
     */
    private Integer oldExperience;

    /**
     * 调整后经验值
     */
    private Integer newExperience;

    /**
     * 调整前等级
     */
    private Integer oldLevel;

    /**
     * 调整后等级
     */
    private Integer newLevel;

    /**
     * 是否发生升级
     */
    private Boolean upgraded;

    /**
     * 是否发生降级
     */
    private Boolean downgraded;
}
