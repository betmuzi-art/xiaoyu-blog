package com.xiao.yu.chat.async;

import com.xiao.yu.chat.entity.ChatMessage;
import com.xiao.yu.chat.entity.ChatSession;
import com.xiao.yu.chat.mapper.ChatMessageMapper;
import com.xiao.yu.chat.mapper.ChatSessionMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * 异步消息服务
 */
@Slf4j
@Service
public class AsyncMessageService {

    @Autowired
    private ChatMessageMapper chatMessageMapper;

    @Autowired
    private ChatSessionMapper chatSessionMapper;

    @Async("messageAsyncExecutor")
    @Transactional(rollbackFor = Exception.class)
    public CompletableFuture<Long> saveMessageAsync(ChatMessage message) {
        try {
            long startTime = System.currentTimeMillis();
            chatMessageMapper.insert(message);
            long endTime = System.currentTimeMillis();
            log.debug("异步保存消息成功: messageId={}, 耗时={}ms", message.getId(), endTime - startTime);
            return CompletableFuture.completedFuture(message.getId());
        } catch (Exception e) {
            log.error("异步保存消息失败: senderId={}, receiverId={}, content={}", 
                    message.getSenderId(), message.getReceiverId(), message.getContent(), e);
            return CompletableFuture.failedFuture(e);
        }
    }

    @Async("sessionUpdateExecutor")
    @Transactional(rollbackFor = Exception.class)
    public CompletableFuture<Void> updateSessionAsync(Long userId, Long targetId, String sessionType, 
                                                       ChatMessage message, boolean incrementUnread) {
        try {
            long startTime = System.currentTimeMillis();
            ChatSession session = chatSessionMapper.selectSession(userId, targetId, sessionType);
            if (session == null) {
                session = new ChatSession();
                session.setUserId(userId);
                session.setTargetId(targetId);
                session.setSessionType(sessionType);
                session.setLastMessageId(message.getId());
                session.setLastMessageContent(truncateContent(message.getContent()));
                session.setLastMessageTime(message.getCreateTime());
                session.setUnreadCount(incrementUnread ? 1 : 0);
                session.setIsTop(false);
                session.setIsMuted(false);
                chatSessionMapper.insert(session);
                log.debug("异步创建会话成功: userId={}, targetId={}, sessionType={}", userId, targetId, sessionType);
            } else {
                session.setLastMessageId(message.getId());
                session.setLastMessageContent(truncateContent(message.getContent()));
                session.setLastMessageTime(message.getCreateTime());
                if (incrementUnread) {
                    session.setUnreadCount(session.getUnreadCount() + 1);
                }
                chatSessionMapper.updateById(session);
                log.debug("异步更新会话成功: sessionId={}, unreadCount={}", session.getId(), session.getUnreadCount());
            }
            long endTime = System.currentTimeMillis();
            log.debug("会话更新完成: userId={}, targetId={}, 耗时={}ms", userId, targetId, endTime - startTime);
            return CompletableFuture.completedFuture(null);
        } catch (Exception e) {
            log.error("异步更新会话失败: userId={}, targetId={}, sessionType={}", 
                    userId, targetId, sessionType, e);
            return CompletableFuture.failedFuture(e);
        }
    }

    @Async("sessionUpdateExecutor")
    @Transactional(rollbackFor = Exception.class)
    public CompletableFuture<Void> batchUpdateSessionAsync(Iterable<Long> userIds, Long groupId, 
                                                            ChatMessage message, Long senderIdToExclude) {
        try {
            long startTime = System.currentTimeMillis();
            List<ChatSession> sessions = new ArrayList<>();
            java.time.LocalDateTime now = java.time.LocalDateTime.now();
            int count = 0;
            for (Object userIdObj : (Iterable<?>) userIds) {
                Long userId = userIdObj instanceof Number 
                    ? ((Number) userIdObj).longValue() 
                    : (Long) userIdObj;
                boolean incrementUnread = !isSameUserId(userIdObj, senderIdToExclude);
                ChatSession session = new ChatSession();
                session.setUserId(userId);
                session.setTargetId(groupId);
                session.setSessionType("GROUP");
                session.setLastMessageId(message.getId());
                session.setLastMessageTime(message.getCreateTime());
                session.setLastMessageContent(truncateContent(message.getContent()));
                session.setUnreadCount(incrementUnread ? 1 : 0);
                session.setIsTop(false);
                session.setIsMuted(false);
                session.setCreateTime(now);
                session.setUpdateTime(now);
                sessions.add(session);
                count++;
            }
            if (!sessions.isEmpty()) {
                int affected = chatSessionMapper.batchInsertOrUpdate(sessions);
                log.debug("批量更新会话成功: groupId={}, affected={}", groupId, affected);
            }
            long endTime = System.currentTimeMillis();
            log.debug("批量更新会话完成: groupId={}, memberCount={}, 耗时={}ms", 
                    groupId, count, endTime - startTime);
            return CompletableFuture.completedFuture(null);
        } catch (Exception e) {
            log.error("批量更新会话失败: groupId={}", groupId, e);
            return CompletableFuture.failedFuture(e);
        }
    }

    @Async("messageAsyncExecutor")
    @Transactional(rollbackFor = Exception.class)
    public CompletableFuture<Long> saveGroupMessageAsync(ChatMessage message, Iterable<Long> memberIds) {
        try {
            long startTime = System.currentTimeMillis();
            chatMessageMapper.insert(message);
            log.debug("群聊消息已保存: messageId={}, groupId={}", message.getId(), message.getReceiverId());
            batchUpdateSessionAsync(memberIds, message.getReceiverId(), message, message.getSenderId());
            long endTime = System.currentTimeMillis();
            log.debug("群聊消息处理完成: messageId={}, 耗时={}ms", message.getId(), endTime - startTime);
            return CompletableFuture.completedFuture(message.getId());
        } catch (Exception e) {
            log.error("异步保存群聊消息失败: senderId={}, groupId={}", 
                    message.getSenderId(), message.getReceiverId(), e);
            return CompletableFuture.failedFuture(e);
        }
    }

    private String truncateContent(String content) {
        if (content == null) {
            return "";
        }
        return content.length() > 50 ? content.substring(0, 50) + "..." : content;
    }
    
    private boolean isSameUserId(Object userId1, Object userId2) {
        if (userId1 == null || userId2 == null) {
            return false;
        }
        if (userId1 instanceof Number && userId2 instanceof Number) {
            return ((Number) userId1).longValue() == ((Number) userId2).longValue();
        }
        return userId1.equals(userId2);
    }
}
