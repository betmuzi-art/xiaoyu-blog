package com.xiao.yu.user.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.xiao.yu.common.result.PageResult;
import com.xiao.yu.common.result.Result;
import com.xiao.yu.user.vo.WalletBalanceVO;
import com.xiao.yu.user.vo.WalletTransactionVO;
import com.xiao.yu.user.service.WalletService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 钱包控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/wallet")
@RequiredArgsConstructor
public class WalletController {
    
    private final WalletService walletService;
    
    /**
     * 获取用户钱包余额
     */
    @GetMapping("/balance")
    public Result<List<WalletBalanceVO>> getWalletBalance() {
        try {
            Long userId = StpUtil.getLoginIdAsLong();
            List<WalletBalanceVO> balances = walletService.getUserWalletBalance(userId);
            return Result.success(balances);
        } catch (Exception e) {
            log.error("获取钱包余额失败", e);
            return Result.fail("获取钱包余额失败");
        }
    }
    
    /**
     * 获取交易记录
     */
    @GetMapping("/transactions")
    public Result<PageResult<WalletTransactionVO>> getTransactions(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) Integer currencyId,
            @RequestParam(required = false) String transactionType) {
        try {
            Long userId = StpUtil.getLoginIdAsLong();
            PageResult<WalletTransactionVO> result = walletService.getTransactions(
                    userId, page, size, currencyId, transactionType);
            return Result.success(result);
        } catch (Exception e) {
            log.error("获取交易记录失败", e);
            return Result.fail("获取交易记录失败");
        }
    }
}
