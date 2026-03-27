package com.xiao.yu.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiao.yu.admin.constant.AdminConstants;
import com.xiao.yu.admin.dto.request.UserExperienceAdjustDto;
import com.xiao.yu.admin.dto.request.UserLevelAdjustDto;
import com.xiao.yu.admin.dto.request.UserManageDto;
import com.xiao.yu.admin.dto.request.UserQueryDto;
import com.xiao.yu.admin.dto.response.UserExperienceAdjustVO;
import com.xiao.yu.admin.dto.response.UserLevelAdjustVO;
import com.xiao.yu.common.exception.BusinessException;
import com.xiao.yu.common.result.PageResult;
import com.xiao.yu.framework.web.PageUtils;
import com.xiao.yu.user.entity.CurrencyType;
import com.xiao.yu.user.entity.Role;
import com.xiao.yu.user.entity.ThirdPartyAccount;
import com.xiao.yu.user.entity.User;
import com.xiao.yu.user.entity.UserCheckInStats;
import com.xiao.yu.user.entity.UserLevel;
import com.xiao.yu.user.entity.UserLevelLog;
import com.xiao.yu.user.entity.UserRole;
import com.xiao.yu.user.entity.UserWallet;
import com.xiao.yu.user.mapper.CurrencyTypeMapper;
import com.xiao.yu.user.mapper.RoleMapper;
import com.xiao.yu.user.mapper.ThirdPartyAccountMapper;
import com.xiao.yu.user.mapper.UserCheckInStatsMapper;
import com.xiao.yu.user.mapper.UserMapper;
import com.xiao.yu.user.mapper.UserLevelLogMapper;
import com.xiao.yu.user.mapper.UserLevelMapper;
import com.xiao.yu.user.mapper.UserRoleMapper;
import com.xiao.yu.user.mapper.UserWalletMapper;
import com.xiao.yu.user.service.UserLevelService;
import com.xiao.yu.user.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 管理端用户服务
 * 处理用户分页、创建、更新、删除及用户初始化（角色/钱包）逻辑
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminUserService {

    private final UserService userService;
    private final RoleMapper roleMapper;
    private final UserRoleMapper userRoleMapper;
    private final CurrencyTypeMapper currencyTypeMapper;
    private final UserWalletMapper userWalletMapper;
    private final ThirdPartyAccountMapper thirdPartyAccountMapper;
    private final UserMapper userMapper;
    private final UserLevelMapper userLevelMapper;
    private final UserLevelLogMapper userLevelLogMapper;
    private final UserCheckInStatsMapper userCheckInStatsMapper;
    private final UserLevelService userLevelService;
    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    /**
     * 分页查询用户，并补充角色列表与密码脱敏
     * @param dto 查询参数
     * @return 用户分页结果
     */
    public PageResult<User> getUserList(UserQueryDto dto) {
        Page<User> pageParam = new Page<>(dto.getPage(), dto.getPageSize());
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();

        if (dto.getKeyword() != null && !dto.getKeyword().trim().isEmpty()) {
            wrapper.like(User::getUsername, dto.getKeyword())
                    .or()
                    .like(User::getNickname, dto.getKeyword());
        }
        wrapper.orderByDesc(User::getCreateTime);

        Page<User> result = userService.page(pageParam, wrapper);

        // 批量查询角色，避免逐条查询造成 N+1 问题。
        List<Long> userIds = result.getRecords().stream()
                .map(User::getId)
                .toList();
        Map<Long, List<String>> rolesMap = userService.batchGetUserRoles(userIds);
        result.getRecords().forEach(u -> {
            // 管理端列表返回时不透出密码字段。
            u.setPassword(null);
            u.setRoles(rolesMap.getOrDefault(u.getId(), Collections.emptyList()));
        });
        enrichUserLevelRequirements(result.getRecords());

        return PageUtils.toPageResult(result);
    }

    /**
     * 删除用户
     * @param id 用户ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteUser(Long id) {
        // 先删除关联的第三方账户记录，避免外键约束冲突
        thirdPartyAccountMapper.delete(
            new LambdaQueryWrapper<ThirdPartyAccount>().eq(ThirdPartyAccount::getUserId, id)
        );
        
        boolean success = userService.removeById(id);
        if (!success) {
            throw new BusinessException("删除失败，用户不存在");
        }
    }

    /**
     * 创建用户，并执行默认角色分配与钱包初始化
     * @param dto 用户信息
     */
    @Transactional(rollbackFor = Exception.class)
    public void createUser(UserManageDto dto) {
        if (userService.getByUsername(dto.getUsername().trim()) != null) {
            throw new BusinessException("用户名已存在");
        }

        User user = new User();
        user.setUsername(dto.getUsername().trim());
        user.setNickname(StringUtils.hasText(dto.getNickname())
                ? dto.getNickname().trim()
                : dto.getUsername().trim());
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setExperience(0);
        user.setLevel(1);

        // 随机分配头像主题色，避免新用户默认头像过于单一。
        user.setAvatarColor(AdminConstants.AVATAR_COLORS[
                (int) (Math.random() * AdminConstants.AVATAR_COLORS.length)]);

        userService.save(user);

        String roleCode = StringUtils.hasText(dto.getRoleCode())
                ? dto.getRoleCode()
                : AdminConstants.DEFAULT_ROLE_CODE;
        assignRole(user.getId(), roleCode);

        initializeUserWallets(user.getId());
    }

    /**
     * 更新用户资料；当传入 roleCode 时会覆盖旧角色
     * @param id 用户ID
     * @param dto 用户信息
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateUser(Long id, UserManageDto dto) {
        User user = userService.getById(id);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }

        if (StringUtils.hasText(dto.getNickname())) {
            user.setNickname(dto.getNickname().trim());
        }
        if (StringUtils.hasText(dto.getPassword())) {
            user.setPassword(passwordEncoder.encode(dto.getPassword()));
        }

        userService.updateById(user);

        if (StringUtils.hasText(dto.getRoleCode())) {
            userRoleMapper.delete(new LambdaQueryWrapper<UserRole>().eq(UserRole::getUserId, id));
            assignRole(id, dto.getRoleCode());
        }
    }

    /**
     * 调整指定用户经验，并自动同步等级
     * @param id 用户ID
     * @param dto 经验调整信息
     * @return 调整结果
     */
    @Transactional(rollbackFor = Exception.class)
    public UserExperienceAdjustVO adjustUserExperience(Long id, UserExperienceAdjustDto dto) {
        User before = userService.getById(id);
        if (before == null) {
            throw new BusinessException("用户不存在");
        }

        String type = StringUtils.hasText(dto.getType()) ? dto.getType().trim().toUpperCase() : "ADD";
        boolean deduct = "DEDUCT".equals(type);
        int changeAmount = dto.getAmount();
        int oldExperience = before.getExperience() != null ? before.getExperience() : 0;
        int oldLevel = before.getLevel() != null ? before.getLevel() : 1;

        if (deduct && oldExperience <= 0) {
            throw new BusinessException("当前经验为 0，无法继续扣除");
        }
        if (deduct && changeAmount > oldExperience) {
            throw new BusinessException("扣除经验不能超过当前经验值");
        }

        int affected = deduct
                ? userMapper.deductExperienceAtomic(id, changeAmount)
                : userMapper.addExperienceAtomic(id, changeAmount);
        if (affected <= 0) {
            throw new BusinessException(deduct
                    ? "扣除经验失败，用户经验可能已变化，请刷新后重试"
                    : "增加经验失败，请稍后重试");
        }

        if (deduct) {
            userLevelService.syncUserLevel(id);
        } else {
            userLevelService.checkAndUpgradeLevel(id);
        }

        User after = userService.getById(id);
        if (after == null) {
            throw new BusinessException("用户不存在");
        }

        int newExperience = after.getExperience() != null
                ? after.getExperience()
                : (deduct ? oldExperience - changeAmount : oldExperience + changeAmount);
        int newLevel = after.getLevel() != null ? after.getLevel() : oldLevel;
        boolean upgraded = newLevel > oldLevel;
        boolean downgraded = newLevel < oldLevel;
        String remark = StringUtils.hasText(dto.getRemark())
                ? dto.getRemark().trim()
                : (deduct ? "管理员扣除经验" : "管理员增加经验");

        log.info("管理员调整经验: userId={}, username={}, type={}, changeAmount={}, oldExperience={}, newExperience={}, oldLevel={}, newLevel={}, upgraded={}, downgraded={}, remark={}",
                id, after.getUsername(), type, changeAmount, oldExperience, newExperience, oldLevel, newLevel, upgraded, downgraded, remark);

        UserExperienceAdjustVO vo = new UserExperienceAdjustVO();
        vo.setUserId(after.getId());
        vo.setUsername(after.getUsername());
        vo.setNickname(after.getNickname());
        vo.setType(type);
        vo.setChangeAmount(changeAmount);
        vo.setOldExperience(oldExperience);
        vo.setNewExperience(newExperience);
        vo.setOldLevel(oldLevel);
        vo.setNewLevel(newLevel);
        vo.setUpgraded(upgraded);
        vo.setDowngraded(downgraded);
        return vo;
    }

    /**
     * 管理员直接调整用户等级
     * @param id 用户ID
     * @param dto 等级调整信息
     * @return 调整结果
     */
    @Transactional(rollbackFor = Exception.class)
    public UserLevelAdjustVO adjustUserLevel(Long id, UserLevelAdjustDto dto) {
        User user = userService.getById(id);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }

        UserLevel targetLevel = userLevelMapper.selectOne(new LambdaQueryWrapper<UserLevel>()
                .eq(UserLevel::getLevel, dto.getTargetLevel())
                .eq(UserLevel::getIsActive, true)
                .last("LIMIT 1"));
        if (targetLevel == null) {
            throw new BusinessException("目标等级不存在或未启用");
        }

        int oldLevel = user.getLevel() != null ? user.getLevel() : 1;
        int currentExperience = user.getExperience() != null ? user.getExperience() : 0;
        String oldLevelName = getLevelName(oldLevel);
        String newLevelName = StringUtils.hasText(targetLevel.getName()) ? targetLevel.getName() : "Lv." + targetLevel.getLevel();

        if (Objects.equals(oldLevel, targetLevel.getLevel())) {
            UserLevelAdjustVO vo = new UserLevelAdjustVO();
            vo.setUserId(user.getId());
            vo.setUsername(user.getUsername());
            vo.setNickname(user.getNickname());
            vo.setOldLevel(oldLevel);
            vo.setNewLevel(oldLevel);
            vo.setOldLevelName(oldLevelName);
            vo.setNewLevelName(newLevelName);
            vo.setCurrentExperience(currentExperience);
            return vo;
        }

        user.setLevel(targetLevel.getLevel());
        user.setTitle(extractRewardTitle(targetLevel));
        userService.updateById(user);

        String remark = StringUtils.hasText(dto.getRemark()) ? dto.getRemark().trim() : "管理员直接调整等级";
        UserLevelLog levelLog = UserLevelLog.builder()
                .userId(user.getId())
                .oldLevel(oldLevel)
                .newLevel(targetLevel.getLevel())
                .reason(remark)
                .pointsAtUpgrade(currentExperience)
                .build();
        userLevelLogMapper.insert(levelLog);

        log.info("管理员直接调整等级: userId={}, username={}, oldLevel={}, newLevel={}, currentExperience={}, remark={}",
                user.getId(), user.getUsername(), oldLevel, targetLevel.getLevel(), currentExperience, remark);

        UserLevelAdjustVO vo = new UserLevelAdjustVO();
        vo.setUserId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setNickname(user.getNickname());
        vo.setOldLevel(oldLevel);
        vo.setNewLevel(targetLevel.getLevel());
        vo.setOldLevelName(oldLevelName);
        vo.setNewLevelName(newLevelName);
        vo.setCurrentExperience(currentExperience);
        return vo;
    }

    /**
     * 按角色编码给用户绑定角色
     * @param userId 用户ID
     * @param roleCode 角色编码
     */
    private void assignRole(Long userId, String roleCode) {
        Role role = roleMapper.selectOne(new LambdaQueryWrapper<Role>().eq(Role::getCode, roleCode));
        if (role != null) {
            UserRole ur = new UserRole();
            ur.setUserId(userId);
            ur.setRoleId(role.getId());
            userRoleMapper.insert(ur);
        }
    }

    /**
     * 为用户初始化当前启用币种的钱包
     * @param userId 用户ID
     */
    private void initializeUserWallets(Long userId) {
        List<CurrencyType> activeCurrencies = currencyTypeMapper.selectList(
                new LambdaQueryWrapper<CurrencyType>().eq(CurrencyType::getIsActive, true)
        );
        for (CurrencyType ct : activeCurrencies) {
            UserWallet w = UserWallet.builder()
                    .userId(userId)
                    .currencyId(ct.getId())
                    .balance(ct.getInitialAmount() != null ? ct.getInitialAmount() : BigDecimal.ZERO)
                    .frozenAmount(BigDecimal.ZERO)
                    .totalIncome(ct.getInitialAmount() != null ? ct.getInitialAmount() : BigDecimal.ZERO)
                    .totalExpense(BigDecimal.ZERO)
                    .build();
            userWalletMapper.insert(w);
        }
    }

    private void enrichUserLevelRequirements(List<User> users) {
        if (users == null || users.isEmpty()) {
            return;
        }

        List<Long> userIds = users.stream().map(User::getId).toList();
        List<UserLevel> activeLevels = userLevelMapper.selectList(
                new LambdaQueryWrapper<UserLevel>()
                        .eq(UserLevel::getIsActive, true)
                        .orderByAsc(UserLevel::getLevel)
        );
        Map<Long, Integer> checkInDaysMap = batchGetCheckInDays(userIds);
        Map<Long, Integer> articleCountMap = batchCountByUserIds(
                "SELECT author_id AS user_id, COUNT(*) AS cnt FROM tb_article WHERE status = 1 AND author_id IN (%s) GROUP BY author_id",
                userIds
        );
        Map<Long, Integer> commentCountMap = batchCountByUserIds(
                "SELECT user_id, COUNT(*) AS cnt FROM tb_article_comment WHERE user_id IN (%s) GROUP BY user_id",
                userIds
        );

        for (User user : users) {
            int checkInDays = checkInDaysMap.getOrDefault(user.getId(), 0);
            int articleCount = articleCountMap.getOrDefault(user.getId(), 0);
            int commentCount = commentCountMap.getOrDefault(user.getId(), 0);

            user.setCurrentCheckInDays(checkInDays);
            user.setCurrentArticleCount(articleCount);
            user.setCurrentCommentCount(commentCount);

            populateLevelRequirementInfo(user, activeLevels, checkInDays, articleCount, commentCount);
        }
    }

    private void populateLevelRequirementInfo(User user, List<UserLevel> activeLevels,
                                              int checkInDays, int articleCount, int commentCount) {
        if (activeLevels == null || activeLevels.isEmpty()) {
            user.setMaxLevel(true);
            user.setCanUpgrade(false);
            user.setMissingUpgradeConditions(Collections.emptyList());
            user.setLevelRequirementSummary("未配置启用中的等级体系");
            return;
        }

        int currentLevel = user.getLevel() != null ? user.getLevel() : 1;
        int currentExperience = user.getExperience() != null ? user.getExperience() : 0;
        UserLevel nextLevel = activeLevels.stream()
                .filter(level -> level.getLevel() != null && level.getLevel() > currentLevel)
                .min(Comparator.comparing(UserLevel::getLevel))
                .orElse(null);

        if (nextLevel == null) {
            user.setMaxLevel(true);
            user.setCanUpgrade(false);
            user.setMissingUpgradeConditions(Collections.emptyList());
            user.setLevelRequirementSummary("已满级");
            return;
        }

        List<String> missing = collectMissingConditions(nextLevel, currentExperience, checkInDays, articleCount, commentCount);
        user.setMaxLevel(false);
        user.setNextLevel(nextLevel.getLevel());
        user.setNextLevelName(nextLevel.getName());
        user.setCanUpgrade(missing.isEmpty());
        user.setMissingUpgradeConditions(missing);
        if (missing.isEmpty()) {
            user.setLevelRequirementSummary("已满足 Lv." + nextLevel.getLevel() + " 升级条件");
        } else {
            user.setLevelRequirementSummary("还差：" + String.join("、", missing));
        }
    }

    private List<String> collectMissingConditions(UserLevel targetLevel, int currentExperience,
                                                  int checkInDays, int articleCount, int commentCount) {
        List<String> missing = new ArrayList<>();
        int needPoints = targetLevel.getMinPoints() != null ? targetLevel.getMinPoints() : 0;
        int needCheckInDays = targetLevel.getMinCheckInDays() != null ? targetLevel.getMinCheckInDays() : 0;
        int needArticles = targetLevel.getMinArticles() != null ? targetLevel.getMinArticles() : 0;
        int needComments = targetLevel.getMinComments() != null ? targetLevel.getMinComments() : 0;

        if (currentExperience < needPoints) {
            missing.add("经验 " + currentExperience + "/" + needPoints);
        }
        if (checkInDays < needCheckInDays) {
            missing.add("签到 " + checkInDays + "/" + needCheckInDays + " 天");
        }
        if (articleCount < needArticles) {
            missing.add("文章 " + articleCount + "/" + needArticles + " 篇");
        }
        if (commentCount < needComments) {
            missing.add("评论 " + commentCount + "/" + needComments + " 条");
        }
        return missing;
    }

    private Map<Long, Integer> batchGetCheckInDays(List<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Collections.emptyMap();
        }
        List<UserCheckInStats> statsList = userCheckInStatsMapper.selectList(
                new LambdaQueryWrapper<UserCheckInStats>().in(UserCheckInStats::getUserId, userIds)
        );
        Map<Long, Integer> result = new HashMap<>();
        for (UserCheckInStats stats : statsList) {
            result.put(stats.getUserId(), stats.getTotalDays() != null ? stats.getTotalDays() : 0);
        }
        return result;
    }

    private Map<Long, Integer> batchCountByUserIds(String sqlTemplate, List<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Collections.emptyMap();
        }

        String placeholders = userIds.stream().map(id -> "?").collect(Collectors.joining(","));
        String sql = String.format(sqlTemplate, placeholders);
        Map<Long, Integer> result = new HashMap<>();
        jdbcTemplate.query(sql, rs -> {
            result.put(rs.getLong("user_id"), rs.getInt("cnt"));
        }, userIds.toArray());
        return result;
    }

    private String getLevelName(Integer levelValue) {
        UserLevel level = userLevelMapper.selectOne(new LambdaQueryWrapper<UserLevel>()
                .eq(UserLevel::getLevel, levelValue)
                .last("LIMIT 1"));
        if (level != null && StringUtils.hasText(level.getName())) {
            return level.getName();
        }
        return "Lv." + levelValue;
    }

    private String extractRewardTitle(UserLevel level) {
        if (level == null || !StringUtils.hasText(level.getRewards())) {
            return null;
        }
        try {
            JsonNode rewardsNode = objectMapper.readTree(level.getRewards());
            JsonNode titleNode = rewardsNode.get("title");
            if (titleNode == null || titleNode.isNull()) {
                return null;
            }
            String title = titleNode.asText();
            return StringUtils.hasText(title) ? title.trim() : null;
        } catch (Exception e) {
            log.warn("解析等级奖励 title 失败: level={}, rewards={}", level.getLevel(), level.getRewards(), e);
            return null;
        }
    }
}
