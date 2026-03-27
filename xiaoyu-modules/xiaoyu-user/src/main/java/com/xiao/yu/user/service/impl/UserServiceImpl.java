package com.xiao.yu.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xiao.yu.common.enums.ErrorCode;
import com.xiao.yu.common.exception.BusinessException;
import com.xiao.yu.common.utils.InputValidator;
import com.xiao.yu.common.utils.SafeUrlUtils;
import com.xiao.yu.user.entity.User;
import com.xiao.yu.user.entity.UserFollow;
import com.xiao.yu.user.entity.CurrencyType;
import com.xiao.yu.user.entity.UserWallet;
import com.xiao.yu.user.entity.Role;
import com.xiao.yu.user.entity.UserRole;
import com.xiao.yu.user.dto.RegisterDto;
import com.xiao.yu.user.mapper.UserMapper;
import com.xiao.yu.user.mapper.UserFollowMapper;
import com.xiao.yu.user.mapper.CurrencyTypeMapper;
import com.xiao.yu.user.mapper.UserWalletMapper;
import com.xiao.yu.user.mapper.RoleMapper;
import com.xiao.yu.user.mapper.UserRoleMapper;
import com.xiao.yu.user.service.UserLevelPrivilegeService;
import com.xiao.yu.user.service.UserService;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.annotation.Lazy;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    @Lazy
    private final PasswordEncoder passwordEncoder;

    private final JdbcTemplate jdbcTemplate;
    private final UserFollowMapper userFollowMapper;
    private final RoleMapper roleMapper;
    private final UserRoleMapper userRoleMapper;
    private final CurrencyTypeMapper currencyTypeMapper;
    private final UserWalletMapper userWalletMapper;
    private final UserLevelPrivilegeService userLevelPrivilegeService;

    @Override
    public User getByUsername(String username) {
        return baseMapper.selectOne(new QueryWrapper<User>().eq("username", username));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean register(RegisterDto dto) {
        InputValidator.validateUsername(dto.getUsername());
        InputValidator.validateNickname(dto.getNickname());
        InputValidator.validatePassword(dto.getPassword());
        
        if (getByUsername(dto.getUsername()) != null) {
            return false;
        }

        User user = new User();
        user.setUsername(dto.getUsername());
        user.setNickname(dto.getNickname());
        user.setPassword(passwordEncoder.encode(dto.getPassword()));

        String[] colors = {"bg-blue-500", "bg-green-500", "bg-purple-500", "bg-indigo-500", "bg-pink-500", "bg-yellow-500", "bg-red-500"};
        user.setAvatarColor(colors[(int) (Math.random() * colors.length)]);

        boolean saved = save(user);
        
        if (saved) {
            QueryWrapper<Role> roleWrapper = new QueryWrapper<>();
            roleWrapper.eq("code", "ROLE_USER");
            Role userRole = roleMapper.selectOne(roleWrapper);
            
            if (userRole != null) {
                UserRole userRoleRelation = new UserRole();
                userRoleRelation.setUserId(user.getId());
                userRoleRelation.setRoleId(userRole.getId());
                userRoleMapper.insert(userRoleRelation);
            }

            List<CurrencyType> activeCurrencies = currencyTypeMapper.selectList(
                    new LambdaQueryWrapper<CurrencyType>().eq(CurrencyType::getIsActive, true)
            );
            for (CurrencyType ct : activeCurrencies) {
                UserWallet wallet = new UserWallet();
                wallet.setUserId(user.getId());
                wallet.setCurrencyId(ct.getId());
                wallet.setBalance(ct.getInitialAmount() != null ? ct.getInitialAmount() : BigDecimal.ZERO);
                wallet.setFrozenAmount(BigDecimal.ZERO);
                wallet.setTotalIncome(ct.getInitialAmount() != null ? ct.getInitialAmount() : BigDecimal.ZERO);
                wallet.setTotalExpense(BigDecimal.ZERO);
                userWalletMapper.insert(wallet);
            }
        }
        
        return saved;
    }

    @Override
    @Cacheable(value = "userStats", key = "#userId")
    public Map<String, Object> getUserStats(Long userId) {
        Map<String, Object> stats = new HashMap<>();
        
        // 使用 JdbcTemplate 直接查询，避免跨模块 mapper 依赖
        Long messageCount = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM tb_message WHERE user_id = ?", Long.class, userId);
        Long likeCount = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM tb_message_like WHERE user_id = ?", Long.class, userId);
        Long commentCount = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM tb_comment WHERE user_id = ?", Long.class, userId);
        Long articleCount = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM tb_article WHERE author_id = ? AND status = 1", Long.class, userId);
        Long columnCount = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM tb_personal_column WHERE author_id = ?", Long.class, userId);
        Long followerCount = userFollowMapper.selectCount(
            new LambdaQueryWrapper<UserFollow>()
                .eq(UserFollow::getFollowingId, userId)
        );
        Long followingCount = userFollowMapper.selectCount(
            new LambdaQueryWrapper<UserFollow>()
                .eq(UserFollow::getFollowerId, userId)
        );
        
        stats.put("messageCount", messageCount);
        stats.put("likeCount", likeCount);
        stats.put("commentCount", commentCount);
        stats.put("articleCount", articleCount);
        stats.put("columnCount", columnCount);
        stats.put("followerCount", followerCount);
        stats.put("followingCount", followingCount);
        
        return stats;
    }

    @Override
    public boolean changePassword(Long userId, String oldPassword, String newPassword) {
        User user = getById(userId);
        if (user == null) return false;
        if (!passwordEncoder.matches(oldPassword, user.getPassword())) return false;
        user.setPassword(passwordEncoder.encode(newPassword));
        return updateById(user);
    }

    @Override
    public User updateProfile(Long userId, String nickname, String avatarColor, String signature, String avatarUrl) {
        User user = getById(userId);
        if (user == null) return null;
        if (nickname != null && !nickname.trim().isEmpty()) user.setNickname(nickname.trim());
        if (avatarColor != null && !avatarColor.trim().isEmpty()) user.setAvatarColor(avatarColor);
        if (signature != null) user.setSignature(signature.trim());
        if (avatarUrl != null) {
            String nextAvatarUrl = normalizeImageUrl(avatarUrl);
            String currentAvatarUrl = normalizeImageUrl(user.getAvatarUrl());
            boolean avatarChanged = (currentAvatarUrl == null && nextAvatarUrl != null)
                    || (currentAvatarUrl != null && !currentAvatarUrl.equals(nextAvatarUrl));

            if (avatarChanged && nextAvatarUrl != null) {
                userLevelPrivilegeService.ensureCanUploadImage(userId);
            }
            user.setAvatarUrl(nextAvatarUrl);
        }
        updateById(user);
        return user;
    }

    private String normalizeImageUrl(String url) {
        if (!SafeUrlUtils.isBlankOrSafeHttpOrRelativeUrl(url)) {
            throw new BusinessException(ErrorCode.SYS_PARAM_INVALID, "头像地址不合法");
        }
        return SafeUrlUtils.normalizeHttpOrRelativeUrl(url);
    }
    
    @Override
    @Cacheable(value = "userRoles", key = "#userId")
    public List<String> getUserRoles(Long userId) {
        return baseMapper.selectRoleCodesByUserId(userId);
    }

    @Override
    public Map<Long, List<String>> batchGetUserRoles(List<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) return Collections.emptyMap();
        List<Map<String, Object>> rows = baseMapper.selectBatchRoleCodes(userIds);
        Map<Long, List<String>> result = new HashMap<>();
        for (Map<String, Object> row : rows) {
            Long uid = ((Number) row.get("userId")).longValue();
            String roleCode = (String) row.get("roleCode");
            result.computeIfAbsent(uid, k -> new ArrayList<>()).add(roleCode);
        }
        return result;
    }
}
