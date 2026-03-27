package com.xiao.yu.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiao.yu.content.entity.ArticleCategory;
import com.xiao.yu.content.mapper.ArticleMapper;
import com.xiao.yu.content.service.ArticleCategoryService;
import com.xiao.yu.content.service.ArticleService;
import com.xiao.yu.message.mapper.MessageMapper;
import com.xiao.yu.message.service.MessageService;
import com.xiao.yu.user.mapper.UserMapper;
import com.xiao.yu.user.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.File;
import java.lang.management.ManagementFactory;
import java.lang.management.OperatingSystemMXBean;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * 管理端仪表盘服务
 * 封装后台统计数据逻辑
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminDashboardService {

    private final UserService userService;
    private final ArticleService articleService;
    private final MessageService messageService;
    private final ArticleCategoryService articleCategoryService;
    private final UserMapper userMapper;
    private final ArticleMapper articleMapper;
    private final MessageMapper messageMapper;

    /**
     * 获取后台统计概览
     * @return 统计数据
     */
    public Map<String, Object> getStats() {
        Map<String, Object> stats = new HashMap<>();

        // 基础统计
        stats.put("userCount", userService.count());
        stats.put("articleCount", articleService.count());
        stats.put("messageCount", messageService.count());

        // 近7天每日新增趋势
        stats.put("trend", buildTrendData());

        // 文章分类分布
        stats.put("categoryDistribution", buildCategoryDistribution());

        // 系统资源信息
        stats.put("systemInfo", buildSystemInfo());

        return stats;
    }

    /**
     * 构建近7天每日新增数据
     * @return 趋势数据
     */
    private Map<String, Object> buildTrendData() {
        Map<String, Object> trend = new HashMap<>();
        List<String> dates = new ArrayList<>();
        List<Long> userCounts = new ArrayList<>();
        List<Long> articleCounts = new ArrayList<>();
        List<Long> messageCounts = new ArrayList<>();

        LocalDate today = LocalDate.now();
        LocalDate startDate = today.minusDays(6);
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("M/d");

        LocalDateTime rangeStart = startDate.atStartOfDay();
        LocalDateTime rangeEnd = today.atTime(LocalTime.MAX);

        // 3 条 GROUP BY SQL 替代 21 次循环查询
        Map<String, Long> userByDate = groupByDate(userMapper.countByDateRange(rangeStart, rangeEnd));
        Map<String, Long> articleByDate = groupByDate(articleMapper.countByDateRange(rangeStart, rangeEnd));
        Map<String, Long> messageByDate = groupByDate(messageMapper.countByDateRange(rangeStart, rangeEnd));

        for (int i = 6; i >= 0; i--) {
            LocalDate date = today.minusDays(i);
            String dateKey = date.toString(); // yyyy-MM-dd
            dates.add(date.format(fmt));
            userCounts.add(userByDate.getOrDefault(dateKey, 0L));
            articleCounts.add(articleByDate.getOrDefault(dateKey, 0L));
            messageCounts.add(messageByDate.getOrDefault(dateKey, 0L));
        }

        trend.put("dates", dates);
        trend.put("users", userCounts);
        trend.put("articles", articleCounts);
        trend.put("messages", messageCounts);
        return trend;
    }

    /**
     * 将 countByDateRange 查询结果转为 日期字符串 -> 数量 的 Map
     * @param rows 查询结果
     * @return 日期字符串 -> 数量 的 Map
     */
    private Map<String, Long> groupByDate(List<Map<String, Object>> rows) {
        Map<String, Long> map = new HashMap<>();
        if (rows != null) {
            for (Map<String, Object> row : rows) {
                String dt = row.get("dt").toString(); // DATE 类型转字符串 yyyy-MM-dd
                Long cnt = ((Number) row.get("cnt")).longValue();
                map.put(dt, cnt);
            }
        }
        return map;
    }

    /**
     * 构建文章分类分布数据
     * @return 分类分布数据
     */
    private List<Map<String, Object>> buildCategoryDistribution() {
        List<Map<String, Object>> result = new ArrayList<>();
        List<ArticleCategory> categories = articleCategoryService.list(
                new LambdaQueryWrapper<ArticleCategory>()
                        .eq(ArticleCategory::getIsEnabled, true)
                        .orderByDesc(ArticleCategory::getArticleCount)
        );

        for (ArticleCategory cat : categories) {
            int count = cat.getArticleCount() != null ? cat.getArticleCount() : 0;
            if (count > 0) {
                Map<String, Object> item = new HashMap<>();
                item.put("name", cat.getName());
                item.put("value", count);
                result.add(item);
            }
        }

        // 如果没有分类数据，返回一个默认项避免前端饼图为空
        if (result.isEmpty()) {
            Map<String, Object> item = new HashMap<>();
            item.put("name", "暂无分类");
            item.put("value", 0);
            result.add(item);
        }

        return result;
    }

    /**
     * 构建系统资源信息（CPU、内存、磁盘）
     * @return 系统资源信息
     */
    private Map<String, Object> buildSystemInfo() {
        Map<String, Object> info = new HashMap<>();
        try {
            // CPU 负载
            OperatingSystemMXBean osBean = ManagementFactory.getOperatingSystemMXBean();
            double cpuLoad = -1;
            if (osBean instanceof com.sun.management.OperatingSystemMXBean) {
                com.sun.management.OperatingSystemMXBean sunOsBean =
                        (com.sun.management.OperatingSystemMXBean) osBean;
                cpuLoad = sunOsBean.getCpuLoad() * 100;
                // getCpuLoad 可能返回负值表示不可用
                if (cpuLoad < 0) {
                    cpuLoad = sunOsBean.getSystemLoadAverage() / osBean.getAvailableProcessors() * 100;
                }
            }
            info.put("cpuUsage", Math.max(0, Math.round(cpuLoad)));

            // JVM 内存使用
            Runtime runtime = Runtime.getRuntime();
            long totalMemory = runtime.totalMemory();
            long freeMemory = runtime.freeMemory();
            long usedMemory = totalMemory - freeMemory;
            long maxMemory = runtime.maxMemory();
            int memoryUsage = (int) (usedMemory * 100 / maxMemory);
            info.put("memoryUsage", memoryUsage);
            info.put("usedMemoryMB", usedMemory / 1024 / 1024);
            info.put("maxMemoryMB", maxMemory / 1024 / 1024);

            // 磁盘使用
            File root = new File("/");
            if (System.getProperty("os.name").toLowerCase().contains("win")) {
                root = new File("C:\\");
            }
            long totalDisk = root.getTotalSpace();
            long freeDisk = root.getUsableSpace();
            long usedDisk = totalDisk - freeDisk;
            int diskUsage = totalDisk > 0 ? (int) (usedDisk * 100 / totalDisk) : 0;
            info.put("diskUsage", diskUsage);
            info.put("usedDiskGB", usedDisk / 1024 / 1024 / 1024);
            info.put("totalDiskGB", totalDisk / 1024 / 1024 / 1024);

        } catch (Exception e) {
            log.error("获取系统信息失败", e);
            info.put("cpuUsage", -1);
            info.put("memoryUsage", -1);
            info.put("diskUsage", -1);
        }
        return info;
    }
}
