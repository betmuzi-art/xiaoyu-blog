package com.xiao.yu.chat.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiao.yu.chat.entity.ChatMessage;
import com.xiao.yu.chat.entity.ChatSession;
import com.xiao.yu.social.entity.Group;
import com.xiao.yu.social.entity.GroupMember;
import com.xiao.yu.social.entity.GroupMessageRead;
import com.xiao.yu.user.entity.User;
import com.xiao.yu.chat.mapper.ChatMessageMapper;
import com.xiao.yu.chat.mapper.ChatSessionMapper;
import com.xiao.yu.social.mapper.GroupMapper;
import com.xiao.yu.social.mapper.GroupMemberMapper;
import com.xiao.yu.social.mapper.GroupMessageReadMapper;
import com.xiao.yu.user.mapper.UserMapper;
import com.xiao.yu.chat.vo.ChatMessageVO;
import com.xiao.yu.chat.vo.ChatSessionVO;
import com.xiao.yu.common.utils.HtmlUtils;
import com.xiao.yu.common.utils.SafeUrlUtils;
import com.xiao.yu.social.vo.GroupMessageReadVO;
import com.xiao.yu.chat.service.ChatService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Chat service implementation.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChatServiceImpl implements ChatService {

    private static final int DEFAULT_PAGE_SIZE = 50;
    private static final int MAX_PAGE_SIZE = 200;

    private final ChatMessageMapper chatMessageMapper;
    private final ChatSessionMapper chatSessionMapper;
    private final UserMapper userMapper;
    private final GroupMessageReadMapper groupMessageReadMapper;
    private final GroupMapper groupMapper;
    private final GroupMemberMapper groupMemberMapper;
    
    @Override
    public List<ChatMessageVO> getPrivateChatHistory(Long userId, Long friendId, Integer page, Integer size) {
        log.info("Get private chat history: userId={}, friendId={}, page={}, size={}", userId, friendId, page, size);
        int pageNo = normalizePage(page);
        int pageSize = normalizeSize(size);
        int offset = (pageNo - 1) * pageSize;
        List<ChatMessage> messages = chatMessageMapper.selectPrivateMessages(userId, friendId, offset, pageSize);
        if (messages.isEmpty()) {
            return new ArrayList<>();
        }
        Set<Long> userIds = messages.stream()
                .map(ChatMessage::getSenderId)
                .collect(Collectors.toSet());
        Map<Long, User> userMap = userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
        return messages.stream()
                .map(msg -> convertToVO(msg, userMap))
                .collect(Collectors.toList());
    }
    
    @Override
    public List<ChatMessageVO> getGroupChatHistory(Long userId, Long groupId, Integer page, Integer size) {
        log.info("Get group chat history: userId={}, groupId={}, page={}, size={}", userId, groupId, page, size);
        int pageNo = normalizePage(page);
        int pageSize = normalizeSize(size);
        int offset = (pageNo - 1) * pageSize;
        List<ChatMessage> messages = chatMessageMapper.selectGroupMessages(groupId, offset, pageSize);
        if (messages.isEmpty()) {
            return new ArrayList<>();
        }
        Set<Long> userIds = messages.stream()
                .map(ChatMessage::getSenderId)
                .collect(Collectors.toSet());
        Map<Long, User> userMap = userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
        List<Long> messageIds = messages.stream()
                .map(ChatMessage::getId)
                .collect(Collectors.toList());
        Map<Long, Integer> readCountMap = new HashMap<>();
        if (!messageIds.isEmpty()) {
            List<Map<String, Object>> readCounts = groupMessageReadMapper.selectReadCountByMessageIdsExcludingSender(messageIds);
            for (Map<String, Object> item : readCounts) {
                Long messageId = ((Number) item.get("message_id")).longValue();
                Integer count = ((Number) item.get("read_count")).intValue();
                readCountMap.put(messageId, count);
            }
        }
        Set<Long> userReadMessageIdSet = new HashSet<>();
        if (!messageIds.isEmpty()) {
            userReadMessageIdSet = new HashSet<>(groupMessageReadMapper.selectUserReadMessageIds(messageIds, userId));
        }
        Long totalMembersLong = groupMemberMapper.selectCount(
            new LambdaQueryWrapper<GroupMember>()
                .eq(GroupMember::getGroupId, groupId)
        );
        int totalMembers = totalMembersLong != null ? totalMembersLong.intValue() : 0;
        final Set<Long> finalUserReadMessageIdSet = userReadMessageIdSet;
        return messages.stream()
                .map(message -> {
                    ChatMessageVO vo = convertToVO(message, userMap);
                    vo.setReadCount(readCountMap.getOrDefault(message.getId(), 0));
                    vo.setTotalCount(Math.max(0, totalMembers - 1));
                    vo.setHasRead(finalUserReadMessageIdSet.contains(message.getId()));
                    return vo;
                })
                .collect(Collectors.toList());
    }
    
    @Override
    public List<ChatSessionVO> getChatSessions(Long userId) {
        log.info("Get chat sessions: userId={}", userId);
        List<ChatSession> sessions = chatSessionMapper.selectUserSessions(userId);
        if (sessions.isEmpty()) {
            return new ArrayList<>();
        }
        List<Long> privateTargetIds = sessions.stream()
                .filter(s -> "PRIVATE".equals(s.getSessionType()))
                .map(ChatSession::getTargetId)
                .collect(Collectors.toList());
        List<Long> groupTargetIds = sessions.stream()
                .filter(s -> "GROUP".equals(s.getSessionType()))
                .map(ChatSession::getTargetId)
                .collect(Collectors.toList());
        Map<Long, User> userMap = new HashMap<>();
        if (!privateTargetIds.isEmpty()) {
            userMap = userMapper.selectBatchIds(privateTargetIds).stream()
                    .collect(Collectors.toMap(User::getId, Function.identity()));
        }
        Map<Long, Group> groupMap = new HashMap<>();
        if (!groupTargetIds.isEmpty()) {
            groupMap = groupMapper.selectBatchIds(groupTargetIds).stream()
                    .collect(Collectors.toMap(Group::getId, Function.identity()));
        }
        final Map<Long, User> finalUserMap = userMap;
        final Map<Long, Group> finalGroupMap = groupMap;
        return sessions.stream().map(session -> {
            ChatSessionVO vo = new ChatSessionVO();
            vo.setId(session.getId());
            vo.setTargetId(session.getTargetId());
            vo.setSessionType(session.getSessionType());
            vo.setLastMessageContent(HtmlUtils.sanitizePlainText(session.getLastMessageContent()));
            vo.setLastMessageTime(session.getLastMessageTime());
            vo.setUnreadCount(session.getUnreadCount());
            vo.setIsTop(session.getIsTop());
            vo.setIsMuted(session.getIsMuted());
            if ("PRIVATE".equals(session.getSessionType())) {
                User friend = finalUserMap.get(session.getTargetId());
                if (friend != null) {
                    vo.setTargetName(friend.getNickname());
                    vo.setTargetAvatarUrl(SafeUrlUtils.normalizeHttpOrRelativeUrl(friend.getAvatarUrl()));
                    vo.setTargetAvatarColor(friend.getAvatarColor());
                }
            } else if ("GROUP".equals(session.getSessionType())) {
                Group group = finalGroupMap.get(session.getTargetId());
                if (group != null) {
                    vo.setTargetName(group.getName());
                    vo.setTargetAvatarUrl(SafeUrlUtils.normalizeHttpOrRelativeUrl(group.getAvatarUrl()));
                }
            }
            return vo;
        }).collect(Collectors.toList());
    }
    
    @Override
    public boolean markMessagesAsRead(Long userId, Long targetId, String sessionType) {
        log.info("Mark messages as read: userId={}, targetId={}, sessionType={}", userId, targetId, sessionType);
        try {
            if ("PRIVATE".equals(sessionType)) {
                List<ChatMessage> unreadMessages = chatMessageMapper.selectList(
                    new LambdaQueryWrapper<ChatMessage>()
                        .eq(ChatMessage::getSessionType, "PRIVATE")
                        .eq(ChatMessage::getSenderId, targetId)
                        .eq(ChatMessage::getReceiverId, userId)
                        .eq(ChatMessage::getIsRead, false)
                        .eq(ChatMessage::getIsDeleted, false)
                );
                if (!unreadMessages.isEmpty()) {
                    List<Long> messageIds = unreadMessages.stream()
                        .map(ChatMessage::getId)
                        .collect(Collectors.toList());
                    int updated = chatMessageMapper.markAsRead(messageIds);
                    log.info("已将 {} 条私聊消息标记为已读", updated);
                    return updated > 0;
                }
            } else if ("GROUP".equals(sessionType)) {
                List<Long> groupMessageIds = listGroupMessageIds(targetId);
                if (!groupMessageIds.isEmpty()) {
                    int updated = markGroupMessagesAsRead(groupMessageIds, targetId, userId);
                    log.info("已将 {} 条群聊消息标记为已读", updated);
                    return updated > 0;
                }
            }
            return true;
        } catch (Exception e) {
            log.error("标记消息已读失败", e);
            return false;
        }
    }
    
    @Override
    public boolean deleteSession(Long userId, Long sessionId) {
        log.info("Delete session: userId={}, sessionId={}", userId, sessionId);
        try {
            ChatSession session = chatSessionMapper.selectById(sessionId);
            if (session == null || !session.getUserId().equals(userId)) {
                log.warn("会话不存在或无权操作: sessionId={}, userId={}", sessionId, userId);
                return false;
            }
            int result = chatSessionMapper.deleteById(sessionId);
            return result > 0;
        } catch (Exception e) {
            log.error("删除会话失败", e);
            return false;
        }
    }
    
    @Override
    public boolean toggleSessionTop(Long userId, Long sessionId, Boolean isTop) {
        log.info("Toggle session top: userId={}, sessionId={}, isTop={}", userId, sessionId, isTop);
        try {
            ChatSession session = chatSessionMapper.selectById(sessionId);
            if (session == null || !session.getUserId().equals(userId)) {
                log.warn("会话不存在或无权切换置顶: sessionId={}, userId={}", sessionId, userId);
                return false;
            }
            session.setIsTop(isTop);
            session.setUpdateTime(LocalDateTime.now());
            int result = chatSessionMapper.updateById(session);
            return result > 0;
        } catch (Exception e) {
            log.error("切换会话置顶失败", e);
            return false;
        }
    }
    
    @Override
    public int getUnreadCount(Long userId, Long friendId) {
        log.info("Get unread count: userId={}, friendId={}", userId, friendId);
        try {
            int count = chatMessageMapper.countUnreadPrivateMessages(userId, friendId);
            log.info("Unread private message count: userId={}, friendId={}, count={}", userId, friendId, count);
            return count;
        } catch (Exception e) {
            log.error("获取未读数失败", e);
            return 0;
        }
    }
    
    @Override
    public boolean markGroupMessageAsRead(Long messageId, Long groupId, Long userId) {
        log.info("Mark group message as read: messageId={}, groupId={}, userId={}", messageId, groupId, userId);
        return markGroupMessagesAsRead(Collections.singletonList(messageId), groupId, userId) > 0;
    }
    
    @Override
    public int markGroupMessagesAsRead(List<Long> messageIds, Long groupId, Long userId) {
        log.info("Batch mark group messages as read: messageCount={}, groupId={}, userId={}",
                messageIds != null ? messageIds.size() : 0, groupId, userId);
        if (messageIds == null || messageIds.isEmpty()) {
            return 0;
        }
        List<Long> validMessageIds = filterValidGroupMessageIds(messageIds, groupId);
        if (validMessageIds.isEmpty()) {
            log.warn("No valid group messages found for batch mark: groupId={}, userId={}", groupId, userId);
            return 0;
        }
        List<Long> alreadyReadMessageIds = groupMessageReadMapper.selectList(
                new LambdaQueryWrapper<GroupMessageRead>()
                        .eq(GroupMessageRead::getUserId, userId)
                        .in(GroupMessageRead::getMessageId, validMessageIds)
        ).stream().map(GroupMessageRead::getMessageId).collect(Collectors.toList());
        Set<Long> alreadyReadSet = new HashSet<>(alreadyReadMessageIds);
        List<Long> unreadMessageIds = validMessageIds.stream()
                .filter(id -> !alreadyReadSet.contains(id))
                .distinct()
                .collect(Collectors.toList());
        if (unreadMessageIds.isEmpty()) {
            return validMessageIds.size();
        }
        LocalDateTime now = LocalDateTime.now();
        try {
            int affected = groupMessageReadMapper.batchInsertReads(unreadMessageIds, groupId, userId, now);
            int totalRead = alreadyReadSet.size() + unreadMessageIds.size();
            log.info("批量标记完成: totalRead={}/{}, affected={}", totalRead, validMessageIds.size(), affected);
            return totalRead;
        } catch (Exception e) {
            log.warn("Batch mark group messages as read failed: groupId={}, userId={}", groupId, userId, e);
            return alreadyReadSet.size();
        }
    }
    @Override
    public GroupMessageReadVO getGroupMessageReadStatus(Long messageId, boolean includeUserDetails) {
        log.info("Get group message read status: messageId={}, includeUserDetails={}", messageId, includeUserDetails);
        try {
            GroupMessageReadVO vo = new GroupMessageReadVO();
            vo.setMessageId(messageId);
            ChatMessage message = chatMessageMapper.selectById(messageId);
            if (message == null) {
                log.warn("查询消息已读状态时未找到消息: messageId={}", messageId);
                return null;
            }
            Long senderId = message.getSenderId();
            List<Long> allReadUserIds = groupMessageReadMapper.selectReadUserIds(messageId);
            List<Long> readUserIds = allReadUserIds.stream()
                    .filter(userId -> {
                        if (userId == null || senderId == null) return false;
                        if (userId instanceof Number && senderId instanceof Number) {
                            return ((Number) userId).longValue() != ((Number) senderId).longValue();
                        }
                        return !userId.equals(senderId);
                    })
                    .collect(Collectors.toList());
            vo.setReadUserIds(readUserIds);
            vo.setReadCount(readUserIds.size());
            vo.setTotalCount(0);
            if ("GROUP".equals(message.getSessionType())) {
                Long groupId = message.getReceiverId();
                Long totalMembersLong = groupMemberMapper.selectCount(
                    new LambdaQueryWrapper<GroupMember>()
                        .eq(GroupMember::getGroupId, groupId)
                );
                int totalMembers = totalMembersLong != null ? totalMembersLong.intValue() : 0;
                vo.setTotalCount(Math.max(0, totalMembers - 1));
            }
            if (includeUserDetails && !readUserIds.isEmpty()) {
                List<GroupMessageReadVO.ReadUserInfo> readUsers = new ArrayList<>();
                List<GroupMessageRead> readRecords = groupMessageReadMapper.selectList(
                        new LambdaQueryWrapper<GroupMessageRead>()
                            .eq(GroupMessageRead::getMessageId, messageId)
                            .ne(GroupMessageRead::getUserId, senderId)
                    );
                List<Long> userIdsToQuery = readRecords.stream()
                        .map(GroupMessageRead::getUserId)
                        .distinct()
                        .collect(Collectors.toList());
                Map<Long, User> userMap = userMapper.selectBatchIds(userIdsToQuery).stream()
                        .collect(Collectors.toMap(User::getId, Function.identity()));
                for (GroupMessageRead record : readRecords) {
                    User user = userMap.get(record.getUserId());
                    if (user != null) {
                        GroupMessageReadVO.ReadUserInfo userInfo = new GroupMessageReadVO.ReadUserInfo();
                        userInfo.setUserId(user.getId());
                        userInfo.setNickname(user.getNickname());
                        userInfo.setAvatarUrl(SafeUrlUtils.normalizeHttpOrRelativeUrl(user.getAvatarUrl()));
                        userInfo.setAvatarColor(user.getAvatarColor());
                        userInfo.setReadTime(record.getReadTime());
                        readUsers.add(userInfo);
                    }
                }
                vo.setReadUsers(readUsers);
            }
            return vo;
        } catch (Exception e) {
            log.error("获取群消息已读状态失败", e);
            return null;
        }
    }
    
    @Override
    public int getGroupUnreadCount(Long groupId, Long userId) {
        log.info("Get group unread count: groupId={}, userId={}", groupId, userId);
        try {
            int count = groupMessageReadMapper.countUnreadMessages(groupId, userId);
            log.info("Group unread message count: userId={}, groupId={}, count={}", userId, groupId, count);
            return count;
        } catch (Exception e) {
            log.error("获取群未读数失败", e);
            return 0;
        }
    }
    
    @Override
    public ChatMessageVO recallMessage(Long messageId, Long userId) {
        log.info("Recall message: messageId={}, userId={}", messageId, userId);
        try {
            ChatMessage message = chatMessageMapper.selectById(messageId);
            if (message == null) {
                log.warn("撤回消息时未找到消息: messageId={}", messageId);
                return null;
            }
            if (!message.getSenderId().equals(userId)) {
                log.warn("无权撤回消息: messageId={}, senderId={}, userId={}", messageId, message.getSenderId(), userId);
                return null;
            }
            if (Boolean.TRUE.equals(message.getIsRecalled())) {
                log.warn("Message already recalled: messageId={}", messageId);
                return null;
            }
            LocalDateTime now = LocalDateTime.now();
            LocalDateTime sendTime = message.getCreateTime();
            if (sendTime != null && Duration.between(sendTime, now).toMinutes() >= 2) {
                log.warn("Message is older than 2 minutes and cannot be recalled: messageId={}, sendTime={}", messageId, sendTime);
                return null;
            }
            message.setIsRecalled(true);
            chatMessageMapper.updateById(message);
            ChatMessageVO vo = convertToVO(message);
            vo.setIsRecalled(true);
            log.info("Recall message succeeded: messageId={}", messageId);
            return vo;
        } catch (Exception e) {
            log.error("撤回消息失败", e);
            return null;
        }
    }
    
    private ChatMessageVO convertToVO(ChatMessage message) {
        ChatMessageVO vo = new ChatMessageVO();
        vo.setId(message.getId());
        vo.setSenderId(message.getSenderId());
        vo.setReceiverId(message.getReceiverId());
        vo.setSessionType(message.getSessionType());
        vo.setContentType(message.getContentType());
        vo.setContent(HtmlUtils.sanitizePlainText(message.getContent()));
        vo.setIsRead(message.getIsRead());
        vo.setIsRecalled(message.getIsRecalled());
        vo.setCreateTime(message.getCreateTime());
        User sender = userMapper.selectById(message.getSenderId());
        if (sender != null) {
            vo.setSenderNickname(sender.getNickname());
            vo.setSenderAvatarUrl(SafeUrlUtils.normalizeHttpOrRelativeUrl(sender.getAvatarUrl()));
            vo.setSenderAvatarColor(sender.getAvatarColor());
        } else {
            vo.setSenderNickname("Unknown user");
            vo.setSenderAvatarUrl(null);
            vo.setSenderAvatarColor("#808080");
        }
        return vo;
    }
    
    private ChatMessageVO convertToVO(ChatMessage message, Map<Long, User> userMap) {
        ChatMessageVO vo = new ChatMessageVO();
        vo.setId(message.getId());
        vo.setSenderId(message.getSenderId());
        vo.setReceiverId(message.getReceiverId());
        vo.setSessionType(message.getSessionType());
        vo.setContentType(message.getContentType());
        vo.setContent(HtmlUtils.sanitizePlainText(message.getContent()));
        vo.setIsRead(message.getIsRead());
        vo.setIsRecalled(message.getIsRecalled());
        vo.setCreateTime(message.getCreateTime());
        User sender = userMap.get(message.getSenderId());
        if (sender != null) {
            vo.setSenderNickname(sender.getNickname());
            vo.setSenderAvatarUrl(SafeUrlUtils.normalizeHttpOrRelativeUrl(sender.getAvatarUrl()));
            vo.setSenderAvatarColor(sender.getAvatarColor());
        } else {
            vo.setSenderNickname("Unknown user");
            vo.setSenderAvatarUrl(null);
            vo.setSenderAvatarColor("#808080");
        }
        return vo;
    }

    private int normalizePage(Integer page) {
        if (page == null || page < 1) {
            return 1;
        }
        return page;
    }

    private int normalizeSize(Integer size) {
        if (size == null || size < 1) {
            return DEFAULT_PAGE_SIZE;
        }
        return Math.min(size, MAX_PAGE_SIZE);
    }

    private List<Long> listGroupMessageIds(Long groupId) {
        return chatMessageMapper.selectList(
                new LambdaQueryWrapper<ChatMessage>()
                        .select(ChatMessage::getId)
                        .eq(ChatMessage::getSessionType, "GROUP")
                        .eq(ChatMessage::getReceiverId, groupId)
                        .eq(ChatMessage::getIsDeleted, false)
        ).stream().map(ChatMessage::getId).collect(Collectors.toList());
    }

    private List<Long> filterValidGroupMessageIds(List<Long> messageIds, Long groupId) {
        if (messageIds == null || messageIds.isEmpty()) {
            return new ArrayList<>();
        }
        return chatMessageMapper.selectList(
                new LambdaQueryWrapper<ChatMessage>()
                        .select(ChatMessage::getId)
                        .eq(ChatMessage::getSessionType, "GROUP")
                        .eq(ChatMessage::getReceiverId, groupId)
                        .eq(ChatMessage::getIsDeleted, false)
                        .in(ChatMessage::getId, messageIds)
        ).stream().map(ChatMessage::getId).distinct().collect(Collectors.toList());
    }
}


