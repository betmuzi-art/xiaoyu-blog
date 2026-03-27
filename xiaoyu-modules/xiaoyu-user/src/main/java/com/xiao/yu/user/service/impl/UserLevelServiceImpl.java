package com.xiao.yu.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiao.yu.common.enums.ErrorCode;
import com.xiao.yu.common.exception.BusinessException;
import com.xiao.yu.user.entity.*;
import com.xiao.yu.user.entity.User;
import com.xiao.yu.user.entity.UserCheckInStats;
import com.xiao.yu.user.entity.UserLevel;
import com.xiao.yu.user.entity.UserLevelLog;
import com.xiao.yu.user.mapper.UserMapper;
import com.xiao.yu.user.mapper.UserLevelMapper;
import com.xiao.yu.user.mapper.UserLevelLogMapper;
import com.xiao.yu.user.mapper.UserCheckInStatsMapper;
import com.xiao.yu.user.vo.LevelConfigVO;
import com.xiao.yu.user.vo.UserLevelVO;
import com.xiao.yu.user.service.UserLevelService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserLevelServiceImpl implements UserLevelService {

    private final UserMapper userMapper;
    private final UserLevelMapper levelMapper;
    private final UserLevelLogMapper levelLogMapper;
    private final UserCheckInStatsMapper checkInStatsMapper;
    private final JdbcTemplate jdbcTemplate;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public UserLevelVO getUserLevelInfo(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) throw new BusinessException(ErrorCode.USER_NOT_FOUND, "用户不存在");

        Integer currentLevel = user.getLevel() != null ? user.getLevel() : 1;
        Integer currentPoints = user.getExperience() != null ? user.getExperience() : 0;

        UserLevel currentLevelConfig = levelMapper.selectOne(
                new LambdaQueryWrapper<UserLevel>()
                        .eq(UserLevel::getLevel, currentLevel)
                        .eq(UserLevel::getIsActive, true));

        UserLevel nextLevelConfig = levelMapper.selectOne(
                new LambdaQueryWrapper<UserLevel>()
                        .eq(UserLevel::getLevel, currentLevel + 1)
                        .eq(UserLevel::getIsActive, true));

        UserLevelVO vo = new UserLevelVO();
        vo.setCurrentLevel(currentLevel);
        vo.setCurrentPoints(currentPoints);
        vo.setCurrentExperience(user.getExperience());

        if (currentLevelConfig != null) {
            vo.setCurrentLevelName(currentLevelConfig.getName());
            vo.setCurrentLevelIcon(currentLevelConfig.getIcon());
            vo.setCurrentLevelColor(currentLevelConfig.getColor());
            vo.setPrivileges(parseJson(currentLevelConfig.getPrivileges()));
        }

        if (nextLevelConfig != null) {
            vo.setNextLevel(nextLevelConfig.getLevel());
            vo.setNextLevelName(nextLevelConfig.getName());
            vo.setNextLevelPoints(nextLevelConfig.getMinPoints());
            int pointsNeeded = nextLevelConfig.getMinPoints() - currentPoints;
            vo.setPointsNeeded(Math.max(0, pointsNeeded));
            int currentLevelPoints = currentLevelConfig != null ? currentLevelConfig.getMinPoints() : 0;
            int levelPointsRange = nextLevelConfig.getMinPoints() - currentLevelPoints;
            int earnedPoints = currentPoints - currentLevelPoints;
            int progress = levelPointsRange > 0 ? (earnedPoints * 100 / levelPointsRange) : 0;
            vo.setProgressPercentage(Math.min(100, Math.max(0, progress)));
            vo.setIsMaxLevel(false);
        } else {
            vo.setIsMaxLevel(true);
            vo.setProgressPercentage(100);
        }

        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean checkAndUpgradeLevel(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) return false;

        Integer currentLevel = user.getLevel() != null ? user.getLevel() : 1;
        Integer currentPoints = user.getExperience() != null ? user.getExperience() : 0;
        int checkInDays = getUserCheckInDays(userId);
        int articleCount = getUserArticleCount(userId);
        int commentCount = getUserCommentCount(userId);

        UserLevel targetLevelConfig = findHighestEligibleLevel(currentPoints, checkInDays, articleCount, commentCount);
        if (targetLevelConfig == null || targetLevelConfig.getLevel() == null) return false;

        Integer targetLevel = targetLevelConfig.getLevel();
        if (targetLevel <= currentLevel) return false;

        applyLevelChange(user, currentLevel, currentPoints, targetLevelConfig, true);
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean syncUserLevel(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) return false;

        Integer currentLevel = user.getLevel() != null ? user.getLevel() : 1;
        Integer currentPoints = user.getExperience() != null ? user.getExperience() : 0;

        int checkInDays = getUserCheckInDays(userId);
        int articleCount = getUserArticleCount(userId);
        int commentCount = getUserCommentCount(userId);

        UserLevel targetLevelConfig = findHighestEligibleLevel(currentPoints, checkInDays, articleCount, commentCount);
        if (targetLevelConfig == null || targetLevelConfig.getLevel() == null) return false;

        Integer targetLevel = targetLevelConfig.getLevel();
        if (targetLevel.equals(currentLevel)) return false;

        applyLevelChange(user, currentLevel, currentPoints, targetLevelConfig, targetLevel > currentLevel);
        return true;
    }

    @Override
    public List<LevelConfigVO> getAllLevelConfigs() {
        List<UserLevel> levels = levelMapper.selectList(
                new LambdaQueryWrapper<UserLevel>().eq(UserLevel::getIsActive, true).orderByAsc(UserLevel::getLevel));
        return levels.stream().map(this::convertToVO).collect(Collectors.toList());
    }

    @Override
    public LevelConfigVO getLevelConfig(Integer level) {
        UserLevel levelConfig = levelMapper.selectOne(
                new LambdaQueryWrapper<UserLevel>().eq(UserLevel::getLevel, level).eq(UserLevel::getIsActive, true));
        return levelConfig != null ? convertToVO(levelConfig) : null;
    }

    private int getUserCheckInDays(Long userId) {
        UserCheckInStats checkInStats = checkInStatsMapper.selectOne(
                new LambdaQueryWrapper<UserCheckInStats>().eq(UserCheckInStats::getUserId, userId));
        return checkInStats != null ? checkInStats.getTotalDays() : 0;
    }

    private int getUserArticleCount(Long userId) {
        Long articleCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM tb_article WHERE author_id = ? AND status = 1", Long.class, userId);
        return articleCount != null ? articleCount.intValue() : 0;
    }

    private int getUserCommentCount(Long userId) {
        Long commentCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM tb_article_comment WHERE user_id = ?", Long.class, userId);
        return commentCount != null ? commentCount.intValue() : 0;
    }

    private UserLevel findHighestEligibleLevel(int currentPoints, int checkInDays, int articleCount, int commentCount) {
        List<UserLevel> eligibleLevels = levelMapper.selectList(
                new LambdaQueryWrapper<UserLevel>()
                        .eq(UserLevel::getIsActive, true)
                        .le(UserLevel::getMinPoints, currentPoints)
                        .le(UserLevel::getMinCheckInDays, checkInDays)
                        .le(UserLevel::getMinArticles, articleCount)
                        .le(UserLevel::getMinComments, commentCount)
                        .orderByDesc(UserLevel::getLevel));

        if (!eligibleLevels.isEmpty()) {
            return eligibleLevels.get(0);
        }

        List<UserLevel> fallbackLevels = levelMapper.selectList(
                new LambdaQueryWrapper<UserLevel>()
                        .eq(UserLevel::getIsActive, true)
                        .orderByAsc(UserLevel::getLevel));
        return fallbackLevels.isEmpty() ? null : fallbackLevels.get(0);
    }

    private void applyLevelChange(User user, int oldLevel, int currentPoints, UserLevel targetLevelConfig, boolean grantRewards) {
        Integer newLevel = targetLevelConfig.getLevel();
        String rewardTitle = extractRewardTitle(targetLevelConfig);
        boolean hasRewardTitle = rewardTitle != null && !rewardTitle.isEmpty() && !"null".equalsIgnoreCase(rewardTitle);

        user.setLevel(newLevel);
        if (hasRewardTitle) {
            user.setTitle(rewardTitle);
        } else if (newLevel < oldLevel) {
            user.setTitle(null);
        }
        userMapper.updateById(user);

        int rewardPoints = grantRewards ? extractRewardPoints(targetLevelConfig) : 0;
        if (rewardPoints > 0) {
            userMapper.addExperienceAtomic(user.getId(), rewardPoints);
        }

        String reason = (newLevel > oldLevel ? "升级到 " : "调整到 ") + targetLevelConfig.getName();
        UserLevelLog levelLog = UserLevelLog.builder()
                .userId(user.getId())
                .oldLevel(oldLevel)
                .newLevel(newLevel)
                .reason(reason)
                .pointsAtUpgrade(currentPoints)
                .build();
        levelLogMapper.insert(levelLog);

        log.info("用户等级变更成功: userId={}, oldLevel={}, newLevel={}, rewardPoints={}, grantRewards={}",
                user.getId(), oldLevel, newLevel, rewardPoints, grantRewards);
    }

    private int extractRewardPoints(UserLevel levelConfig) {
        Map<String, Object> rewards = parseJson(levelConfig.getRewards());
        return rewards != null && rewards.containsKey("points")
                ? ((Number) rewards.get("points")).intValue()
                : 0;
    }

    private String extractRewardTitle(UserLevel levelConfig) {
        Map<String, Object> rewards = parseJson(levelConfig.getRewards());
        Object rewardTitleRaw = rewards != null ? rewards.get("title") : null;
        return rewardTitleRaw == null ? null : String.valueOf(rewardTitleRaw).trim();
    }

    private LevelConfigVO convertToVO(UserLevel level) {
        return LevelConfigVO.builder()
                .level(level.getLevel()).name(level.getName()).icon(level.getIcon()).color(level.getColor())
                .minPoints(level.getMinPoints()).minCheckInDays(level.getMinCheckInDays())
                .minArticles(level.getMinArticles()).minComments(level.getMinComments())
                .privileges(parseJson(level.getPrivileges())).rewards(parseJson(level.getRewards()))
                .description(level.getDescription()).build();
    }

    private Map<String, Object> parseJson(String json) {
        if (json == null || json.isEmpty()) return null;
        try {
            return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            log.error("解析JSON失败: {}", json, e);
            return null;
        }
    }
}
