package com.xiao.yu.chat.cache;

import com.xiao.yu.common.constants.RedisKeyConstants;
import com.xiao.yu.framework.utils.RedisUtil;
import com.xiao.yu.social.entity.Friend;
import com.xiao.yu.social.entity.Group;
import com.xiao.yu.user.entity.User;
import com.xiao.yu.social.mapper.FriendMapper;
import com.xiao.yu.social.mapper.GroupMapper;
import com.xiao.yu.social.mapper.GroupMemberMapper;
import com.xiao.yu.user.mapper.UserMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * IM 缓存服务
 */
@Slf4j
@Service
public class ImCacheService {

    private static final long CACHE_EXPIRE_SECONDS = 30 * 60;
    private static final long NULL_CACHE_EXPIRE_SECONDS = 5 * 60;
    private static final String NULL_CACHE_MARKER = "NULL_CACHE_MARKER";

    @Autowired
    private RedisUtil redisUtil;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private FriendMapper friendMapper;
    @Autowired
    private GroupMapper groupMapper;
    @Autowired
    private GroupMemberMapper groupMemberMapper;

    // ========== 用户信息缓存 ==========

    public User getUserInfo(Long userId) {
        if (userId == null) {
            return null;
        }
        String key = RedisKeyConstants.buildUserInfoKey(userId);
        if (isNullCacheMarker(key)) {
            log.debug("命中空结果缓存，跳过数据库查询: userId={}", userId);
            return null;
        }
        User user = redisUtil.get(key);
        if (user != null) {
            log.debug("从缓存获取用户信息: userId={}", userId);
            return user;
        }
        user = userMapper.selectById(userId);
        if (user != null) {
            redisUtil.set(key, user, CACHE_EXPIRE_SECONDS);
            log.debug("用户信息写入缓存: userId={}", userId);
        } else {
            cacheNullMarker(key);
            log.debug("用户不存在，缓存空标记防穿透: userId={}", userId);
        }
        return user;
    }

