package com.xiao.yu.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 用户等级配置实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("tb_user_level")
public class UserLevel {
    
    @TableId(type = IdType.AUTO)
    private Integer id;
    private Integer level;
    private String name;
    private String icon;
    private String color;
    private Integer minPoints;
    private Integer minCheckInDays;
    private Integer minArticles;
    private Integer minComments;
    private String privileges;
    private String rewards;
    private String description;
    private Integer sortOrder;
    private Boolean isActive;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
