package com.xiao.yu.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiao.yu.user.entity.UserWallet;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;

@Mapper
public interface UserWalletMapper extends BaseMapper<UserWallet> {

    /**
     * 原子性地调整钱包余额
     * 使用数据库层面的原子操作，避免竞态条件
     *
     * @param userId 用户ID
     * @param currencyId 货币ID
     * @param amount 调整金额（正数为增加，负数为减少）
     * @return 影响的行数（1表示成功，0表示余额不足或钱包不存在）
     */
    @Update("UPDATE tb_user_wallet " +
            "SET balance = balance + #{amount}, " +
            "    total_income = CASE WHEN #{amount} > 0 THEN total_income + #{amount} ELSE total_income END, " +
            "    total_expense = CASE WHEN #{amount} < 0 THEN total_expense + ABS(#{amount}) ELSE total_expense END, " +
            "    update_time = NOW() " +
            "WHERE user_id = #{userId} " +
            "  AND currency_id = #{currencyId} " +
            "  AND balance + #{amount} >= 0")
    int adjustBalanceAtomic(@Param("userId") Long userId,
                           @Param("currencyId") Integer currencyId,
                           @Param("amount") BigDecimal amount);
}
