package com.xiao.yu.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xiao.yu.admin.constant.AdminConstants;
import com.xiao.yu.admin.dto.request.WalletAdjustDto;
import com.xiao.yu.admin.dto.request.WalletQueryDto;
import com.xiao.yu.admin.helper.UserSearchHelper;
import com.xiao.yu.common.exception.BusinessException;
import com.xiao.yu.common.result.PageResult;
import com.xiao.yu.user.entity.CurrencyType;
import com.xiao.yu.user.entity.User;
import com.xiao.yu.user.entity.UserWallet;
import com.xiao.yu.user.entity.WalletTransaction;
import com.xiao.yu.user.mapper.CurrencyTypeMapper;
import com.xiao.yu.user.mapper.UserWalletMapper;
import com.xiao.yu.user.mapper.WalletTransactionMapper;
import com.xiao.yu.user.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 管理端钱包服务
 * 提供钱包列表、交易记录、余额调整、币种管理与统计能力
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminWalletService {

    private final UserWalletMapper userWalletMapper;
    private final WalletTransactionMapper walletTransactionMapper;
    private final CurrencyTypeMapper currencyTypeMapper;
    private final UserService userService;
    private final UserSearchHelper userSearchHelper;

    /**
     * 分页查询钱包列表，支持关键字和币种筛选
     * @param dto 查询参数
     * @return 钱包分页结果
     */
    public PageResult<Map<String, Object>> getWalletList(WalletQueryDto dto) {
        Page<UserWallet> pageParam = new Page<>(dto.getPage(), dto.getPageSize());
        LambdaQueryWrapper<UserWallet> wrapper = new LambdaQueryWrapper<>();

        if (dto.getCurrencyId() != null) {
            wrapper.eq(UserWallet::getCurrencyId, dto.getCurrencyId());
        }

        // 关键字先转用户 ID，再应用到钱包查询，减少无效扫描。
        List<Long> searchUserIds = userSearchHelper.searchUserIdsByKeyword(dto.getKeyword());
        if (searchUserIds != null) {
            if (searchUserIds.isEmpty()) {
                return PageResult.empty();
            }
            wrapper.in(UserWallet::getUserId, searchUserIds);
        }

        wrapper.orderByDesc(UserWallet::getBalance);
        Page<UserWallet> result = userWalletMapper.selectPage(pageParam, wrapper);

        Set<Long> userIds = new HashSet<>();
        Set<Integer> currencyIds = new HashSet<>();
        result.getRecords().forEach(w -> {
            userIds.add(w.getUserId());
            currencyIds.add(w.getCurrencyId());
        });

        Map<Long, User> userMap = new HashMap<>();
        if (!userIds.isEmpty()) {
            userService.listByIds(userIds).forEach(u -> userMap.put(u.getId(), u));
        }

        Map<Integer, CurrencyType> currencyMap = new HashMap<>();
        if (!currencyIds.isEmpty()) {
            currencyTypeMapper.selectBatchIds(currencyIds).forEach(c -> currencyMap.put(c.getId(), c));
        }

        List<Map<String, Object>> records = new ArrayList<>();
        for (UserWallet w : result.getRecords()) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", w.getId());
            map.put("userId", w.getUserId());
            map.put("currencyId", w.getCurrencyId());
            map.put("balance", w.getBalance());
            map.put("frozenAmount", w.getFrozenAmount());
            map.put("totalIncome", w.getTotalIncome());
            map.put("totalExpense", w.getTotalExpense());
            map.put("createTime", w.getCreateTime());
            map.put("updateTime", w.getUpdateTime());

            User user = userMap.get(w.getUserId());
            map.put("username", user != null ? user.getUsername() : "-");
            map.put("nickname", user != null ? user.getNickname() : "-");
            map.put("avatarColor", user != null ? user.getAvatarColor() : null);

            CurrencyType ct = currencyMap.get(w.getCurrencyId());
            map.put("currencyName", ct != null ? ct.getName() : "-");
            map.put("currencyIcon", ct != null ? ct.getIcon() : "💰");
            map.put("currencyCode", ct != null ? ct.getCode() : "-");

            records.add(map);
        }

        PageResult<Map<String, Object>> pageResult = new PageResult<>();
        pageResult.setRecords(records);
        pageResult.setTotal(result.getTotal());
        pageResult.setCurrent((long) dto.getPage());
        pageResult.setSize((long) dto.getPageSize());
        pageResult.setPages(result.getPages());
        return pageResult;
    }

    /**
     * 查询币种列表（按 sortOrder 升序）
     * @return 币种列表
     */
    public List<CurrencyType> getCurrencyTypes() {
        return currencyTypeMapper.selectList(
                new LambdaQueryWrapper<CurrencyType>().orderByAsc(CurrencyType::getSortOrder)
        );
    }

    /**
     * 分页查询钱包交易流水，支持用户、币种、类型与关键字筛选
     * @param dto 查询参数
     * @return 交易记录分页结果
     */
    public PageResult<Map<String, Object>> getWalletTransactions(WalletQueryDto dto) {
        Page<WalletTransaction> pageParam = new Page<>(dto.getPage(), dto.getPageSize());
        LambdaQueryWrapper<WalletTransaction> wrapper = new LambdaQueryWrapper<>();

        if (dto.getUserId() != null) {
            wrapper.eq(WalletTransaction::getUserId, dto.getUserId());
        }
        if (dto.getCurrencyId() != null) {
            wrapper.eq(WalletTransaction::getCurrencyId, dto.getCurrencyId());
        }
        if (dto.getTransactionType() != null && !dto.getTransactionType().isEmpty()) {
            wrapper.eq(WalletTransaction::getTransactionType, dto.getTransactionType());
        }

        List<Long> searchUserIds = userSearchHelper.searchUserIdsByKeyword(dto.getKeyword());
        if (searchUserIds != null) {
            if (searchUserIds.isEmpty()) {
                return PageResult.empty();
            }
            wrapper.in(WalletTransaction::getUserId, searchUserIds);
        }

        wrapper.orderByDesc(WalletTransaction::getCreateTime);
        Page<WalletTransaction> result = walletTransactionMapper.selectPage(pageParam, wrapper);

        Set<Long> userIds = new HashSet<>();
        Set<Integer> currencyIds = new HashSet<>();
        result.getRecords().forEach(t -> {
            userIds.add(t.getUserId());
            currencyIds.add(t.getCurrencyId());
        });

        Map<Long, User> userMap = new HashMap<>();
        if (!userIds.isEmpty()) {
            userService.listByIds(userIds).forEach(u -> userMap.put(u.getId(), u));
        }

        Map<Integer, CurrencyType> currencyMap = new HashMap<>();
        if (!currencyIds.isEmpty()) {
            currencyTypeMapper.selectBatchIds(currencyIds).forEach(c -> currencyMap.put(c.getId(), c));
        }

        List<Map<String, Object>> records = new ArrayList<>();
        for (WalletTransaction t : result.getRecords()) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", t.getId());
            map.put("userId", t.getUserId());
            map.put("currencyId", t.getCurrencyId());
            map.put("transactionType", t.getTransactionType());
            map.put("amount", t.getAmount());
            map.put("balanceBefore", t.getBalanceBefore());
            map.put("balanceAfter", t.getBalanceAfter());
            map.put("source", t.getSource());
            map.put("remark", t.getRemark());
            map.put("createTime", t.getCreateTime());

            User user = userMap.get(t.getUserId());
            map.put("username", user != null ? user.getUsername() : "-");
            map.put("nickname", user != null ? user.getNickname() : "-");

            CurrencyType ct = currencyMap.get(t.getCurrencyId());
            map.put("currencyName", ct != null ? ct.getName() : "-");
            map.put("currencyIcon", ct != null ? ct.getIcon() : "💰");

            records.add(map);
        }

        PageResult<Map<String, Object>> pageResult = new PageResult<>();
        pageResult.setRecords(records);
        pageResult.setTotal(result.getTotal());
        pageResult.setCurrent((long) dto.getPage());
        pageResult.setSize((long) dto.getPageSize());
        pageResult.setPages(result.getPages());
        return pageResult;
    }

    /**
     * 管理员调整钱包余额
     * 采用原子 SQL 更新余额，避免并发下余额被覆盖
     * @param dto 调整参数
     */
    @Transactional(rollbackFor = Exception.class)
    public void adjustWalletBalance(WalletAdjustDto dto) {
        if (dto.getAmount().compareTo(BigDecimal.ZERO) == 0) {
            throw new BusinessException("调整金额不能为0");
        }

        UserWallet wallet = userWalletMapper.selectOne(
                new LambdaQueryWrapper<UserWallet>()
                        .eq(UserWallet::getUserId, dto.getUserId())
                        .eq(UserWallet::getCurrencyId, dto.getCurrencyId())
        );

        if (wallet == null) {
            if (dto.getAmount().compareTo(BigDecimal.ZERO) > 0) {
                wallet = UserWallet.builder()
                        .userId(dto.getUserId())
                        .currencyId(dto.getCurrencyId())
                        .balance(BigDecimal.ZERO)
                        .frozenAmount(BigDecimal.ZERO)
                        .totalIncome(BigDecimal.ZERO)
                        .totalExpense(BigDecimal.ZERO)
                        .build();
                userWalletMapper.insert(wallet);
                wallet.setBalance(BigDecimal.ZERO);
            } else {
                throw new BusinessException("用户钱包不存在，无法扣减");
            }
        }

        BigDecimal balanceBefore = wallet.getBalance();

        // affected=0 表示更新失败（余额不足或钱包不存在）。
        int affected = userWalletMapper.adjustBalanceAtomic(
                dto.getUserId(),
                dto.getCurrencyId(),
                dto.getAmount()
        );

        if (affected == 0) {
            throw new BusinessException("余额不足或钱包不存在，当前余额: " + balanceBefore);
        }

        BigDecimal balanceAfter = balanceBefore.add(dto.getAmount());

        // 每次调整都记录流水，保证可审计。
        WalletTransaction tx = WalletTransaction.builder()
                .userId(dto.getUserId())
                .currencyId(dto.getCurrencyId())
                .transactionType(dto.getAmount().compareTo(BigDecimal.ZERO) > 0
                        ? AdminConstants.TRANSACTION_TYPE_INCOME
                        : AdminConstants.TRANSACTION_TYPE_EXPENSE)
                .amount(dto.getAmount().abs())
                .balanceBefore(balanceBefore)
                .balanceAfter(balanceAfter)
                .source(AdminConstants.WALLET_SOURCE_ADMIN_ADJUST)
                .remark(dto.getRemark() != null ? dto.getRemark() : "管理员调整")
                .build();
        walletTransactionMapper.insert(tx);

        log.info("管理员调整钱包余额: userId={}, currencyId={}, amount={}, before={}, after={}",
                dto.getUserId(), dto.getCurrencyId(), dto.getAmount(), balanceBefore, balanceAfter);
    }

    /**
     * 创建币种；若币种启用则同步为所有用户初始化钱包
     * @param currencyType 币种信息
     */
    @Transactional(rollbackFor = Exception.class)
    public void createCurrencyType(CurrencyType currencyType) {
        CurrencyType existing = currencyTypeMapper.selectOne(
                new LambdaQueryWrapper<CurrencyType>().eq(CurrencyType::getCode, currencyType.getCode())
        );
        if (existing != null) {
            throw new BusinessException("货币代码已存在");
        }

        if (currencyType.getIsActive() == null) {
            currencyType.setIsActive(true);
        }
        currencyTypeMapper.insert(currencyType);

        if (Boolean.TRUE.equals(currencyType.getIsActive())) {
            List<User> allUsers = userService.list();
            BigDecimal initAmount = currencyType.getInitialAmount() != null
                    ? currencyType.getInitialAmount() : BigDecimal.ZERO;
            for (User u : allUsers) {
                UserWallet w = UserWallet.builder()
                        .userId(u.getId())
                        .currencyId(currencyType.getId())
                        .balance(initAmount)
                        .frozenAmount(BigDecimal.ZERO)
                        .totalIncome(initAmount)
                        .totalExpense(BigDecimal.ZERO)
                        .build();
                userWalletMapper.insert(w);
            }
        }
    }

    /**
     * 更新币种信息，并校验 code 唯一性
     * @param id 币种ID
     * @param currencyType 币种信息
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateCurrencyType(Integer id, CurrencyType currencyType) {
        CurrencyType existing = currencyTypeMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException("货币类型不存在");
        }

        if (currencyType.getCode() != null) {
            CurrencyType dup = currencyTypeMapper.selectOne(
                    new LambdaQueryWrapper<CurrencyType>()
                            .eq(CurrencyType::getCode, currencyType.getCode())
                            .ne(CurrencyType::getId, id)
            );
            if (dup != null) {
                throw new BusinessException("货币代码已存在");
            }
        }

        currencyType.setId(id);
        currencyTypeMapper.updateById(currencyType);
    }

    /**
     * 删除币种；存在关联钱包时禁止删除
     * @param id 币种ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteCurrencyType(Integer id) {
        Long walletCount = userWalletMapper.selectCount(
                new LambdaQueryWrapper<UserWallet>().eq(UserWallet::getCurrencyId, id)
        );
        if (walletCount > 0) {
            throw new BusinessException("该货币类型下还有 " + walletCount + " 个钱包，无法删除");
        }
        currencyTypeMapper.deleteById(id);
    }

    /**
     * 为所有用户补齐缺失的启用币种钱包
     * @return 初始化结果
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> initAllUserWallets() {
        List<CurrencyType> activeCurrencies = currencyTypeMapper.selectList(
                new LambdaQueryWrapper<CurrencyType>().eq(CurrencyType::getIsActive, true)
        );
        List<User> allUsers = userService.list();
        int created = 0;

        for (User u : allUsers) {
            List<UserWallet> existingWallets = userWalletMapper.selectList(
                    new LambdaQueryWrapper<UserWallet>().eq(UserWallet::getUserId, u.getId())
            );
            Set<Integer> existingCurrencyIds = existingWallets.stream()
                    .map(UserWallet::getCurrencyId)
                    .collect(Collectors.toSet());

            for (CurrencyType ct : activeCurrencies) {
                if (!existingCurrencyIds.contains(ct.getId())) {
                    BigDecimal initAmount = ct.getInitialAmount() != null
                            ? ct.getInitialAmount() : BigDecimal.ZERO;
                    UserWallet w = UserWallet.builder()
                            .userId(u.getId())
                            .currencyId(ct.getId())
                            .balance(initAmount)
                            .frozenAmount(BigDecimal.ZERO)
                            .totalIncome(initAmount)
                            .totalExpense(BigDecimal.ZERO)
                            .build();
                    userWalletMapper.insert(w);
                    created++;
                }
            }
        }

        Map<String, Object> result = new HashMap<>();
        result.put("created", created);
        return result;
    }

    /**
     * 获取钱包统计信息（钱包数/交易数/启用币种数）
     * @return 统计信息
     */
    public Map<String, Object> getWalletStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("walletCount", userWalletMapper.selectCount(null));
        stats.put("transactionCount", walletTransactionMapper.selectCount(null));
        stats.put("currencyCount", currencyTypeMapper.selectCount(
                new LambdaQueryWrapper<CurrencyType>().eq(CurrencyType::getIsActive, true)
        ));
        return stats;
    }
}
