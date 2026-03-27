package com.xiao.yu.chat.websocket.handler;

import com.fasterxml.jackson.databind.JsonNode;
import com.xiao.yu.social.entity.Friend;
import com.xiao.yu.social.entity.FriendRequest;
import com.xiao.yu.social.mapper.FriendMapper;
import com.xiao.yu.social.mapper.FriendRequestMapper;
import com.xiao.yu.chat.websocket.MessageHandler;
import com.xiao.yu.chat.websocket.WebSocketMessageSender;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;

/**
 * 好友请求消息处理器
 * 
 * 处理好友请求相关操作：
 * 1. 发送好友请求
 * 2. 接受好友请求
 * 3. 拒绝好友请求
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FriendRequestMessageHandler implements MessageHandler {
    
    private final FriendRequestMapper friendRequestMapper;
    private final FriendMapper friendMapper;
    private final WebSocketMessageSender messageSender;
    
    @Override
    public void handle(Long userId, JsonNode payload) {
        try {
            // 解析操作类型
            JsonNode actionNode = payload.get("action");
            if (actionNode == null) {
                log.warn("好友请求消息缺少 action 字段: userId={}", userId);
                return;
            }
            
            String action = actionNode.asText();
            
            switch (action) {
                case "SEND":
                    handleSendRequest(userId, payload);
                    break;
                case "ACCEPT":
                    handleAcceptRequest(userId, payload);
                    break;
                case "REJECT":
                    handleRejectRequest(userId, payload);
                    break;
                default:
                    log.warn("未知的好友请求操作: action={}, userId={}", action, userId);
            }
        } catch (Exception e) {
            log.error("处理好友请求失败: userId={}", userId, e);
        }
    }
    
    /**
     * 处理发送好友请求
     * 注意：方法改为 public 以确保 @Transactional 通过 Spring AOP 代理生效
     */
    @Transactional(rollbackFor = Exception.class)
    public void handleSendRequest(Long fromUserId, JsonNode payload) {
        JsonNode toUserIdNode = payload.get("toUserId");
        JsonNode messageNode = payload.get("message");
        
        if (toUserIdNode == null) {
            log.warn("发送好友请求缺少 toUserId: fromUserId={}", fromUserId);
            return;
        }
        
        Long toUserId = toUserIdNode.asLong();
        String message = messageNode != null ? messageNode.asText() : "";
        
        // 检查是否已经是好友
        if (friendMapper.isFriend(fromUserId, toUserId)) {
            log.warn("已经是好友关系: fromUserId={}, toUserId={}", fromUserId, toUserId);
            return;
        }
        
        // 检查是否已存在待处理的请求
        if (friendRequestMapper.existsPendingRequest(fromUserId, toUserId)) {
            log.warn("已存在待处理的好友请求: fromUserId={}, toUserId={}", fromUserId, toUserId);
            return;
        }
        
        // 创建好友请求
        FriendRequest request = new FriendRequest();
        request.setFromUserId(fromUserId);
        request.setToUserId(toUserId);
        request.setMessage(message);
        request.setStatus(0); // 待处理
        
        friendRequestMapper.insert(request);
        
        log.info("好友请求已创建: id={}, from={}, to={}", request.getId(), fromUserId, toUserId);
        
        // 推送通知给目标用户
        Map<String, Object> notificationPayload = new HashMap<>();
        notificationPayload.put("type", "FRIEND_REQUEST");
        notificationPayload.put("requestId", request.getId());
        notificationPayload.put("fromUserId", fromUserId);
        notificationPayload.put("message", message);
        
        messageSender.sendToUser(toUserId, "FRIEND_REQ", notificationPayload);
    }
    
    /**
     * 处理接受好友请求
     */
    @Transactional(rollbackFor = Exception.class)
    public void handleAcceptRequest(Long userId, JsonNode payload) {
        JsonNode requestIdNode = payload.get("requestId");
        
        if (requestIdNode == null) {
            log.warn("接受好友请求缺少 requestId: userId={}", userId);
            return;
        }
        
        Long requestId = requestIdNode.asLong();
        
        // 查询好友请求
        FriendRequest request = friendRequestMapper.selectById(requestId);
        if (request == null) {
            log.warn("好友请求不存在: requestId={}", requestId);
            return;
        }
        
        // 验证是否为接收者
        if (!request.getToUserId().equals(userId)) {
            log.warn("无权接受此好友请求: requestId={}, userId={}", requestId, userId);
            return;
        }
        
        // 验证请求状态
        if (request.getStatus() != 0) {
            log.warn("好友请求已处理: requestId={}, status={}", requestId, request.getStatus());
            return;
        }
        
        // 更新请求状态
        request.setStatus(1); // 已同意
        friendRequestMapper.updateById(request);
        
        // 创建双向好友关系
        Friend friend1 = new Friend();
        friend1.setUserId(request.getFromUserId());
        friend1.setFriendId(request.getToUserId());
        friend1.setStatus(1); // 已好友
        friendMapper.insert(friend1);
        
        Friend friend2 = new Friend();
        friend2.setUserId(request.getToUserId());
        friend2.setFriendId(request.getFromUserId());
        friend2.setStatus(1); // 已好友
        friendMapper.insert(friend2);
        
        log.info("好友请求已接受: requestId={}, from={}, to={}", 
                requestId, request.getFromUserId(), request.getToUserId());
        
        // 推送通知给请求发送者
        Map<String, Object> notificationPayload = new HashMap<>();
        notificationPayload.put("type", "FRIEND_ACCEPTED");
        notificationPayload.put("userId", userId);
        
        messageSender.sendToUser(request.getFromUserId(), "FRIEND_REQ", notificationPayload);
    }
    
    /**
     * 处理拒绝好友请求
     */
    @Transactional(rollbackFor = Exception.class)
    public void handleRejectRequest(Long userId, JsonNode payload) {
        JsonNode requestIdNode = payload.get("requestId");
        
        if (requestIdNode == null) {
            log.warn("拒绝好友请求缺少 requestId: userId={}", userId);
            return;
        }
        
        Long requestId = requestIdNode.asLong();
        
        // 查询好友请求
        FriendRequest request = friendRequestMapper.selectById(requestId);
        if (request == null) {
            log.warn("好友请求不存在: requestId={}", requestId);
            return;
        }
        
        // 验证是否为接收者
        if (!request.getToUserId().equals(userId)) {
            log.warn("无权拒绝此好友请求: requestId={}, userId={}", requestId, userId);
            return;
        }
        
        // 验证请求状态
        if (request.getStatus() != 0) {
            log.warn("好友请求已处理: requestId={}, status={}", requestId, request.getStatus());
            return;
        }
        
        // 更新请求状态
        request.setStatus(2); // 已拒绝
        friendRequestMapper.updateById(request);
        
        log.info("好友请求已拒绝: requestId={}, from={}, to={}", 
                requestId, request.getFromUserId(), request.getToUserId());
        
        // 可选：推送通知给请求发送者
        Map<String, Object> notificationPayload = new HashMap<>();
        notificationPayload.put("type", "FRIEND_REJECTED");
        notificationPayload.put("userId", userId);
        
        messageSender.sendToUser(request.getFromUserId(), "FRIEND_REQ", notificationPayload);
    }
    
    @Override
    public String getType() {
        return "FRIEND_REQ";
    }
}
