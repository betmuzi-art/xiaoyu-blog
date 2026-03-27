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
 * 钱包交易记录实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("tb_wallet_transaction")
public class WalletTransaction {
    
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Integer currencyId;
    private String transactionType;
    private BigDecimal amount;
    private BigDecimal balanceBefore;
    private BigDecimal balanceAfter;
    private String source;
    private Long sourceId;
    private Long relatedUserId;
    private String remark;
    private LocalDateTime createTime;
}
