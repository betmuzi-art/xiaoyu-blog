package com.xiao.yu.chat.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiao.yu.common.constants.RedisKeyConstants;
import com.xiao.yu.common.enums.ErrorCode;
import com.xiao.yu.common.exception.BusinessException;
import com.xiao.yu.chat.entity.ChatSession;
import com.xiao.yu.chat.enums.SessionType;
import com.xiao.yu.chat.mapper.ChatSessionMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * 未读消息数管理服务
 */
@Slf4j
@Service
public class UnreadService {

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @Autowired
    private ChatSessionMapper chatSessionMapper;

    private String buildUnreadKey(Long userId) {
        return RedisKeyConstants.SESSION_UNREAD_PREFIX + userId;
    }

    private String buildHashField(Long targetId, SessionType sessionType) {
        return targetId + ":" + sessionType.name();
    }

    private String[] parseHashField(String field) {
        return field.split(":");
    }

    public Long incrementUnread(Long userId, Long targetId, SessionType sessionType, int increment) {
        if (userId == null || targetId == null || sessionType == null) {
            log.warn("[UnreadService] 参数为空，跳过增加未读数");
            return 0L;
        }
        if (increment <= 0) {
            log.warn("[UnreadService] 增量必须大于 0: increment={}", increment);
            return 0L;
        }
        String key = buildUnreadKey(userId);
        String field = buildHashField(targetId, sessionType);
        try {
            Long newCount = stringRedisTemplate.opsForHash().increment(key, field, increment);
            log.debug("[UnreadService] 增加未读数成功: userId={}, targetId={}, sessionType={}, increment={}, newCount={}",
                    userId, targetId, sessionType, increment, newCount);
            return newCount;
        } catch (Exception e) {
            log.error("[UnreadService] 增加未读数失败: userId={}, targetId={}, sessionType={}",
                    userId, targetId, sessionType, e);
            return 0L;
        }
    }

    public Long incrementUnread(Long userId, Long targetId, SessionType sessionType) {
        return incrementUnread(userId, targetId, sessionType, 1);
    }

    public Integer getUnreadCount(Long userId, Long targetId, SessionType sessionType) {
        if (userId == null || targetId == null || sessionType == null) {
            return 0;
        }
        String key = buildUnreadKey(userId);
        String field = buildHashField(targetId, sessionType);
        try {
            Object value = stringRedisTemplate.opsForHash().get(key, field);
            if (value == null) {
                return 0;
            }
            return Integer.parseInt(value.toString());
        } catch (Exception e) {
            log.error("[UnreadService] 获取未读数失败: userId={}, targetId={}, sessionType={}",
                    userId, targetId, sessionType, e);
            return 0;
        }
    }

    public Map<String, Integer> getAllUnreadCounts(Long userId) {
        if (userId == null) {
            return new HashMap<>();
        }
        String key = buildUnreadKey(userId);
        try {
            Map<Object, Object> entries = stringRedisTemplate.opsForHash().entries(key);
            Map<String, Integer> result = new HashMap<>();
            entries.forEach((field, value) -> {
                try {
                    result.put(field.toString(), Integer.parseInt(value.toString()));
                } catch (NumberFormatException e) {
                    log.warn("[UnreadService] 解析未读数失败: field={}, value={}", field, value);
                }
            });
            return result;
        } catch (Exception e) {
            log.error("[UnreadService] 获取所有未读数失败: userId={}", userId, e);
            return new HashMap<>();
        }
    }

    public Integer getTotalUnreadCount(Long userId) {
        if (userId == null) {
            return 0;
        }
        Map<String, Integer> allUnreads = getAllUnreadCounts(userId);
        return allUnreads.values().stream()
                .mapToInt(Integer::intValue)
                .sum();
    }

