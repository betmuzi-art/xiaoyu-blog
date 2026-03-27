package com.xiao.yu.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiao.yu.common.enums.ErrorCode;
import com.xiao.yu.common.exception.BusinessException;
import com.xiao.yu.user.entity.CheckIn;
import com.xiao.yu.user.entity.User;
import com.xiao.yu.user.entity.UserCheckInStats;
import com.xiao.yu.user.mapper.CheckInMapper;
import com.xiao.yu.user.mapper.UserCheckInStatsMapper;
import com.xiao.yu.user.mapper.UserMapper;
import com.xiao.yu.user.vo.CheckInVO;
import com.xiao.yu.user.service.CheckInService;
import com.xiao.yu.user.service.UserLevelService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CheckInServiceImpl implements CheckInService {

    private final CheckInMapper checkInMapper;
    private final UserCheckInStatsMapper statsMapper;
    private final UserMapper userMapper;
    private final UserLevelService userLevelService;

    private static final int BASE_REWARD_POINTS = 5;
    private static final int CONSECUTIVE_BONUS = 10;

    /**
     * 用户签到
     *
     * 安全加固：
     * 1. 依赖数据库唯一索引 uk_user_date (user_id, check_in_date) 防止并发重复签到
     * 2. 捕获唯一索引冲突异常，返回友好提示
     * 3. 事务保证数据一致性
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public CheckInVO checkIn(Long userId) {
        LocalDate today = LocalDate.now();

        // 先检查是否已签到（快速失败）
        if (hasCheckedInToday(userId)) {
            throw new BusinessException(ErrorCode.SYS_PARAM_INVALID, "今天已经签到过了");
        }

        UserCheckInStats stats = statsMapper.selectOne(
                new LambdaQueryWrapper<UserCheckInStats>().eq(UserCheckInStats::getUserId, userId));

        int consecutiveDays = calculateConsecutiveDays(stats, today);
        int rewardPoints = calculateRewardPoints(consecutiveDays);

        CheckIn checkIn = CheckIn.builder()
                .userId(userId)
                .checkInDate(today)
                .rewardPoints(rewardPoints)
                .consecutiveDays(consecutiveDays)
                .build();

        try {
            // 依赖数据库唯一索引防止并发重复签到
            checkInMapper.insert(checkIn);
        } catch (org.springframework.dao.DuplicateKeyException e) {
            // 捕获唯一索引冲突异常
            log.warn("用户重复签到被拦截: userId={}, date={}", userId, today);
            throw new BusinessException(ErrorCode.SYS_PARAM_INVALID, "今天已经签到过了");
        }

        userLevelService.checkAndUpgradeLevel(userId);
        log.info("用户签到成功: userId={}, date={}, consecutiveDays={}, rewardPoints={}",
                userId, today, consecutiveDays, rewardPoints);
        return getCheckInInfo(userId);
    }

    @Override
    public CheckInVO getCheckInInfo(Long userId) {
        LocalDate today = LocalDate.now();
        UserCheckInStats stats = statsMapper.selectOne(
                new LambdaQueryWrapper<UserCheckInStats>().eq(UserCheckInStats::getUserId, userId));

        LocalDate weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate weekEnd = today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));

        List<CheckIn> weekCheckIns = checkInMapper.selectList(
                new LambdaQueryWrapper<CheckIn>().eq(CheckIn::getUserId, userId)
                        .between(CheckIn::getCheckInDate, weekStart, weekEnd));

        Set<LocalDate> checkedDates = weekCheckIns.stream().map(CheckIn::getCheckInDate).collect(Collectors.toSet());

        List<CheckInVO.WeekCheckInRecord> weekRecords = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            LocalDate date = weekStart.plusDays(i);
            weekRecords.add(CheckInVO.WeekCheckInRecord.builder()
                    .date(date).dayOfWeek(i + 1).checked(checkedDates.contains(date)).isToday(date.equals(today)).build());
        }

        User user = userMapper.selectById(userId);
        String currentLevel = calculateLevel(stats != null ? stats.getTotalDays() : 0);
        String nextLevel = calculateLevel((stats != null ? stats.getTotalDays() : 0) + 1);
        int daysToNextLevel = calculateDaysToNextLevel(stats != null ? stats.getTotalDays() : 0);

        return CheckInVO.builder()
                .hasCheckedInToday(checkedDates.contains(today))
                .totalDays(stats != null ? stats.getTotalDays() : 0)
                .consecutiveDays(stats != null ? stats.getConsecutiveDays() : 0)
                .maxConsecutiveDays(stats != null ? stats.getMaxConsecutiveDays() : 0)
                .weekRecords(weekRecords).currentLevel(currentLevel).nextLevel(nextLevel)
                .daysToNextLevel(daysToNextLevel).todayRewardPoints(BASE_REWARD_POINTS).build();
    }

    @Override
    public boolean hasCheckedInToday(Long userId) {
        LocalDate today = LocalDate.now();
        Long count = checkInMapper.selectCount(
                new LambdaQueryWrapper<CheckIn>().eq(CheckIn::getUserId, userId).eq(CheckIn::getCheckInDate, today));
        return count != null && count > 0;
    }

    private int calculateConsecutiveDays(UserCheckInStats stats, LocalDate today) {
        if (stats == null || stats.getLastCheckInDate() == null) return 1;
        long daysBetween = ChronoUnit.DAYS.between(stats.getLastCheckInDate(), today);
        return daysBetween == 1 ? stats.getConsecutiveDays() + 1 : 1;
    }

    private int calculateRewardPoints(int consecutiveDays) {
        int points = BASE_REWARD_POINTS;
        if (consecutiveDays % 7 == 0) points += CONSECUTIVE_BONUS;
        return points;
    }

    private String calculateLevel(int totalDays) {
        if (totalDays < 7) return "新手";
        if (totalDays < 30) return "初级";
        if (totalDays < 90) return "中级";
        if (totalDays < 180) return "高级";
        if (totalDays < 365) return "专家";
        return "大师";
    }

    private int calculateDaysToNextLevel(int totalDays) {
        if (totalDays < 7) return 7 - totalDays;
        if (totalDays < 30) return 30 - totalDays;
        if (totalDays < 90) return 90 - totalDays;
        if (totalDays < 180) return 180 - totalDays;
        if (totalDays < 365) return 365 - totalDays;
        return 0;
    }
}
