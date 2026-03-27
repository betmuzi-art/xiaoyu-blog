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
 * 签到记录实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("tb_check_in")
public class CheckIn {
    
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private LocalDate checkInDate;
    private Integer rewardPoints;
    private Integer consecutiveDays;
    private LocalDateTime createTime;
}
