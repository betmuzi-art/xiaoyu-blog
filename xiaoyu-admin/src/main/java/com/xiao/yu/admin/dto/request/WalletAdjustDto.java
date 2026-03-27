package com.xiao.yu.admin.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 钱包余额调整请求DTO
 */
@Data
public class WalletAdjustDto {
    /**
     * 用户ID
     */
    @NotNull(message = "用户ID不能为空")
    private Long userId;

    /**
     * 货币ID
     */
    @NotNull(message = "货币ID不能为空")
    private Integer currencyId;

    /**
     * 调整金额（正数为充值，负数为扣减）
     */
    @NotNull(message = "调整金额不能为空")
    private BigDecimal amount;

    /**
     * 备注
     */
    @Size(max = 200, message = "备注长度不能超过200")
    private String remark;
}
