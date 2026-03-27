package com.xiao.yu.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiao.yu.common.enums.ErrorCode;
import com.xiao.yu.common.exception.BusinessException;
import com.xiao.yu.user.entity.User;
import com.xiao.yu.user.entity.UserLevel;
import com.xiao.yu.user.mapper.UserLevelMapper;
import com.xiao.yu.user.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Map;

/**
 * Resolve and apply user-level privilege limits.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserLevelPrivilegeService {

    private static final String KEY_DAILY_POST_LIMIT = "dailyPostLimit";
    private static final String KEY_DAILY_COMMENT_LIMIT = "dailyCommentLimit";
    private static final String KEY_CAN_UPLOAD_IMAGE = "canUploadImage";
    private static final String KEY_CAN_CREATE_COLUMN = "canCreateColumn";
    private static final String KEY_CAN_PIN_ARTICLE = "canPinArticle";
    private static final String KEY_CAN_RECOMMEND = "canRecommend";

    private final UserMapper userMapper;
    private final UserLevelMapper userLevelMapper;
    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    /**
     * Returns daily post limit from current user's level privileges.
     * Null means unlimited.
     */
    public Integer getDailyPostLimit(Long userId) {
        return getNonNegativeIntPrivilege(userId, KEY_DAILY_POST_LIMIT);
    }

    /**
     * Returns daily comment limit from current user's level privileges.
     * Null means unlimited.
     */
    public Integer getDailyCommentLimit(Long userId) {
        return getNonNegativeIntPrivilege(userId, KEY_DAILY_COMMENT_LIMIT);
    }

    /**
     * Whether current user level allows image upload.
     */
    public boolean canUploadImage(Long userId) {
        return getBooleanPrivilege(userId, KEY_CAN_UPLOAD_IMAGE);
    }

    /**
     * Whether current user level allows creating personal columns.
     */
    public boolean canCreateColumn(Long userId) {
        return getBooleanPrivilege(userId, KEY_CAN_CREATE_COLUMN);
    }

    /**
     * Whether current user level allows pinning article.
     */
    public boolean canPinArticle(Long userId) {
        return getBooleanPrivilege(userId, KEY_CAN_PIN_ARTICLE);
    }

    /**
     * Whether current user level allows recommending content.
     */
    public boolean canRecommend(Long userId) {
        return getBooleanPrivilege(userId, KEY_CAN_RECOMMEND);
    }

    /**
     * Guard article publish limit.
     */
    public void ensureCanPublishArticle(Long userId) {
        Integer limit = getDailyPostLimit(userId);
        if (limit == null) {
            return;
        }

        long todayCount = countTodayArticlePosts(userId);
        if (todayCount >= limit) {
            throw new BusinessException(ErrorCode.SYS_FORBIDDEN,
                    "今日发文次数已达上限（" + limit + "）");
        }
    }

    /**
     * Guard total daily comment limit (article comments + message comments).
     */
    public void ensureCanPublishComment(Long userId) {
        Integer limit = getDailyCommentLimit(userId);
        if (limit == null) {
            return;
        }

        long todayCount = countTodayAllComments(userId);
        if (todayCount >= limit) {
            throw new BusinessException(ErrorCode.SYS_FORBIDDEN,
                    "今日评论次数已达上限（" + limit + "）");
        }
    }

    /**
     * Guard image upload privilege.
     */
    public void ensureCanUploadImage(Long userId) {
        if (!canUploadImage(userId)) {
            throw new BusinessException(ErrorCode.SYS_FORBIDDEN, "当前等级不支持上传图片");
        }
    }

    /**
     * Guard personal column creation privilege.
     */
    public void ensureCanCreateColumn(Long userId) {
        if (!canCreateColumn(userId)) {
            throw new BusinessException(ErrorCode.SYS_FORBIDDEN, "当前等级不支持创建专栏");
        }
    }

    /**
     * Guard article pin privilege.
     */
    public void ensureCanPinArticle(Long userId) {
        if (!canPinArticle(userId)) {
            throw new BusinessException(ErrorCode.SYS_FORBIDDEN, "当前等级不支持文章置顶");
        }
    }

    /**
     * Guard article recommend privilege.
     */
    public void ensureCanRecommend(Long userId) {
        if (!canRecommend(userId)) {
            throw new BusinessException(ErrorCode.SYS_FORBIDDEN, "当前等级不支持推荐内容");
        }
    }

    private Integer getNonNegativeIntPrivilege(Long userId, String key) {
        Object raw = getUserPrivileges(userId).get(key);
        if (raw == null) {
            return null;
        }
        try {
            int value = (raw instanceof Number)
                    ? ((Number) raw).intValue()
                    : Integer.parseInt(String.valueOf(raw));
            return value >= 0 ? value : null;
        } catch (Exception ex) {
            log.warn("权限值无效: key={}, value={}", key, raw);
            return null;
        }
    }

    private boolean getBooleanPrivilege(Long userId, String key) {
        Object raw = getUserPrivileges(userId).get(key);
        if (raw == null) {
            return false;
        }
        if (raw instanceof Boolean) {
            return (Boolean) raw;
        }
        if (raw instanceof Number) {
            return ((Number) raw).intValue() > 0;
        }

        String text = String.valueOf(raw).trim();
        return "true".equalsIgnoreCase(text)
                || "1".equals(text)
                || "yes".equalsIgnoreCase(text);
    }

    private Map<String, Object> getUserPrivileges(Long userId) {
        if (userId == null) {
            return Collections.emptyMap();
        }

        User user = userMapper.selectById(userId);
        if (user == null) {
            return Collections.emptyMap();
        }

        Integer level = user.getLevel() != null ? user.getLevel() : 1;
        UserLevel config = userLevelMapper.selectOne(new LambdaQueryWrapper<UserLevel>()
                .eq(UserLevel::getLevel, level)
                .eq(UserLevel::getIsActive, true));

        if (config == null || config.getPrivileges() == null || config.getPrivileges().isBlank()) {
            return Collections.emptyMap();
        }

        try {
            return objectMapper.readValue(config.getPrivileges(), new TypeReference<Map<String, Object>>() {});
        } catch (Exception ex) {
            log.warn("解析用户等级权限失败: userId={}, level={}", userId, level, ex);
            return Collections.emptyMap();
        }
    }

    private long countTodayArticlePosts(Long userId) {
        LocalDateTime start = LocalDate.now().atStartOfDay();
        LocalDateTime end = start.plusDays(1);

        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM tb_article " +
                        "WHERE author_id = ? AND status <> 2 AND create_time >= ? AND create_time < ?",
                Long.class,
                userId, start, end
        );
        return count == null ? 0L : count;
    }

    private long countTodayAllComments(Long userId) {
        LocalDateTime start = LocalDate.now().atStartOfDay();
        LocalDateTime end = start.plusDays(1);

        Long count = jdbcTemplate.queryForObject(
                "SELECT " +
                        "(SELECT COUNT(*) FROM tb_article_comment WHERE user_id = ? AND create_time >= ? AND create_time < ?) + " +
                        "(SELECT COUNT(*) FROM tb_comment WHERE user_id = ? AND create_time >= ? AND create_time < ?)",
                Long.class,
                userId, start, end,
                userId, start, end
        );
        return count == null ? 0L : count;
    }
}
