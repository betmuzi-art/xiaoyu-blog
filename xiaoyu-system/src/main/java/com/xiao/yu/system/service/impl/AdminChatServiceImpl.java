package com.xiao.yu.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xiao.yu.chat.entity.ChatMessage;
import com.xiao.yu.chat.mapper.ChatMessageMapper;
import com.xiao.yu.chat.mapper.ChatSessionMapper;
import com.xiao.yu.common.enums.ErrorCode;
import com.xiao.yu.common.exception.BusinessException;
import com.xiao.yu.common.result.PageResult;
import com.xiao.yu.social.entity.Friend;
import com.xiao.yu.social.entity.FriendRequest;
import com.xiao.yu.social.entity.Group;
import com.xiao.yu.social.entity.GroupMember;
import com.xiao.yu.social.mapper.FriendMapper;
import com.xiao.yu.social.mapper.FriendRequestMapper;
import com.xiao.yu.social.mapper.GroupMapper;
import com.xiao.yu.social.mapper.GroupMemberMapper;
import com.xiao.yu.system.dto.request.AdminBatchDeleteMessagesDto;
import com.xiao.yu.system.dto.request.AdminGroupUpdateDto;
import com.xiao.yu.system.service.AdminChatService;
import com.xiao.yu.system.vo.adminchat.AdminChatMessageVO;
import com.xiao.yu.system.vo.adminchat.AdminChatStatsVO;
import com.xiao.yu.system.vo.adminchat.AdminFriendRequestVO;
import com.xiao.yu.system.vo.adminchat.AdminFriendshipVO;
import com.xiao.yu.system.vo.adminchat.AdminGroupDetailVO;
import com.xiao.yu.system.vo.adminchat.AdminGroupMemberVO;
import com.xiao.yu.system.vo.adminchat.AdminGroupVO;
import com.xiao.yu.user.entity.User;
import com.xiao.yu.user.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminChatServiceImpl implements AdminChatService {

    private static final String SESSION_TYPE_GROUP = "GROUP";
    private static final String SESSION_TYPE_PRIVATE = "PRIVATE";
    private static final String UNKNOWN_USER = "\u672a\u77e5\u7528\u6237";
    private static final String UNKNOWN_GROUP = "\u672a\u77e5\u7fa4\u7ec4";

    private final GroupMapper groupMapper;
    private final GroupMemberMapper groupMemberMapper;
    private final ChatMessageMapper chatMessageMapper;
    private final ChatSessionMapper chatSessionMapper;
    private final FriendMapper friendMapper;
    private final FriendRequestMapper friendRequestMapper;
    private final UserService userService;

    @Override
    public AdminChatStatsVO getChatStats() {
        AdminChatStatsVO stats = new AdminChatStatsVO();
        stats.setGroupCount(groupMapper.selectCount(new LambdaQueryWrapper<Group>().eq(Group::getIsDeleted, false)));
        stats.setMessageCount(chatMessageMapper.selectCount(new LambdaQueryWrapper<ChatMessage>().eq(ChatMessage::getIsDeleted, false)));
        long friendRecords = friendMapper.selectCount(new LambdaQueryWrapper<Friend>().eq(Friend::getStatus, 1));
        stats.setFriendPairCount(friendRecords / 2);
        stats.setPendingRequestCount(friendRequestMapper.selectCount(new LambdaQueryWrapper<FriendRequest>().eq(FriendRequest::getStatus, 0)));
        stats.setSessionCount(chatSessionMapper.selectCount(null));
        return stats;
    }

    @Override
    public PageResult<AdminGroupVO> getGroupList(Integer page, Integer pageSize, String keyword) {
        Page<Group> pageParam = new Page<>(page, pageSize);
        LambdaQueryWrapper<Group> wrapper = new LambdaQueryWrapper<Group>()
                .eq(Group::getIsDeleted, false)
                .orderByDesc(Group::getCreateTime);
        if (StringUtils.hasText(keyword)) {
            wrapper.like(Group::getName, keyword.trim());
        }

        Page<Group> result = groupMapper.selectPage(pageParam, wrapper);
        List<Group> groups = result.getRecords();
        Map<Long, User> ownerMap = loadUserMap(groups.stream().map(Group::getOwnerId).collect(Collectors.toSet()));
        Map<Long, Long> memberCountMap = loadGroupMemberCountMap(groups);

        List<AdminGroupVO> records = groups.stream()
                .map(group -> toGroupVO(group, ownerMap.get(group.getOwnerId()), memberCountMap.getOrDefault(group.getId(), 0L)))
                .collect(Collectors.toList());
        return toPageResult(result, records);
    }

    @Override
    public AdminGroupDetailVO getGroupDetail(Long id) {
        Group group = requireAvailableGroup(id);
        User owner = userService.getById(group.getOwnerId());
        return toGroupDetailVO(group, owner, getGroupMemberCount(group.getId()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void dismissGroup(Long id) {
        Group group = requireAvailableGroup(id);
        group.setIsDeleted(true);
        groupMapper.updateById(group);
        log.info("管理员已解散群组: groupId={}, groupName={}", id, group.getName());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateGroup(Long id, AdminGroupUpdateDto dto) {
        Group group = requireAvailableGroup(id);

        if (StringUtils.hasText(dto.getName())) {
            group.setName(dto.getName().trim());
        }
        if (dto.getDescription() != null) {
            group.setDescription(dto.getDescription().trim());
        }
        if (dto.getMaxMembers() != null) {
            group.setMaxMembers(dto.getMaxMembers());
        }

        groupMapper.updateById(group);
    }

    @Override
    public List<AdminGroupMemberVO> getGroupMembers(Long groupId) {
        requireAvailableGroup(groupId);
        List<GroupMember> members = groupMemberMapper.selectGroupMembers(groupId);
        Map<Long, User> userMap = loadUserMap(members.stream().map(GroupMember::getUserId).collect(Collectors.toSet()));

        return members.stream()
                .map(member -> toGroupMemberVO(member, userMap.get(member.getUserId())))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeGroupMember(Long groupId, Long userId) {
        Group group = requireAvailableGroup(groupId);
        if (group.getOwnerId().equals(userId)) {
            throw new BusinessException(ErrorCode.GROUP_CANNOT_REMOVE_OWNER);
        }

        int deleted = groupMemberMapper.delete(new LambdaQueryWrapper<GroupMember>()
                .eq(GroupMember::getGroupId, groupId)
                .eq(GroupMember::getUserId, userId));
        if (deleted == 0) {
            throw new BusinessException(ErrorCode.GROUP_NOT_MEMBER);
        }

        log.info("管理员已移除群成员: groupId={}, userId={}", groupId, userId);
    }

    @Override
    public PageResult<AdminChatMessageVO> getMessageList(Integer page, Integer pageSize, String sessionType, String contentType,
                                                         String keyword, Long senderId) {
        Page<ChatMessage> pageParam = new Page<>(page, pageSize);
        LambdaQueryWrapper<ChatMessage> wrapper = new LambdaQueryWrapper<ChatMessage>()
                .eq(ChatMessage::getIsDeleted, false)
                .orderByDesc(ChatMessage::getCreateTime);
        if (StringUtils.hasText(sessionType)) {
            wrapper.eq(ChatMessage::getSessionType, sessionType.trim());
        }
        if (StringUtils.hasText(contentType)) {
            wrapper.eq(ChatMessage::getContentType, contentType.trim());
        }
        if (senderId != null) {
            wrapper.eq(ChatMessage::getSenderId, senderId);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.like(ChatMessage::getContent, keyword.trim());
        }

        Page<ChatMessage> result = chatMessageMapper.selectPage(pageParam, wrapper);
        List<ChatMessage> messages = result.getRecords();
        Map<Long, User> senderMap = loadUserMap(messages.stream().map(ChatMessage::getSenderId).collect(Collectors.toSet()));
        Map<Long, Group> groupMap = loadGroupMap(messages.stream()
                .filter(message -> SESSION_TYPE_GROUP.equals(message.getSessionType()))
                .map(ChatMessage::getReceiverId)
                .collect(Collectors.toSet()));
        Map<Long, User> receiverMap = loadPrivateReceiverMap(messages, senderMap);

        List<AdminChatMessageVO> records = messages.stream()
                .map(message -> toChatMessageVO(
                        message,
                        senderMap.get(message.getSenderId()),
                        resolveReceiverName(message, groupMap, receiverMap)
                ))
                .collect(Collectors.toList());
        return toPageResult(result, records);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteMessage(Long id) {
        requireAvailableMessage(id);
        chatMessageMapper.update(null, new LambdaUpdateWrapper<ChatMessage>()
                .eq(ChatMessage::getId, id)
                .set(ChatMessage::getIsDeleted, true));
        log.info("管理员已删除聊天消息: messageId={}", id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchDeleteMessages(AdminBatchDeleteMessagesDto dto) {
        List<Long> ids = dto.getIds().stream()
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (ids.isEmpty()) {
            return;
        }

        chatMessageMapper.update(null, new LambdaUpdateWrapper<ChatMessage>()
                .in(ChatMessage::getId, ids)
                .set(ChatMessage::getIsDeleted, true));
        log.info("管理员已批量删除聊天消息: count={}", ids.size());
    }

    @Override
    public PageResult<AdminChatMessageVO> getGroupChatHistory(Long groupId, Integer page, Integer pageSize) {
        requireAvailableGroup(groupId);

        Page<ChatMessage> pageParam = new Page<>(page, pageSize);
        Page<ChatMessage> result = chatMessageMapper.selectPage(pageParam,
                new LambdaQueryWrapper<ChatMessage>()
                        .eq(ChatMessage::getSessionType, SESSION_TYPE_GROUP)
                        .eq(ChatMessage::getReceiverId, groupId)
                        .eq(ChatMessage::getIsDeleted, false)
                        .orderByDesc(ChatMessage::getCreateTime));
        return buildMessagePageResult(result);
    }

    @Override
    public PageResult<AdminChatMessageVO> getPrivateChatHistory(Long userId, Long friendId, Integer page, Integer pageSize) {
        Page<ChatMessage> pageParam = new Page<>(page, pageSize);
        Page<ChatMessage> result = chatMessageMapper.selectPage(pageParam,
                new LambdaQueryWrapper<ChatMessage>()
                        .eq(ChatMessage::getSessionType, SESSION_TYPE_PRIVATE)
                        .eq(ChatMessage::getIsDeleted, false)
                        .and(wrapper -> wrapper
                                .and(inner -> inner.eq(ChatMessage::getSenderId, userId).eq(ChatMessage::getReceiverId, friendId))
                                .or(inner -> inner.eq(ChatMessage::getSenderId, friendId).eq(ChatMessage::getReceiverId, userId)))
                        .orderByDesc(ChatMessage::getCreateTime));
        return buildMessagePageResult(result);
    }

    @Override
    public PageResult<AdminFriendshipVO> getFriendshipList(Integer page, Integer pageSize, String keyword) {
        Page<Friend> pageParam = new Page<>(page, pageSize);
        LambdaQueryWrapper<Friend> wrapper = new LambdaQueryWrapper<Friend>()
                .eq(Friend::getStatus, 1)
                .orderByDesc(Friend::getCreateTime);

        if (StringUtils.hasText(keyword)) {
            String trimmedKeyword = keyword.trim();
            List<User> matchedUsers = userService.list(new LambdaQueryWrapper<User>()
                    .like(User::getUsername, trimmedKeyword)
                    .or()
                    .like(User::getNickname, trimmedKeyword));
            if (matchedUsers.isEmpty()) {
                return PageResult.empty(page, pageSize);
            }
            List<Long> userIds = matchedUsers.stream().map(User::getId).collect(Collectors.toList());
            wrapper.and(inner -> inner.in(Friend::getUserId, userIds).or().in(Friend::getFriendId, userIds));
        }

        Page<Friend> result = friendMapper.selectPage(pageParam, wrapper);
        Set<Long> allUserIds = new HashSet<>();
        result.getRecords().forEach(friend -> {
            allUserIds.add(friend.getUserId());
            allUserIds.add(friend.getFriendId());
        });
        Map<Long, User> userMap = loadUserMap(allUserIds);

        List<AdminFriendshipVO> records = result.getRecords().stream()
                .map(friend -> toFriendshipVO(friend, userMap.get(friend.getUserId()), userMap.get(friend.getFriendId())))
                .collect(Collectors.toList());
        return toPageResult(result, records);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteFriendship(Long userId, Long friendId) {
        friendMapper.delete(new LambdaQueryWrapper<Friend>()
                .and(wrapper -> wrapper.eq(Friend::getUserId, userId).eq(Friend::getFriendId, friendId))
                .or(wrapper -> wrapper.eq(Friend::getUserId, friendId).eq(Friend::getFriendId, userId)));
        log.info("管理员已删除好友关系: userId={}, friendId={}", userId, friendId);
    }

    @Override
    public PageResult<AdminFriendRequestVO> getFriendRequestList(Integer page, Integer pageSize, Integer status) {
        Page<FriendRequest> pageParam = new Page<>(page, pageSize);
        LambdaQueryWrapper<FriendRequest> wrapper = new LambdaQueryWrapper<FriendRequest>()
                .orderByDesc(FriendRequest::getCreateTime);
        if (status != null) {
            wrapper.eq(FriendRequest::getStatus, status);
        }

        Page<FriendRequest> result = friendRequestMapper.selectPage(pageParam, wrapper);
        Set<Long> allUserIds = new HashSet<>();
        result.getRecords().forEach(request -> {
            allUserIds.add(request.getFromUserId());
            allUserIds.add(request.getToUserId());
        });
        Map<Long, User> userMap = loadUserMap(allUserIds);

        List<AdminFriendRequestVO> records = result.getRecords().stream()
                .map(request -> toFriendRequestVO(request, userMap.get(request.getFromUserId()), userMap.get(request.getToUserId())))
                .collect(Collectors.toList());
        return toPageResult(result, records);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteFriendRequest(Long id) {
        int deleted = friendRequestMapper.deleteById(id);
        if (deleted == 0) {
            throw new BusinessException(ErrorCode.FRIEND_REQUEST_NOT_FOUND);
        }
    }

    private Group requireAvailableGroup(Long groupId) {
        Group group = groupMapper.selectById(groupId);
        if (group == null || Boolean.TRUE.equals(group.getIsDeleted())) {
            throw new BusinessException(ErrorCode.GROUP_NOT_FOUND);
        }
        return group;
    }

    private void requireAvailableMessage(Long messageId) {
        ChatMessage message = chatMessageMapper.selectById(messageId);
        if (message == null || Boolean.TRUE.equals(message.getIsDeleted())) {
            throw new BusinessException(ErrorCode.MESSAGE_NOT_FOUND);
        }
    }

    private long getGroupMemberCount(Long groupId) {
        return groupMapper.countGroupMembers(groupId);
    }

    private Map<Long, Long> loadGroupMemberCountMap(List<Group> groups) {
        if (groups.isEmpty()) {
            return Map.of();
        }

        List<Long> groupIds = groups.stream().map(Group::getId).collect(Collectors.toList());
        Map<Long, Long> memberCountMap = new HashMap<>();
        groupMapper.countGroupMembersBatch(groupIds).forEach(item -> {
            Number groupId = (Number) item.get("group_id");
            Number memberCount = (Number) item.get("member_count");
            if (groupId != null) {
                memberCountMap.put(groupId.longValue(), memberCount == null ? 0L : memberCount.longValue());
            }
        });
        return memberCountMap;
    }

    private PageResult<AdminChatMessageVO> buildMessagePageResult(Page<ChatMessage> result) {
        Map<Long, User> userMap = loadUserMap(result.getRecords().stream().map(ChatMessage::getSenderId).collect(Collectors.toSet()));
        List<AdminChatMessageVO> records = result.getRecords().stream()
                .map(message -> toChatMessageVO(message, userMap.get(message.getSenderId()), null))
                .collect(Collectors.toList());
        return toPageResult(result, records);
    }

    private Map<Long, User> loadUserMap(Collection<Long> userIds) {
        Set<Long> distinctIds = userIds.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, User> userMap = new HashMap<>();
        if (!distinctIds.isEmpty()) {
            userService.listByIds(distinctIds).forEach(user -> userMap.put(user.getId(), user));
        }
        return userMap;
    }

    private Map<Long, Group> loadGroupMap(Set<Long> groupIds) {
        Map<Long, Group> groupMap = new HashMap<>();
        if (!groupIds.isEmpty()) {
            groupMapper.selectBatchIds(groupIds).forEach(group -> groupMap.put(group.getId(), group));
        }
        return groupMap;
    }

    private Map<Long, User> loadPrivateReceiverMap(List<ChatMessage> messages, Map<Long, User> senderMap) {
        Set<Long> receiverUserIds = messages.stream()
                .filter(message -> SESSION_TYPE_PRIVATE.equals(message.getSessionType()))
                .map(ChatMessage::getReceiverId)
                .collect(Collectors.toSet());
        Map<Long, User> receiverMap = new HashMap<>();
        if (receiverUserIds.isEmpty()) {
            return receiverMap;
        }

        Set<Long> needQuery = receiverUserIds.stream()
                .filter(id -> !senderMap.containsKey(id))
                .collect(Collectors.toSet());
        if (!needQuery.isEmpty()) {
            userService.listByIds(needQuery).forEach(user -> receiverMap.put(user.getId(), user));
        }
        receiverUserIds.forEach(id -> {
            if (senderMap.containsKey(id) && !receiverMap.containsKey(id)) {
                receiverMap.put(id, senderMap.get(id));
            }
        });
        return receiverMap;
    }

    private String resolveReceiverName(ChatMessage message, Map<Long, Group> groupMap, Map<Long, User> receiverMap) {
        if (SESSION_TYPE_GROUP.equals(message.getSessionType())) {
            Group group = groupMap.get(message.getReceiverId());
            return group != null ? group.getName() : UNKNOWN_GROUP;
        }
        User receiver = receiverMap.get(message.getReceiverId());
        return receiver != null ? receiver.getNickname() : UNKNOWN_USER;
    }

    private AdminGroupVO toGroupVO(Group group, User owner, Long memberCount) {
        AdminGroupVO vo = new AdminGroupVO();
        vo.setId(group.getId());
        vo.setName(group.getName());
        vo.setOwnerId(group.getOwnerId());
        vo.setOwnerNickname(owner != null ? owner.getNickname() : UNKNOWN_USER);
        vo.setAvatarUrl(group.getAvatarUrl());
        vo.setDescription(group.getDescription());
        vo.setMaxMembers(group.getMaxMembers());
        vo.setCreateTime(group.getCreateTime());
        vo.setMemberCount(memberCount);
        return vo;
    }

    private AdminGroupDetailVO toGroupDetailVO(Group group, User owner, Long memberCount) {
        AdminGroupDetailVO vo = new AdminGroupDetailVO();
        vo.setId(group.getId());
        vo.setName(group.getName());
        vo.setOwnerId(group.getOwnerId());
        vo.setOwnerNickname(owner != null ? owner.getNickname() : UNKNOWN_USER);
        vo.setAvatarUrl(group.getAvatarUrl());
        vo.setDescription(group.getDescription());
        vo.setMaxMembers(group.getMaxMembers());
        vo.setCreateTime(group.getCreateTime());
        vo.setUpdateTime(group.getUpdateTime());
        vo.setMemberCount(memberCount);
        return vo;
    }

    private AdminGroupMemberVO toGroupMemberVO(GroupMember member, User user) {
        AdminGroupMemberVO vo = new AdminGroupMemberVO();
        vo.setId(member.getId());
        vo.setGroupId(member.getGroupId());
        vo.setUserId(member.getUserId());
        vo.setRole(member.getRole());
        vo.setNickname(member.getNickname());
        vo.setJoinTime(member.getJoinTime());
        vo.setUsername(user != null ? user.getUsername() : "-");
        vo.setUserNickname(user != null ? user.getNickname() : "-");
        vo.setAvatarUrl(user != null ? user.getAvatarUrl() : null);
        vo.setAvatarColor(user != null ? user.getAvatarColor() : null);
        return vo;
    }

    private AdminChatMessageVO toChatMessageVO(ChatMessage message, User sender, String receiverName) {
        AdminChatMessageVO vo = new AdminChatMessageVO();
        vo.setId(message.getId());
        vo.setSenderId(message.getSenderId());
        vo.setReceiverId(message.getReceiverId());
        vo.setSessionType(message.getSessionType());
        vo.setContentType(message.getContentType());
        vo.setContent(message.getContent());
        vo.setIsRead(message.getIsRead());
        vo.setCreateTime(message.getCreateTime());
        vo.setSenderNickname(sender != null ? sender.getNickname() : UNKNOWN_USER);
        vo.setSenderAvatarColor(sender != null ? sender.getAvatarColor() : null);
        vo.setSenderAvatarUrl(sender != null ? sender.getAvatarUrl() : null);
        vo.setReceiverName(receiverName);
        return vo;
    }

    private AdminFriendshipVO toFriendshipVO(Friend friendship, User user, User friend) {
        AdminFriendshipVO vo = new AdminFriendshipVO();
        vo.setId(friendship.getId());
        vo.setUserId(friendship.getUserId());
        vo.setFriendId(friendship.getFriendId());
        vo.setRemark(friendship.getRemark());
        vo.setCreateTime(friendship.getCreateTime());
        vo.setUserNickname(user != null ? user.getNickname() : UNKNOWN_USER);
        vo.setFriendNickname(friend != null ? friend.getNickname() : UNKNOWN_USER);
        return vo;
    }

    private AdminFriendRequestVO toFriendRequestVO(FriendRequest request, User fromUser, User toUser) {
        AdminFriendRequestVO vo = new AdminFriendRequestVO();
        vo.setId(request.getId());
        vo.setFromUserId(request.getFromUserId());
        vo.setToUserId(request.getToUserId());
        vo.setMessage(request.getMessage());
        vo.setStatus(request.getStatus());
        vo.setCreateTime(request.getCreateTime());
        vo.setUpdateTime(request.getUpdateTime());
        vo.setFromUserNickname(fromUser != null ? fromUser.getNickname() : UNKNOWN_USER);
        vo.setToUserNickname(toUser != null ? toUser.getNickname() : UNKNOWN_USER);
        return vo;
    }

    private <T> PageResult<T> toPageResult(Page<?> page, List<T> records) {
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize(), page.getPages(), page.hasPrevious(), page.hasNext());
    }
}
