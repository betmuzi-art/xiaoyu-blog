package com.xiao.yu.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiao.yu.admin.dto.request.AdminUserLevelDto;
import com.xiao.yu.common.exception.BusinessException;
import com.xiao.yu.user.entity.User;
import com.xiao.yu.user.entity.UserLevel;
import com.xiao.yu.user.mapper.UserLevelMapper;
import com.xiao.yu.user.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 管理端用户等级配置服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminUserLevelService {

    private static final int BASE_LEVEL = 1;

    private final UserLevelMapper userLevelMapper;
    private final UserService userService;
    private final ObjectMapper objectMapper;

    /**
     * 查询全部等级配置（包含停用）
     * @return 等级配置列表
     */
    public List<UserLevel> listLevels() {
        return userLevelMapper.selectList(
                new LambdaQueryWrapper<UserLevel>()
                        .orderByAsc(UserLevel::getSortOrder)
                        .orderByAsc(UserLevel::getLevel)
        );
    }

    /**
     * 新增等级配置
     * @param dto 等级配置信息
     */
    @Transactional(rollbackFor = Exception.class)
    public void createLevel(AdminUserLevelDto dto) {
        validateJsonIfPresent(dto.getPrivileges(), "特权配置");
        validateJsonIfPresent(dto.getRewards(), "奖励配置");
        ensureLevelUnique(dto.getLevel(), null);
        userLevelMapper.insert(toEntity(dto, null));
    }

    /**
     * 更新等级配置
     * @param id 等级ID
     * @param dto 等级配置信息
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateLevel(Integer id, AdminUserLevelDto dto) {
        UserLevel existing = getLevelOrThrow(id);

        validateJsonIfPresent(dto.getPrivileges(), "特权配置");
        validateJsonIfPresent(dto.getRewards(), "奖励配置");
        ensureLevelUnique(dto.getLevel(), id);

        if (Objects.equals(existing.getLevel(), BASE_LEVEL) && !Objects.equals(dto.getLevel(), BASE_LEVEL)) {
            throw new BusinessException("基础等级不能修改等级值");
        }

        // 若要修改等级值，先确保没有用户仍绑定旧等级。
        if (!Objects.equals(existing.getLevel(), dto.getLevel())) {
            long userCount = countUsersByLevel(existing.getLevel());
            if (userCount > 0) {
                throw new BusinessException("该等级下仍有 " + userCount + " 个用户，不能修改等级值");
            }
        }

        if (Objects.equals(existing.getLevel(), BASE_LEVEL) && Boolean.FALSE.equals(dto.getIsActive())) {
            throw new BusinessException("基础等级不能停用");
        }

        userLevelMapper.updateById(toEntity(dto, id));
    }

    /**
     * 修改等级启用状态
     * @param id 等级ID
     * @param active 启用状态
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Integer id, Boolean active) {
        UserLevel level = getLevelOrThrow(id);
        if (Objects.equals(level.getLevel(), BASE_LEVEL) && Boolean.FALSE.equals(active)) {
            throw new BusinessException("基础等级不能停用");
        }

        if (Objects.equals(level.getIsActive(), active)) {
            return;
        }

        UserLevel update = new UserLevel();
        update.setId(id);
        update.setIsActive(active);
        userLevelMapper.updateById(update);
    }

    /**
     * 删除等级配置
     * @param id 等级ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteLevel(Integer id) {
        UserLevel level = getLevelOrThrow(id);
        if (Objects.equals(level.getLevel(), BASE_LEVEL)) {
            throw new BusinessException("基础等级不能删除");
        }

        long userCount = countUsersByLevel(level.getLevel());
        if (userCount > 0) {
            throw new BusinessException("该等级下仍有 " + userCount + " 个用户，不能删除");
        }

        userLevelMapper.deleteById(id);
    }

    /**
     * 一键初始化默认等级（仅补齐，不覆盖已有配置）
     * @return 初始化结果
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> initDefaultLevels() {
        List<UserLevel> defaults = buildDefaultLevels();
        int inserted = 0;
        int skipped = 0;

        for (UserLevel item : defaults) {
            UserLevel existed = userLevelMapper.selectOne(
                    new LambdaQueryWrapper<UserLevel>().eq(UserLevel::getLevel, item.getLevel())
            );
            if (existed != null) {
                skipped++;
                continue;
            }
            userLevelMapper.insert(item);
            inserted++;
        }

        Map<String, Object> result = new HashMap<>();
        result.put("inserted", inserted);
        result.put("skipped", skipped);
        result.put("total", defaults.size());
        return result;
    }

    /**
     * 获取等级配置或抛出异常
     * @param id 等级ID
     * @return 等级配置
     */
    private UserLevel getLevelOrThrow(Integer id) {
        UserLevel level = userLevelMapper.selectById(id);
        if (level == null) {
            throw new BusinessException("等级配置不存在");
        }
        return level;
    }

    /**
     * 确保等级值唯一
     * @param levelValue 等级值
     * @param excludeId 排除的ID
     */
    private void ensureLevelUnique(Integer levelValue, Integer excludeId) {
        LambdaQueryWrapper<UserLevel> wrapper = new LambdaQueryWrapper<UserLevel>()
                .eq(UserLevel::getLevel, levelValue);
        if (excludeId != null) {
            wrapper.ne(UserLevel::getId, excludeId);
        }

        UserLevel duplicate = userLevelMapper.selectOne(wrapper);
        if (duplicate != null) {
            throw new BusinessException("等级值已存在");
        }
    }

    /**
     * 统计指定等级的用户数量
     * @param levelValue 等级值
     * @return 用户数量
     */
    private long countUsersByLevel(Integer levelValue) {
        return userService.count(new LambdaQueryWrapper<User>().eq(User::getLevel, levelValue));
    }

    /**
     * 验证JSON格式
     * @param json JSON字符串
     * @param fieldName 字段名称
     */
    private void validateJsonIfPresent(String json, String fieldName) {
        if (!StringUtils.hasText(json)) {
            return;
        }
        try {
            objectMapper.readTree(json);
        } catch (Exception e) {
            log.warn("{} 中存在无效 JSON: {}", fieldName, json, e);
            throw new BusinessException(fieldName + "必须是合法 JSON");
        }
    }

    /**
     * 转换为实体对象
     * @param dto 等级配置信息
     * @param id 等级ID
     * @return 等级实体
     */
    private UserLevel toEntity(AdminUserLevelDto dto, Integer id) {
        UserLevel level = new UserLevel();
        level.setId(id);
        level.setLevel(dto.getLevel());
        level.setName(dto.getName().trim());
        level.setIcon(trimToNull(dto.getIcon()));
        level.setColor(trimToNull(dto.getColor()));
        level.setMinPoints(dto.getMinPoints());
        level.setMinCheckInDays(dto.getMinCheckInDays());
        level.setMinArticles(dto.getMinArticles());
        level.setMinComments(dto.getMinComments());
        level.setPrivileges(trimToNull(dto.getPrivileges()));
        level.setRewards(trimToNull(dto.getRewards()));
        level.setDescription(trimToNull(dto.getDescription()));
        level.setSortOrder(dto.getSortOrder());
        level.setIsActive(dto.getIsActive());
        return level;
    }

    /**
     * 转换为null如果字符串为空
     * @param value 字符串值
     * @return 转换后的字符串
     */
    private String trimToNull(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim();
    }

    /**
     * 构建默认等级配置
     * @return 默认等级配置列表
     */
    private List<UserLevel> buildDefaultLevels() {
        List<UserLevel> defaults = new ArrayList<>();
        defaults.add(defaultLevel(1, "种子", "🌰", "#94a3b8", 0, 0, 0, 0,
                "{\"dailyPostLimit\":3,\"dailyCommentLimit\":20}",
                "{\"points\":5}",
                "新注册用户默认等级", 0));
        defaults.add(defaultLevel(2, "发芽", "🌱", "#22c55e", 100, 2, 1, 5,
                "{\"dailyPostLimit\":5,\"dailyCommentLimit\":50,\"canUploadImage\":true}",
                "{\"points\":10}",
                "初步活跃用户", 10));
        defaults.add(defaultLevel(3, "生长", "🌿", "#3b82f6", 300, 7, 3, 20,
                "{\"dailyPostLimit\":8,\"dailyCommentLimit\":100,\"canUploadImage\":true}",
                "{\"points\":20,\"badge\":\"活跃作者\"}",
                "稳定产出内容", 20));
        defaults.add(defaultLevel(4, "茂盛", "🌳", "#a855f7", 700, 15, 8, 50,
                "{\"dailyPostLimit\":12,\"dailyCommentLimit\":160,\"canPinArticle\":true}",
                "{\"points\":35}",
                "具有一定影响力", 30));
        defaults.add(defaultLevel(5, "繁荣", "🌲", "#f59e0b", 1500, 30, 15, 120,
                "{\"dailyPostLimit\":20,\"dailyCommentLimit\":240,\"canPinArticle\":true,\"canCreateColumn\":true}",
                "{\"points\":60,\"title\":\"优质作者\"}",
                "核心活跃用户", 40));
        defaults.add(defaultLevel(6, "荣耀", "🏆", "#ef4444", 3000, 60, 30, 260,
                "{\"dailyPostLimit\":40,\"dailyCommentLimit\":400,\"canPinArticle\":true,\"canCreateColumn\":true,\"canRecommend\":true}",
                "{\"points\":100,\"title\":\"社区贡献者\"}",
                "高等级贡献者", 50));
        return defaults;
    }

    private UserLevel defaultLevel(Integer level, String name, String icon, String color,
                                   Integer minPoints, Integer minCheckInDays, Integer minArticles, Integer minComments,
                                   String privileges, String rewards, String description, Integer sortOrder) {
        UserLevel item = new UserLevel();
        item.setLevel(level);
        item.setName(name);
        item.setIcon(icon);
        item.setColor(color);
        item.setMinPoints(minPoints);
        item.setMinCheckInDays(minCheckInDays);
        item.setMinArticles(minArticles);
        item.setMinComments(minComments);
        item.setPrivileges(privileges);
        item.setRewards(rewards);
        item.setDescription(description);
        item.setSortOrder(sortOrder);
        item.setIsActive(true);
        return item;
    }
}
