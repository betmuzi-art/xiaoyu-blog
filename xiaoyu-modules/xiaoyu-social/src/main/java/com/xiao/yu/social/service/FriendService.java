package com.xiao.yu.social.service;

import com.xiao.yu.social.vo.FriendRequestVO;
import com.xiao.yu.social.vo.FriendVO;

import java.util.List;

/**
 * 好友服务接口
 * 提供好友管理相关的业务操作
 */
public interface FriendService {
    
    /**
     * 获取好友列表
     * @param userId 用户ID
     * @return 好友列表
     */
    List<FriendVO> getFriendList(Long userId);
    
    /**
     * 发送好友请求
     * @param fromUserId 发送者ID
     * @param toUserId 接收者ID
     * @param message 请求消息
     * @return 是否发送成功
     */
    boolean sendFriendRequest(Long fromUserId, Long toUserId, String message);
    
    /**
     * 获取收到的好友请求列表
     * @param userId 用户ID
     * @return 好友请求列表
     */
    List<FriendRequestVO> getReceivedRequests(Long userId);
    
    /**
     * 获取发送的好友请求列表
     * @param userId 用户ID
     * @return 好友请求列表
     */
    List<FriendRequestVO> getSentRequests(Long userId);
    
    /**
     * 接受好友请求
     * @param requestId 请求ID
     * @param userId 用户ID
     * @return 是否接受成功
     */
    boolean acceptFriendRequest(Long requestId, Long userId);
    
    /**
     * 拒绝好友请求
     * @param requestId 请求ID
     * @param userId 用户ID
     * @return 是否拒绝成功
     */
    boolean rejectFriendRequest(Long requestId, Long userId);
    
    /**
     * 删除好友
     * @param userId 用户ID
     * @param friendId 好友ID
     * @return 是否删除成功
     */
    boolean deleteFriend(Long userId, Long friendId);
    
    /**
     * 检查是否为好友关系
     * @param userId 用户ID
     * @param friendId 好友ID
     * @return 是否为好友
     */
    boolean isFriend(Long userId, Long friendId);
    
    /**
     * 获取待处理的好友请求数量
     * @param userId 用户ID
     * @return 待处理请求数量
     */
    int getPendingRequestCount(Long userId);
}
