package com.xiao.yu.user.service.impl;

import com.xiao.yu.common.enums.ActionType;
import com.xiao.yu.user.entity.User;
import com.xiao.yu.user.event.UserActivityEvent;
import com.xiao.yu.user.mapper.UserMapper;
import com.xiao.yu.user.service.UserLevelService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * User growth service.
 * Unified rule: activity event only grants experience, while level evaluation
 * is delegated to UserLevelService (tb_user_level config).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LevelServiceImpl {

    private final UserMapper userMapper;
    private final UserLevelService userLevelService;

    @Async("optimizedExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void onUserActivity(UserActivityEvent event) {
        Long userId = event.getUserId();
        ActionType actionType = event.getActionType();
        int xpGain = actionType.getXp();

        User before = userMapper.selectById(userId);
        if (before == null) {
            log.warn("用户不存在，跳过活跃经验更新: userId={}", userId);
            return;
        }

        int currentXp = before.getExperience() == null ? 0 : before.getExperience();
        int currentLevel = before.getLevel() == null ? 1 : before.getLevel();

        int affected = userMapper.addExperienceAtomic(userId, xpGain);
        if (affected <= 0) {
            log.warn("增加用户经验失败: userId={}, xpGain={}", userId, xpGain);
            return;
        }

        log.info("User activity xp updated: userId={}, action={}, xp={} -> {}",
                userId, actionType.getDescription(), currentXp, currentXp + xpGain);

        boolean upgraded = userLevelService.checkAndUpgradeLevel(userId);
        if (!upgraded) {
            return;
        }

        User after = userMapper.selectById(userId);
        if (after == null) {
            return;
        }
        int newLevel = after.getLevel() == null ? currentLevel : after.getLevel();
        if (newLevel > currentLevel) {
            log.info("User level up: userId={}, level {} -> {}", userId, currentLevel, newLevel);
            sendLevelUpNotification(userId, newLevel);
        }
    }

    private void sendLevelUpNotification(Long userId, int newLevel) {
        try {
            log.info("Send level up notification: userId={}, newLevel={}", userId, newLevel);
        } catch (Exception e) {
            log.error("发送升级通知失败: userId={}, newLevel={}", userId, newLevel, e);
        }
    }
}
