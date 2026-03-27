package com.xiao.yu.social.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.xiao.yu.common.enums.ErrorCode;
import com.xiao.yu.common.exception.BusinessException;
import com.xiao.yu.common.utils.ValidationUtils;
import com.xiao.yu.social.entity.Friend;
import com.xiao.yu.social.entity.FriendRequest;
import com.xiao.yu.user.entity.User;
import com.xiao.yu.social.enums.FriendRequestStatus;
import com.xiao.yu.social.enums.FriendStatus;
import com.xiao.yu.social.mapper.FriendMapper;
import com.xiao.yu.social.mapper.FriendRequestMapper;
import com.xiao.yu.user.mapper.UserMapper;
import com.xiao.yu.social.vo.FriendRequestVO;
import com.xiao.yu.social.vo.FriendVO;
import com.xiao.yu.social.service.FriendService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 好友服务实现类
 */
@Slf4j
@Service
public class FriendServiceImpl implements FriendService {
    
    private final FriendMapper friendMapper;
    private final FriendRequestMapper friendRequestMapper;
    private final UserMapper userMapper;

    public FriendServiceImpl(FriendMapper friendMapper,
                             FriendRequestMapper friendRequestMapper,
                             UserMapper userMapper) {
        this.friendMapper = friendMapper;
        this.friendRequestMapper = friendRequestMapper;
        this.userMapper = userMapper;
    }
    
    @Override
    public List<FriendVO> getFriendList(Long userId) {
        ValidationUtils.validateUserId(userId);
        log.debug("获取好友列表: userId={}", userId);
        List<Friend> friends = friendMapper.selectFriendsWithInfo(userId);
        return friends.stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean sendFriendRequest(Long fromUserId, Long toUserId, String message) {
        ValidationUtils.validateUserId(fromUserId);
        ValidationUtils.validateUserId(toUserId);
        ValidationUtils.validateNotSame(fromUserId, toUserId, "不能给自己发送好友请求");
        ValidationUtils.validateLength(message, 200, "消息");
        log.info("发送好友请求: from={}, to={}", fromUserId, toUserId);
        User toUser = userMapper.selectById(toUserId);
        if (toUser == null) {
            log.warn("目标用户不存在: toUserId={}", toUserId);
            throw new IllegalArgumentException("目标用户不存在");
        }
        if (friendMapper.isFriend(fromUserId, toUserId)) {
            log.warn("已经是好友关系: from={}, to={}", fromUserId, toUserId);
            throw new IllegalStateException("你们已经是好友了");
        }
        if (friendRequestMapper.existsPendingRequest(fromUserId, toUserId)) {
            log.warn("已存在待处理的好友申请: from={}, to={}", fromUserId, toUserId);
            throw new IllegalStateException("请求已发送，请勿重复申请");
        }
        if (friendRequestMapper.existsPendingRequest(toUserId, fromUserId)) {
            log.warn("对方已向你发送过好友申请: from={}, to={}", fromUserId, toUserId);
            throw new IllegalStateException("对方已向你发送过好友申请，请先处理");
        }
        FriendRequest request = new FriendRequest();
        request.setFromUserId(fromUserId);
        request.setToUserId(toUserId);
        request.setMessage(message != null ? message : "我想加你为好友");
        request.setStatus(FriendRequestStatus.PENDING.getValue());
        request.setCreateTime(LocalDateTime.now());
        request.setUpdateTime(LocalDateTime.now());
        int inserted = friendRequestMapper.insert(request);
        if (inserted > 0) {
            log.info("好友申请创建成功: requestId={}", request.getId());
            // TODO: 后续通过 Spring Event 通知 chat 模块发送好友请求通知
            return true;
        }
        log.error("好友申请创建失败: from={}, to={}", fromUserId, toUserId);
        throw new BusinessException(ErrorCode.FRIEND_NOT_FOUND, "好友申请创建失败");
    }
    
    @Override
    public List<FriendRequestVO> getReceivedRequests(Long userId) {
        ValidationUtils.validateUserId(userId);
        log.debug("获取收到的好友请求: userId={}", userId);
        List<FriendRequest> requests = friendRequestMapper.selectReceivedRequests(userId);
        return convertRequestsToVOBatch(requests);
    }

    @Override
    public List<FriendRequestVO> getSentRequests(Long userId) {
        ValidationUtils.validateUserId(userId);
        log.debug("获取发送的好友请求: userId={}", userId);
        List<FriendRequest> requests = friendRequestMapper.selectSentRequests(userId);
        return convertRequestsToVOBatch(requests);
    }

    /**
     * 批量转换好友请求为 VO，避免 N+1 查询
     */
    private List<FriendRequestVO> convertRequestsToVOBatch(List<FriendRequest> requests) {
        if (requests.isEmpty()) return new java.util.ArrayList<>();

        // 批量查询用户信息
        List<Long> userIds = requests.stream()
                .map(FriendRequest::getFromUserId)
                .distinct()
                .collect(Collectors.toList());
        java.util.Map<Long, User> userMap = userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u));