    @Transactional(rollbackFor = Exception.class)
    public boolean clearUnread(Long userId, Long targetId, SessionType sessionType) {
        if (userId == null || targetId == null || sessionType == null) {
            log.warn("[UnreadService] 参数为空，跳过清空未读数");
            return false;
        }
        String key = buildUnreadKey(userId);
        String field = buildHashField(targetId, sessionType);
        try {
            stringRedisTemplate.opsForHash().delete(key, field);
            log.debug("[UnreadService] Redis 未读数已删除: userId={}, targetId={}, sessionType={}",
                    userId, targetId, sessionType);
            ChatSession session = chatSessionMapper.selectSession(userId, targetId, sessionType.name());
            if (session != null) {
                session.setUnreadCount(0);
                session.setUpdateTime(LocalDateTime.now());
                chatSessionMapper.updateById(session);
                log.debug("[UnreadService] 数据库未读数已重置: sessionId={}", session.getId());
            } else {
                log.warn("[UnreadService] 会话不存在，无需更新数据: userId={}, targetId={}, sessionType={}",
                        userId, targetId, sessionType);
            }
            return true;
        } catch (Exception e) {
            log.error("[UnreadService] 清空未读数失败: userId={}, targetId={}, sessionType={}",
                    userId, targetId, sessionType, e);
            throw new BusinessException(ErrorCode.SYS_INTERNAL_ERROR, "清空未读数失败", e);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public int clearUnreadBatch(Long userId, Map<Long, SessionType> targets) {
        if (userId == null || targets == null || targets.isEmpty()) {
            return 0;
        }
        int successCount = 0;
        for (Map.Entry<Long, SessionType> entry : targets.entrySet()) {
            if (clearUnread(userId, entry.getKey(), entry.getValue())) {
                successCount++;
            }
        }
        return successCount;
    }

    @Transactional(rollbackFor = Exception.class)
    public int syncUnreadToDatabase(Long userId) {
        try {
            int syncCount = 0;
            if (userId != null) {
                syncCount = syncUserUnread(userId);
            } else {
                Set<String> keys = stringRedisTemplate.keys(RedisKeyConstants.SESSION_UNREAD_PREFIX + "*");
                if (keys != null && !keys.isEmpty()) {
                    for (String key : keys) {
                        String userIdStr = key.substring(RedisKeyConstants.SESSION_UNREAD_PREFIX.length());
                        try {
                            Long uid = Long.parseLong(userIdStr);
                            syncCount += syncUserUnread(uid);
                        } catch (NumberFormatException e) {
                            log.warn("[UnreadService] 解析 userId 失败: key={}", key);
                        }
                    }
                }
            }
            log.info("[UnreadService] 未读数同步完成: syncCount={}", syncCount);
            return syncCount;
        } catch (Exception e) {
            log.error("[UnreadService] 同步未读数到数据库失败: userId={}", userId, e);
            throw new BusinessException(ErrorCode.SYS_INTERNAL_ERROR, "同步未读数失败", e);
        }
    }

    private int syncUserUnread(Long userId) {
        String key = buildUnreadKey(userId);
        Map<Object, Object> entries = stringRedisTemplate.opsForHash().entries(key);
        if (entries.isEmpty()) {
            return 0;
        }
        int syncCount = 0;
        for (Map.Entry<Object, Object> entry : entries.entrySet()) {
            try {
                String field = entry.getKey().toString();
                Integer unreadCount = Integer.parseInt(entry.getValue().toString());
                String[] parts = parseHashField(field);
                if (parts.length != 2) {
                    log.warn("[UnreadService] 解析 field 失败: field={}", field);
                    continue;
                }
                Long targetId = Long.parseLong(parts[0]);
                String sessionTypeStr = parts[1];
                ChatSession session = chatSessionMapper.selectSession(userId, targetId, sessionTypeStr);
                if (session != null) {
                    session.setUnreadCount(unreadCount);
                    session.setUpdateTime(LocalDateTime.now());
                    chatSessionMapper.updateById(session);
                    syncCount++;
                    log.debug("[UnreadService] 同步未读数成功: userId={}, targetId={}, sessionType={}, unreadCount={}",
                            userId, targetId, sessionTypeStr, unreadCount);
                } else {
                    log.warn("[UnreadService] 会话不存在，跳过同步: userId={}, targetId={}, sessionType={}",
                            userId, targetId, sessionTypeStr);
                }
            } catch (Exception e) {
                log.error("[UnreadService] 同步单条未读数失败: userId={}, field={}",
                        userId, entry.getKey(), e);
            }
        }
        return syncCount;
    }

    public int loadUnreadFromDatabase(Long userId) {
        if (userId == null) {
            return 0;
        }
        try {
            LambdaQueryWrapper<ChatSession> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(ChatSession::getUserId, userId);
            wrapper.gt(ChatSession::getUnreadCount, 0);
            var sessions = chatSessionMapper.selectList(wrapper);
            if (sessions.isEmpty()) {
                return 0;
            }
            String key = buildUnreadKey(userId);
            Map<String, String> unreadMap = new HashMap<>();
            for (ChatSession session : sessions) {
                String field = buildHashField(session.getTargetId(),
                        SessionType.valueOf(session.getSessionType()));
                unreadMap.put(field, session.getUnreadCount().toString());
            }
            stringRedisTemplate.opsForHash().putAll(key, unreadMap);
            log.info("[UnreadService] 从数据库加载未读数成功: userId={}, count={}", userId, sessions.size());
            return sessions.size();
        } catch (Exception e) {
            log.error("[UnreadService] 从数据库加载未读数失败: userId={}", userId, e);
            return 0;
        }
    }
}
