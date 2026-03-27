package com.xiao.yu.user.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * 用户等级信息VO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserLevelVO {
    private Integer currentLevel;
    private String currentLevelName;
    private String currentLevelIcon;
    private String currentLevelColor;
    private Integer currentPoints;
    private Integer currentExperience;
    private Integer nextLevel;
    private String nextLevelName;
    private Integer nextLevelPoints;
    private Integer pointsNeeded;
    private Integer progressPercentage;
    private Map<String, Object> privileges;
    private Boolean isMaxLevel;
}
