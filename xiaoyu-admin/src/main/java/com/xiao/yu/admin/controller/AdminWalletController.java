package com.xiao.yu.admin.controller;

import com.xiao.yu.admin.dto.request.WalletAdjustDto;
import com.xiao.yu.admin.dto.request.WalletQueryDto;
import com.xiao.yu.admin.service.AdminWalletService;
import com.xiao.yu.common.result.PageResult;
import com.xiao.yu.common.result.Result;
import com.xiao.yu.framework.web.BaseController;
import com.xiao.yu.user.entity.CurrencyType;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 管理端钱包管理控制器
 * 负责钱包余额调整、交易记录查询、货币类型管理等功能
 */
@Slf4j
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminWalletController extends BaseController {

    private final AdminWalletService adminWalletService;

    /**
     * 获取所有用户钱包列表（分页）
     * @param page 页码
     * @param pageSize 每页大小
     * @param keyword 搜索关键词
     * @param currencyId 货币ID
     * @return 钱包分页结果
     */
    @GetMapping("/wallets")
    public Result<PageResult<Map<String, Object>>> getWalletList(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer currencyId) {
        
        WalletQueryDto dto = new WalletQueryDto();
        dto.setPage(page);
        dto.setPageSize(pageSize);
        dto.setKeyword(keyword);
        dto.setCurrencyId(currencyId);
        
        return Result.success(adminWalletService.getWalletList(dto));
    }

    /**
     * 获取所有货币类型
     * @return 货币类型列表
     */
    @GetMapping("/currency-types")
    public Result<List<CurrencyType>> getCurrencyTypes() {
        return Result.success(adminWalletService.getCurrencyTypes());
    }

    /**
     * 获取交易记录列表（分页）
     * @param page 页码
     * @param pageSize 每页大小
     * @param userId 用户ID
     * @param currencyId 货币ID
     * @param transactionType 交易类型
     * @param keyword 搜索关键词
     * @return 交易记录分页结果
     */
    @GetMapping("/wallet-transactions")
    public Result<PageResult<Map<String, Object>>> getWalletTransactions(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) Integer currencyId,
            @RequestParam(required = false) String transactionType,
            @RequestParam(required = false) String keyword) {
        
        WalletQueryDto dto = new WalletQueryDto();
        dto.setPage(page);
        dto.setPageSize(pageSize);
        dto.setUserId(userId);
        dto.setCurrencyId(currencyId);
        dto.setTransactionType(transactionType);
        dto.setKeyword(keyword);
        
        return Result.success(adminWalletService.getWalletTransactions(dto));
    }

    /**
     * 管理员调整用户钱包余额（充值/扣减）
     * @param dto 调整信息
     * @return 调整结果
     */
    @PostMapping("/wallets/adjust")
    public Result<Void> adjustWalletBalance(@Valid @RequestBody WalletAdjustDto dto) {
        adminWalletService.adjustWalletBalance(dto);
        return Result.success(null);
    }

    /**
     * 创建货币类型
     * @param currencyType 货币类型信息
     * @return 创建结果
     */
    @PostMapping("/currency-types")
    public Result<Void> createCurrencyType(@RequestBody CurrencyType currencyType) {
        adminWalletService.createCurrencyType(currencyType);
        return Result.success(null);
    }

    /**
     * 更新货币类型
     * @param id 货币ID
     * @param currencyType 货币类型信息
     * @return 更新结果
     */
    @PutMapping("/currency-types/{id}")
    public Result<Void> updateCurrencyType(@PathVariable Integer id, @RequestBody CurrencyType currencyType) {
        adminWalletService.updateCurrencyType(id, currencyType);
        return Result.success(null);
    }

    /**
     * 删除货币类型
     * @param id 货币ID
     * @return 删除结果
     */
    @DeleteMapping("/currency-types/{id}")
    public Result<Void> deleteCurrencyType(@PathVariable Integer id) {
        adminWalletService.deleteCurrencyType(id);
        return Result.success(null);
    }

    /**
     * 为所有用户补齐缺失的货币钱包
     * @return 初始化结果
     */
    @PostMapping("/wallets/init-all")
    public Result<Map<String, Object>> initAllUserWallets() {
        return Result.success(adminWalletService.initAllUserWallets());
    }

    /**
     * 获取钱包统计概览
     * @return 统计信息
     */
    @GetMapping("/wallet-stats")
    public Result<Map<String, Object>> getWalletStats() {
        return Result.success(adminWalletService.getWalletStats());
    }
}
