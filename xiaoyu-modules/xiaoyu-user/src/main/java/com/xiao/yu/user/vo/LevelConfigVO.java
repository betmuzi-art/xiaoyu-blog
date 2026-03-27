package com.xiao.yu.user.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * 等级配置VO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LevelConfigVO {
    private Integer level;
    private String name;
    private String icon;
    private String color;
    private Integer minPoints;
    private Integer minCheckInDays;
    private Integer minArticles;
    private Integer minComments;
    private Map<String, Object> privileges;
    private Map<String, Object> rewards;
    private String description;
}
