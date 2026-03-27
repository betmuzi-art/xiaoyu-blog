package com.xiao.yu.admin.dto.response;

import lombok.Data;

/**
 * 管理端用户等级调整结果视图对象
 */
@Data
public class UserLevelAdjustVO {

    private Long userId;
    private String username;
    private String nickname;
    private Integer oldLevel;
    private Integer newLevel;
    private String oldLevelName;
    private String newLevelName;
    private Integer currentExperience;
}
