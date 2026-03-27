package com.xiao.yu.social.cache;

import com.xiao.yu.framework.utils.RedisUtil;
import com.xiao.yu.social.entity.Friend;
import com.xiao.yu.social.mapper.FriendMapper;
import com.xiao.yu.social.vo.FriendVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 好友缓存服务
 */
@Service
@Slf4j
public class FriendCacheService {
    
    @Autowired
    private RedisUtil redisUtil;
    
    @Autowired
    private FriendMapper friendMapper;
    
    private static final String FRIEND_LIST_KEY = "im:friend:vo-list:";
    private static final long CACHE_EXPIRE = 1800;
    
    public List<FriendVO> getFriendListWithCache(Long userId) {
        String key = FRIEND_LIST_KEY + userId;
        try {
            Object cached = redisUtil.get(key);
            if (cached instanceof List) {
                @SuppressWarnings("unchecked")
                List<FriendVO> result = (List<FriendVO>) cached;
                log.debug("从缓存获取好友列表: userId={}, size={}", userId, result.size());
                return result;
            }
        } catch (Exception e) {
            log.warn("从缓存获取好友列表失败: userId={}", userId, e);
        }
        List<Friend> friends = friendMapper.selectFriendsWithInfo(userId);
        List<FriendVO> result = friends.stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());
        try {
            redisUtil.set(key, result, CACHE_EXPIRE);
            log.debug("好友列表已缓存: userId={}, size={}", userId, result.size());
        } catch (Exception e) {
            log.warn("缓存好友列表失败: userId={}", userId, e);
        }
        return result;
    }
    
    public void invalidateFriendList(Long... userIds) {
        for (Long userId : userIds) {
            String key = FRIEND_LIST_KEY + userId;
            try {
                redisUtil.delete(key);
                log.debug("清除好友列表缓存: userId={}", userId);
            } catch (Exception e) {
                log.warn("清除好友列表缓存失败: userId={}", userId, e);
            }
        }
    }
    
    private FriendVO convertToVO(Friend friend) {
        FriendVO vo = new FriendVO();
        vo.setFriendId(friend.getFriendId());
        vo.setRemark(friend.getRemark());
        vo.setCreateTime(friend.getCreateTime());
        vo.setNickname(friend.getNickname());
        vo.setAvatarUrl(friend.getAvatarUrl());
        vo.setAvatarColor(friend.getAvatarColor());
        vo.setSignature("这个人很懒，什么都没写");
        vo.setIsOnline(false);
        return vo;
    }
}