    public List<User> getUserInfoBatch(List<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return List.of();
        }
        List<Long> distinctIds = userIds.stream().distinct().collect(Collectors.toList());
        List<String> keys = distinctIds.stream()
            .map(RedisKeyConstants::buildUserInfoKey)
            .collect(Collectors.toList());
        List<Object> cachedValues = null;
        try {
            cachedValues = redisUtil.multiGet(keys);
        } catch (Exception e) {
            log.warn("Redis multiGet 失败，降级为逐个查询", e);
        }
        List<User> result = new java.util.ArrayList<>();
        List<Long> missedIds = new java.util.ArrayList<>();
        if (cachedValues != null) {
            for (int i = 0; i < distinctIds.size(); i++) {
                Object cached = cachedValues.get(i);
                if (cached instanceof User) {
                    result.add((User) cached);
                } else {
                    missedIds.add(distinctIds.get(i));
                }
            }
        } else {
            missedIds.addAll(distinctIds);
        }
        if (!missedIds.isEmpty()) {
            List<User> dbUsers = userMapper.selectBatchIds(missedIds);
            for (User user : dbUsers) {
                result.add(user);
                String key = RedisKeyConstants.buildUserInfoKey(user.getId());
                redisUtil.set(key, user, CACHE_EXPIRE_SECONDS);
            }
        }
        return result;
    }

    public void invalidateUserInfo(Long userId) {
        if (userId == null) {
            return;
        }
        String key = RedisKeyConstants.buildUserInfoKey(userId);
        redisUtil.delete(key);
        clearNullMarker(key);
        log.debug("用户信息缓存已失效（含空标记）: userId={}", userId);
    }

    // ========== 好友关系缓存 ==========

    public Set<Long> getFriendIds(Long userId) {
        if (userId == null) {
            return Set.of();
        }
        String key = RedisKeyConstants.buildFriendListKey(userId);
        Set<Object> cachedFriends = redisUtil.sMembers(key);
        if (cachedFriends != null && !cachedFriends.isEmpty()) {
            Set<Long> friendIds = cachedFriends.stream()
                .filter(obj -> obj instanceof Number)
                .map(obj -> ((Number) obj).longValue())
                .collect(Collectors.toSet());
            log.debug("从缓存获取好友列表: userId={}, count={}", userId, friendIds.size());
            return friendIds;
        }
        List<Friend> friends = friendMapper.selectFriendsByUserId(userId);
        Set<Long> friendIds = friends.stream()
            .map(Friend::getFriendId)
            .collect(Collectors.toSet());
        log.debug("从数据库查询好友列表: userId={}, count={}, friendIds={}", userId, friendIds.size(), friendIds);
        if (!friendIds.isEmpty()) {
            Long[] friendIdArray = friendIds.toArray(new Long[0]);
            redisUtil.sAdd(key, (Object[]) friendIdArray);
            redisUtil.expire(key, CACHE_EXPIRE_SECONDS);
            log.debug("好友列表写入缓存: userId={}, count={}, friendIds={}", userId, friendIds.size(), friendIds);
        } else {
            redisUtil.set(key, Set.of(), 5 * 60);
            log.debug("空好友列表写入缓存: userId={}", userId);
        }
        return friendIds;
    }

    public boolean isFriend(Long userId, Long friendId) {
        if (userId == null || friendId == null) {
            return false;
        }
        Set<Long> friendIds = getFriendIds(userId);
        return friendIds.contains(friendId);
    }

    public void invalidateFriendList(Long userId, Long friendId) {
        if (userId != null) {
            String key1 = RedisKeyConstants.buildFriendListKey(userId);
            redisUtil.delete(key1);
            log.debug("好友列表缓存已失效: userId={}", userId);
        }
        if (friendId != null) {
            String key2 = RedisKeyConstants.buildFriendListKey(friendId);
            redisUtil.delete(key2);
            log.debug("好友列表缓存已失效: userId={}", friendId);
        }
    }

    // ========== 群组关系缓存 ==========

    public Set<Long> getUserGroupIds(Long userId) {
        if (userId == null) {
            return Set.of();
        }
        String key = RedisKeyConstants.buildGroupUserListKey(userId);
        Set<Long> groupIds = redisUtil.sMembers(key);
        if (groupIds != null && !groupIds.isEmpty()) {
            log.debug("从缓存获取用户群组列表: userId={}, count={}", userId, groupIds.size());
            return groupIds;
        }
        groupIds = groupMemberMapper.selectGroupIdsByUserId(userId);
        if (!groupIds.isEmpty()) {
            Long[] groupIdArray = groupIds.toArray(new Long[0]);
            redisUtil.sAdd(key, (Object[]) groupIdArray);
            redisUtil.expire(key, CACHE_EXPIRE_SECONDS);
            log.debug("用户群组列表写入缓存: userId={}, count={}", userId, groupIds.size());
        } else {
            redisUtil.set(key, Set.of(), 5 * 60);
        }
        return groupIds;
    }

    public Set<Long> getGroupMemberIds(Long groupId) {
        if (groupId == null) {
            return Set.of();
        }
        String key = RedisKeyConstants.buildGroupMembersKey(groupId);
        Set<Object> cachedMembers = redisUtil.sMembers(key);
        if (cachedMembers != null && !cachedMembers.isEmpty()) {
            Set<Long> memberIds = cachedMembers.stream()
                .filter(obj -> obj instanceof Number)
                .map(obj -> ((Number) obj).longValue())
                .collect(Collectors.toSet());
            log.debug("从缓存获取群组成员列表: groupId={}, count={}", groupId, memberIds.size());
            return memberIds;
        }
        Set<Long> memberIds = groupMemberMapper.selectUserIdsByGroupId(groupId);
        if (!memberIds.isEmpty()) {
            Long[] memberIdArray = memberIds.toArray(new Long[0]);
            redisUtil.sAdd(key, (Object[]) memberIdArray);
            redisUtil.expire(key, CACHE_EXPIRE_SECONDS);
            log.debug("群组成员列表写入缓存: groupId={}, count={}", groupId, memberIds.size());
        } else {
            redisUtil.set(key, Set.of(), 5 * 60);
        }
        return memberIds;
    }

    public boolean isGroupMember(Long userId, Long groupId) {
        if (userId == null || groupId == null) {
            return false;
        }
        Set<Long> memberIds = getGroupMemberIds(groupId);
        return memberIds.contains(userId);
    }

    public Group getGroupInfo(Long groupId) {
        if (groupId == null) {
            return null;
        }
        String key = RedisKeyConstants.buildGroupInfoKey(groupId);
        if (isNullCacheMarker(key)) {
            log.debug("命中空结果缓存，跳过数据库查询: groupId={}", groupId);
            return null;
        }
        Group group = redisUtil.get(key);
        if (group != null) {
            log.debug("从缓存获取群组信息: groupId={}", groupId);
            return group;
        }
        group = groupMapper.selectById(groupId);
        if (group != null) {
            redisUtil.set(key, group, CACHE_EXPIRE_SECONDS);
            log.debug("群组信息写入缓存: groupId={}", groupId);
        } else {
            cacheNullMarker(key);
            log.debug("群组不存在，缓存空标记防穿透: groupId={}", groupId);
        }
        return group;
    }

    public void invalidateGroupCache(Long groupId, Long userId) {
        if (groupId != null) {
            String groupInfoKey = RedisKeyConstants.buildGroupInfoKey(groupId);
            redisUtil.delete(groupInfoKey);
            clearNullMarker(groupInfoKey);
            String groupMembersKey = RedisKeyConstants.buildGroupMembersKey(groupId);
            redisUtil.delete(groupMembersKey);
            log.debug("群组缓存已失效（含空标记）: groupId={}", groupId);
        }
        if (userId != null) {
            String userGroupsKey = RedisKeyConstants.buildGroupUserListKey(userId);
            redisUtil.delete(userGroupsKey);
            log.debug("用户群组列表缓存已失效: userId={}", userId);
        }
    }

    // ========== 在线状态管理 ==========

    public void setUserOnline(Long userId, String sessionId) {
        if (userId == null || sessionId == null) {
            return;
        }
        String onlineKey = RedisKeyConstants.buildUserOnlineKey(userId);
        redisUtil.setString(onlineKey, "1", 5 * 60);
        String sessionKey = RedisKeyConstants.buildUserSessionKey(userId);
        redisUtil.setString(sessionKey, sessionId, 5 * 60);
        log.debug("用户上线: userId={}, sessionId={}", userId, sessionId);
    }

    public void setUserOffline(Long userId) {
        if (userId == null) {
            return;
        }
        String onlineKey = RedisKeyConstants.buildUserOnlineKey(userId);
        String sessionKey = RedisKeyConstants.buildUserSessionKey(userId);
        redisUtil.delete(onlineKey, sessionKey);
        log.debug("用户离线: userId={}", userId);
    }

    public boolean isUserOnline(Long userId) {
        if (userId == null) {
            return false;
        }
        String key = RedisKeyConstants.buildUserOnlineKey(userId);
        return redisUtil.hasKey(key);
    }

    public String getUserSessionId(Long userId) {
        if (userId == null) {
            return null;
        }
        String key = RedisKeyConstants.buildUserSessionKey(userId);
        return redisUtil.getString(key);
    }

    public void renewUserOnline(Long userId) {
        if (userId == null) {
            return;
        }
        String onlineKey = RedisKeyConstants.buildUserOnlineKey(userId);
        String sessionKey = RedisKeyConstants.buildUserSessionKey(userId);
        redisUtil.expire(onlineKey, 5 * 60);
        redisUtil.expire(sessionKey, 5 * 60);
    }

    // ========== 空结果缓存防穿透 ==========

    private String buildNullMarkerKey(String originalKey) {
        return originalKey + ":null";
    }

    private boolean isNullCacheMarker(String originalKey) {
        String nullKey = buildNullMarkerKey(originalKey);
        String marker = redisUtil.getString(nullKey);
        return NULL_CACHE_MARKER.equals(marker);
    }

    private void cacheNullMarker(String originalKey) {
        String nullKey = buildNullMarkerKey(originalKey);
        redisUtil.setString(nullKey, NULL_CACHE_MARKER, NULL_CACHE_EXPIRE_SECONDS);
    }

    private void clearNullMarker(String originalKey) {
        String nullKey = buildNullMarkerKey(originalKey);
        redisUtil.delete(nullKey);
    }
}
