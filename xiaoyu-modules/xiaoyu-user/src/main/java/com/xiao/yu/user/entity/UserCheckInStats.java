package com.xiao.yu.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 用户签到统计实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("tb_user_check_in_stats")
public class UserCheckInStats {
    
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Integer totalDays;
    private Integer consecutiveDays;
    private Integer maxConsecutiveDays;
    private LocalDate lastCheckInDate;
    private Integer totalPoints;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
