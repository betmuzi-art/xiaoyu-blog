package com.xiao.yu.admin.dto.request;

import lombok.Data;

/**
 * 钱包查询请求DTO
 */
@Data
public class WalletQueryDto {
    /**
     * 页码
     */
    private Integer page = 1;

    /**
     * 每页大小
     */
    private Integer pageSize = 10;

    /**
     * 搜索关键词
     */
    private String keyword;

    /**
     * 货币ID
     */
    private Integer currencyId;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 交易类型
     */
    private String transactionType;
}
