package com.xiao.yu.user.service;

import com.xiao.yu.common.result.PageResult;
import com.xiao.yu.user.vo.WalletBalanceVO;
import com.xiao.yu.user.vo.WalletTransactionVO;

import java.util.List;

/**
 * 钱包服务接口
 */
public interface WalletService {
    List<WalletBalanceVO> getUserWalletBalance(Long userId);
    PageResult<WalletTransactionVO> getTransactions(Long userId, Integer page, Integer size,
                                                     Integer currencyId, String transactionType);
}
