package com.xiao.yu.user.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

/**
 * 签到信息VO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CheckInVO {
    private Boolean hasCheckedInToday;
    private Integer totalDays;
    private Integer consecutiveDays;
    private Integer maxConsecutiveDays;
    private List<WeekCheckInRecord> weekRecords;
    private String currentLevel;
    private String nextLevel;
    private Integer daysToNextLevel;
    private Integer todayRewardPoints;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class WeekCheckInRecord {
        private LocalDate date;
        private Integer dayOfWeek;
        private Boolean checked;
        private Boolean isToday;
    }
}
