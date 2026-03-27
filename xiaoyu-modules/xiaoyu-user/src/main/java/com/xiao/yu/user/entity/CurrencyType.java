package com.xiao.yu.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 货币类型配置实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("tb_currency_type")
public class CurrencyType {
    
    @TableId(type = IdType.AUTO)
    private Integer id;
    private String code;
    private String name;
    private String icon;
    private String color;
    private String description;
    private BigDecimal initialAmount;
    private BigDecimal maxAmount;
    private Boolean canTrade;
    private Boolean canWithdraw;
    private BigDecimal exchangeRate;
    private Integer sortOrder;
    private Boolean isActive;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