        return requests.stream()
                .map(request -> convertRequestToVO(request, userMap))
                .collect(Collectors.toList());
    }
    
    private void doAcceptFriendRequest(FriendRequest request) {
        request.setStatus(FriendRequestStatus.ACCEPTED.getValue());
        request.setUpdateTime(LocalDateTime.now());
        friendRequestMapper.updateById(request);
        Friend friendAB = new Friend();
        friendAB.setUserId(request.getFromUserId());
        friendAB.setFriendId(request.getToUserId());
        friendAB.setStatus(FriendStatus.ACCEPTED.getValue());
        friendAB.setCreateTime(LocalDateTime.now());
        friendAB.setUpdateTime(LocalDateTime.now());
        friendMapper.insert(friendAB);
        Friend friendBA = new Friend();
        friendBA.setUserId(request.getToUserId());
        friendBA.setFriendId(request.getFromUserId());
        friendBA.setStatus(FriendStatus.ACCEPTED.getValue());
        friendBA.setCreateTime(LocalDateTime.now());
        friendBA.setUpdateTime(LocalDateTime.now());
        friendMapper.insert(friendBA);
        log.info("好友关系创建成功: user1={}, user2={}", request.getFromUserId(), request.getToUserId());
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean acceptFriendRequest(Long requestId, Long userId) {
        ValidationUtils.validateId(requestId, "请求ID");
        ValidationUtils.validateUserId(userId);
        log.info("接受好友请求: requestId={}, userId={}", requestId, userId);
        FriendRequest request = friendRequestMapper.selectById(requestId);
        if (request == null) {
            log.warn("好友申请不存在: requestId={}", requestId);
            throw new IllegalArgumentException("好友申请不存在");
        }
        if (!request.getToUserId().equals(userId)) {
            log.warn("无权接受此好友申请: requestId={}, userId={}", requestId, userId);
            throw new IllegalStateException("无权接受此好友申请");
        }
        if (request.getStatus() != FriendRequestStatus.PENDING.getValue()) {
            log.warn("好友申请已处理: requestId={}, status={}", requestId, request.getStatus());
            throw new IllegalStateException("该申请已处理");
        }
        doAcceptFriendRequest(request);
        // TODO: 后续通过 Spring Event 通知 chat 模块清除缓存和发送通知
        return true;
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean rejectFriendRequest(Long requestId, Long userId) {
        ValidationUtils.validateId(requestId, "请求ID");
        ValidationUtils.validateUserId(userId);
        log.info("拒绝好友请求: requestId={}, userId={}", requestId, userId);
        FriendRequest request = friendRequestMapper.selectById(requestId);
        if (request == null) {
            log.warn("好友申请不存在: requestId={}", requestId);
            throw new IllegalArgumentException("好友申请不存在");
        }
        if (!request.getToUserId().equals(userId)) {
            log.warn("无权拒绝此好友申请: requestId={}, userId={}", requestId, userId);
            throw new IllegalStateException("无权拒绝此好友申请");
        }
        if (request.getStatus() != FriendRequestStatus.PENDING.getValue()) {
            log.warn("好友申请已处理: requestId={}, status={}", requestId, request.getStatus());
            throw new IllegalStateException("该申请已处理");
        }
        request.setStatus(FriendRequestStatus.REJECTED.getValue());
        request.setUpdateTime(LocalDateTime.now());
        int updated = friendRequestMapper.updateById(request);
        if (updated > 0) {
            log.info("好友申请已拒绝: requestId={}", requestId);
            return true;
        }
        log.error("拒绝好友申请失败: requestId={}", requestId);
        throw new BusinessException(ErrorCode.FRIEND_NOT_FOUND, "拒绝好友申请失败");
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteFriend(Long userId, Long friendId) {
        ValidationUtils.validateUserId(userId);
        ValidationUtils.validateUserId(friendId);
        ValidationUtils.validateNotSame(userId, friendId, "不能删除自己");
        log.info("删除好友: userId={}, friendId={}", userId, friendId);
        if (!friendMapper.isFriend(userId, friendId)) {
            log.warn("不是好友关系，无法删除: userId={}, friendId={}", userId, friendId);
            throw new IllegalStateException("你们不是好友关系");
        }
        QueryWrapper<Friend> wrapperAB = new QueryWrapper<>();
        wrapperAB.eq("user_id", userId)
                .eq("friend_id", friendId)
                .eq("status", FriendStatus.ACCEPTED.getValue());
        int deletedAB = friendMapper.delete(wrapperAB);
        QueryWrapper<Friend> wrapperBA = new QueryWrapper<>();
        wrapperBA.eq("user_id", friendId)
                .eq("friend_id", userId)
                .eq("status", FriendStatus.ACCEPTED.getValue());
        int deletedBA = friendMapper.delete(wrapperBA);
        log.info("好友关系已删除: userId={}, friendId={}, deletedAB={}, deletedBA={}", 
                userId, friendId, deletedAB, deletedBA);
        return deletedAB > 0 || deletedBA > 0;
    }
    
    @Override
    public boolean isFriend(Long userId, Long friendId) {
        return friendMapper.isFriend(userId, friendId);
    }
    
    @Override
    public int getPendingRequestCount(Long userId) {
        ValidationUtils.validateUserId(userId);
        log.debug("获取未处理的好友申请数量: userId={}", userId);
        QueryWrapper<FriendRequest> wrapper = new QueryWrapper<>();
        wrapper.eq("to_user_id", userId)
               .eq("status", FriendRequestStatus.PENDING.getValue());
        Long count = friendRequestMapper.selectCount(wrapper);
        log.debug("未处理的好友申请数量: userId={}, count={}", userId, count);
        return count != null ? count.intValue() : 0;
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
        vo.setIsOnline(false); // TODO: 后续通过注入 chat 模块的 OnlineStatusService 接口查询在线状态
        return vo;
    }
    
    private FriendRequestVO convertRequestToVO(FriendRequest request, java.util.Map<Long, User> userMap) {
        FriendRequestVO vo = new FriendRequestVO();
        vo.setId(request.getId());
        vo.setFromUserId(request.getFromUserId());
        vo.setMessage(request.getMessage());
        vo.setStatus(request.getStatus());
        vo.setCreateTime(request.getCreateTime());
        User fromUser = userMap.get(request.getFromUserId());
        if (fromUser != null) {
            vo.setFromUserNickname(fromUser.getNickname());
            vo.setFromUserAvatarUrl(fromUser.getAvatarUrl());
            vo.setFromUserAvatarColor(fromUser.getAvatarColor());
        }
        return vo;
    }
}
