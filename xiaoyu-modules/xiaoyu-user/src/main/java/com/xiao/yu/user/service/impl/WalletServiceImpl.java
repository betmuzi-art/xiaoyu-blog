package com.xiao.yu.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xiao.yu.common.result.PageResult;
import com.xiao.yu.user.entity.CurrencyType;
import com.xiao.yu.user.entity.UserWallet;
import com.xiao.yu.user.entity.WalletTransaction;
import com.xiao.yu.user.mapper.CurrencyTypeMapper;
import com.xiao.yu.user.mapper.UserWalletMapper;
import com.xiao.yu.user.mapper.WalletTransactionMapper;
import com.xiao.yu.user.vo.WalletBalanceVO;
import com.xiao.yu.user.vo.WalletTransactionVO;
import com.xiao.yu.user.service.WalletService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class WalletServiceImpl implements WalletService {
    
    private final UserWalletMapper userWalletMapper;
    private final CurrencyTypeMapper currencyTypeMapper;
    private final WalletTransactionMapper transactionMapper;
    
    @Override
    public List<WalletBalanceVO> getUserWalletBalance(Long userId) {
        List<UserWallet> wallets = userWalletMapper.selectList(
                new LambdaQueryWrapper<UserWallet>().eq(UserWallet::getUserId, userId));
        if (wallets.isEmpty()) return List.of();
        
        List<Integer> currencyIds = wallets.stream().map(UserWallet::getCurrencyId).collect(Collectors.toList());
        List<CurrencyType> currencyTypes = currencyTypeMapper.selectBatchIds(currencyIds);
        Map<Integer, CurrencyType> currencyMap = currencyTypes.stream()
                .collect(Collectors.toMap(CurrencyType::getId, c -> c));
        
        return wallets.stream().map(wallet -> {
            CurrencyType currency = currencyMap.get(wallet.getCurrencyId());
            if (currency == null) return null;
            return WalletBalanceVO.builder()
                    .currencyCode(currency.getCode()).currencyName(currency.getName())
                    .currencyIcon(currency.getIcon()).currencyColor(currency.getColor())
                    .balance(wallet.getBalance()).frozenAmount(wallet.getFrozenAmount())
                    .totalIncome(wallet.getTotalIncome()).totalExpense(wallet.getTotalExpense()).build();
        }).filter(vo -> vo != null).collect(Collectors.toList());
    }
    
    @Override
    public PageResult<WalletTransactionVO> getTransactions(Long userId, Integer page, Integer size,
                                                            Integer currencyId, String transactionType) {
        LambdaQueryWrapper<WalletTransaction> wrapper = new LambdaQueryWrapper<WalletTransaction>()
                .eq(WalletTransaction::getUserId, userId).orderByDesc(WalletTransaction::getCreateTime);
        if (currencyId != null) wrapper.eq(WalletTransaction::getCurrencyId, currencyId);
        if (transactionType != null && !transactionType.isEmpty()) wrapper.eq(WalletTransaction::getTransactionType, transactionType);
        
        Page<WalletTransaction> pageParam = new Page<>(page, size);
        Page<WalletTransaction> pageResult = transactionMapper.selectPage(pageParam, wrapper);
        if (pageResult.getRecords().isEmpty()) return PageResult.empty();
        
        List<Integer> currencyIds = pageResult.getRecords().stream()
                .map(WalletTransaction::getCurrencyId).distinct().collect(Collectors.toList());
        List<CurrencyType> currencyTypes = currencyTypeMapper.selectBatchIds(currencyIds);
        Map<Integer, CurrencyType> currencyMap = currencyTypes.stream()
                .collect(Collectors.toMap(CurrencyType::getId, c -> c));
        
        List<WalletTransactionVO> voList = pageResult.getRecords().stream().map(tx -> {
            CurrencyType currency = currencyMap.get(tx.getCurrencyId());
            if (currency == null) return null;
            return WalletTransactionVO.builder()
                    .id(tx.getId()).currencyName(currency.getName()).currencyIcon(currency.getIcon())
                    .currencyColor(currency.getColor()).transactionType(tx.getTransactionType())
                    .amount(tx.getAmount()).balanceBefore(tx.getBalanceBefore()).balanceAfter(tx.getBalanceAfter())
                    .source(tx.getSource()).remark(tx.getRemark()).createTime(tx.getCreateTime()).build();
        }).filter(vo -> vo != null).collect(Collectors.toList());
        
        PageResult<WalletTransactionVO> result = new PageResult<>();
        result.setRecords(voList);
        result.setTotal(pageResult.getTotal());
        result.setCurrent((long) page);
        result.setSize((long) size);
        result.setPages(pageResult.getPages());
        result.setHasPrevious(pageResult.hasPrevious());
        result.setHasNext(pageResult.hasNext());
        return result;
    }
}
