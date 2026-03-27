package com.xiao.yu.social.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.xiao.yu.common.utils.ValidationUtils;
import com.xiao.yu.social.entity.Group;
import com.xiao.yu.social.entity.GroupMember;
import com.xiao.yu.user.entity.User;
import com.xiao.yu.social.enums.GroupRole;
import com.xiao.yu.social.mapper.FriendMapper;
import com.xiao.yu.social.mapper.GroupMapper;
import com.xiao.yu.social.mapper.GroupMemberMapper;
import com.xiao.yu.user.mapper.UserMapper;
import com.xiao.yu.social.vo.GroupMemberVO;
import com.xiao.yu.social.vo.GroupVO;
import com.xiao.yu.social.service.GroupService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 群组服务实现类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GroupServiceImpl implements GroupService {
    
    private final GroupMapper groupMapper;
    private final GroupMemberMapper groupMemberMapper;
    private final FriendMapper friendMapper;
    private final UserMapper userMapper;
    
    @Override
    public List<GroupVO> getUserGroups(Long userId) {
        ValidationUtils.validateUserId(userId);
        log.info("获取用户群组列表: userId={}", userId);
        List<Group> groups = groupMapper.selectUserGroups(userId);
        if (groups.isEmpty()) {
            return new ArrayList<>();
        }
        Set<Long> groupIds = groups.stream()
                .map(Group::getId)
                .collect(Collectors.toSet());
        Map<Long, Integer> memberCountMap = groupMapper.countGroupMembersBatch(new ArrayList<>(groupIds))
                .stream()
                .collect(Collectors.toMap(
                        m -> ((Number) m.get("group_id")).longValue(),
                        m -> ((Number) m.get("member_count")).intValue()
                ));
        Map<Long, String> roleMap = groupMemberMapper.selectMemberRolesBatch(new ArrayList<>(groupIds), userId)
                .stream()
                .collect(Collectors.toMap(
                        m -> ((Number) m.get("group_id")).longValue(),
                        m -> (String) m.get("role")
                ));
        return groups.stream().map(group -> {
            GroupVO vo = new GroupVO();
            vo.setId(group.getId());
            vo.setName(group.getName());
            vo.setOwnerId(group.getOwnerId());
            vo.setAvatarUrl(group.getAvatarUrl());
            vo.setDescription(group.getDescription());
            vo.setCreateTime(group.getCreateTime());
            vo.setMemberCount(memberCountMap.getOrDefault(group.getId(), 0));
            vo.setMyRole(roleMap.get(group.getId()));
            return vo;
        }).collect(Collectors.toList());
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createGroup(Long userId, String name, String description) {
        ValidationUtils.validateUserId(userId);
        ValidationUtils.validateNotEmpty(name, "群组名称");
        ValidationUtils.validateLength(name, 50, "群组名称");
        ValidationUtils.validateLength(description, 200, "群组描述");
        log.info("创建群组: userId={}, name={}", userId, name);
        Group group = new Group();
        group.setName(name.trim());
        group.setOwnerId(userId);
        group.setDescription(description != null ? description.trim() : "");
        group.setMaxMembers(500);
        group.setIsDeleted(false);
        groupMapper.insert(group);
        GroupMember member = new GroupMember();
        member.setGroupId(group.getId());
        member.setUserId(userId);
        member.setRole(GroupRole.OWNER.name());
        groupMemberMapper.insert(member);
        log.info("群组创建成功: groupId={}", group.getId());
        return group.getId();
    }
    
    @Override
    public GroupVO getGroupDetail(Long groupId, Long userId) {
        ValidationUtils.validateId(groupId, "群组ID");
        ValidationUtils.validateUserId(userId);
        log.info("获取群组详情: groupId={}, userId={}", groupId, userId);
        Group group = groupMapper.selectById(groupId);
        if (group == null || group.getIsDeleted()) {
            log.warn("群组不存在或已删除: groupId={}", groupId);
            throw new IllegalArgumentException("群组不存在");
        }
        if (!groupMemberMapper.isMember(groupId, userId)) {
            log.warn("用户不是群成员: groupId={}, userId={}", groupId, userId);
            throw new IllegalStateException("不是群组成员");
        }
        GroupVO vo = new GroupVO();
        vo.setId(group.getId());
        vo.setName(group.getName());
        vo.setOwnerId(group.getOwnerId());
        vo.setAvatarUrl(group.getAvatarUrl());
        vo.setDescription(group.getDescription());
        vo.setCreateTime(group.getCreateTime());
        int memberCount = groupMapper.countGroupMembers(groupId);
        vo.setMemberCount(memberCount);
        String role = groupMemberMapper.selectMemberRole(groupId, userId);
        vo.setMyRole(role);
        return vo;
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean inviteMember(Long groupId, Long userId, Long inviteeId) {
        ValidationUtils.validateId(groupId, "群组ID");
        ValidationUtils.validateUserId(userId);
        ValidationUtils.validateUserId(inviteeId);
        ValidationUtils.validateNotSame(userId, inviteeId, "不能邀请自己");
        log.info("邀请成员: groupId={}, userId={}, inviteeId={}", groupId, userId, inviteeId);
        Group group = groupMapper.selectById(groupId);
        if (group == null || group.getIsDeleted()) {
            log.warn("群组不存在或已删除: groupId={}", groupId);
            throw new IllegalArgumentException("群组不存在");
        }
        if (!groupMemberMapper.isMember(groupId, userId)) {
            log.warn("操作者不是群成员: groupId={}, userId={}", groupId, userId);
            throw new IllegalStateException("不是群组成员");
        }
        if (groupMemberMapper.isMember(groupId, inviteeId)) {
            log.warn("被邀请者已经是群成员: groupId={}, inviteeId={}", groupId, inviteeId);
            throw new IllegalStateException("已经是群成员");
        }
        boolean isFriend = friendMapper.areFriends(userId, inviteeId);
        if (!isFriend) {
            log.warn("只能邀请好友加入群组: userId={}, inviteeId={}", userId, inviteeId);
            throw new IllegalStateException("不是好友关系");
        }
        int memberCount = groupMapper.countGroupMembers(groupId);
        if (memberCount >= group.getMaxMembers()) {
            log.warn("群成员数量已达上限: groupId={}, maxMembers={}", groupId, group.getMaxMembers());
            throw new IllegalStateException("群成员数量已达上限");
        }
        GroupMember member = new GroupMember();
        member.setGroupId(groupId);
        member.setUserId(inviteeId);
        member.setRole(GroupRole.MEMBER.name());
        groupMemberMapper.insert(member);
        log.info("成员邀请成功: groupId={}, inviteeId={}", groupId, inviteeId);
        return true;
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean removeMember(Long groupId, Long userId, Long memberId) {
        ValidationUtils.validateId(groupId, "群组ID");
        ValidationUtils.validateUserId(userId);
        ValidationUtils.validateUserId(memberId);
        log.info("移除成员: groupId={}, userId={}, memberId={}", groupId, userId, memberId);
        Group group = groupMapper.selectById(groupId);
        if (group == null || group.getIsDeleted()) {
            log.warn("群组不存在或已删除: groupId={}", groupId);
            throw new IllegalArgumentException("群组不存在");
        }
        if (!groupMemberMapper.isAdmin(groupId, userId)) {
            log.warn("操作者不是管理员: groupId={}, userId={}", groupId, userId);
            throw new IllegalStateException("不是群组管理员");
        }
        String memberRole = groupMemberMapper.selectMemberRole(groupId, memberId);
        if (GroupRole.OWNER.name().equals(memberRole)) {
            log.warn("不能移除群主: groupId={}, memberId={}", groupId, memberId);
            throw new IllegalStateException("不能移除群主");
        }
        LambdaQueryWrapper<GroupMember> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(GroupMember::getGroupId, groupId)
               .eq(GroupMember::getUserId, memberId);
        groupMemberMapper.delete(wrapper);
        log.info("成员移除成功: groupId={}, memberId={}", groupId, memberId);
        return true;
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean leaveGroup(Long groupId, Long userId) {
        ValidationUtils.validateId(groupId, "群组ID");
        ValidationUtils.validateUserId(userId);
        log.info("退出群组: groupId={}, userId={}", groupId, userId);
        Group group = groupMapper.selectById(groupId);
        if (group == null || group.getIsDeleted()) {
            log.warn("群组不存在或已删除: groupId={}", groupId);
            throw new IllegalArgumentException("群组不存在");
        }
        if (!groupMemberMapper.isMember(groupId, userId)) {
            log.warn("用户不是群成员: groupId={}, userId={}", groupId, userId);
            throw new IllegalStateException("不是群组成员");
        }
        String role = groupMemberMapper.selectMemberRole(groupId, userId);
        if (GroupRole.OWNER.name().equals(role)) {
            log.warn("群主不能直接退出群组: groupId={}, userId={}", groupId, userId);
            throw new IllegalStateException("群主不能直接退出群组");
        }
        LambdaQueryWrapper<GroupMember> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(GroupMember::getGroupId, groupId)
               .eq(GroupMember::getUserId, userId);
        groupMemberMapper.delete(wrapper);
        log.info("退出群组成功: groupId={}, userId={}", groupId, userId);
        return true;
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean dismissGroup(Long groupId, Long userId) {
        ValidationUtils.validateId(groupId, "群组ID");
        ValidationUtils.validateUserId(userId);
        log.info("解散群组: groupId={}, userId={}", groupId, userId);
        Group group = groupMapper.selectById(groupId);
        if (group == null || group.getIsDeleted()) {
            log.warn("群组不存在或已删除: groupId={}", groupId);
            throw new IllegalArgumentException("群组不存在");
        }
        if (!group.getOwnerId().equals(userId)) {
            log.warn("只有群主可以解散群组: groupId={}, userId={}, ownerId={}", 
                    groupId, userId, group.getOwnerId());
            throw new IllegalStateException("只有群主可以解散群组");
        }
        LambdaUpdateWrapper<Group> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(Group::getId, groupId)
                    .set(Group::getIsDeleted, true);
        groupMapper.update(null, updateWrapper);
        LambdaQueryWrapper<GroupMember> deleteWrapper = new LambdaQueryWrapper<>();
        deleteWrapper.eq(GroupMember::getGroupId, groupId);
        groupMemberMapper.delete(deleteWrapper);
        log.info("群组解散成功: groupId={}", groupId);
        return true;
    }
    
    @Override
    public List<GroupMemberVO> getGroupMembers(Long groupId, Long userId) {
        ValidationUtils.validateId(groupId, "群组ID");
        ValidationUtils.validateUserId(userId);
        log.info("获取群成员列表: groupId={}, userId={}", groupId, userId);
        if (!groupMemberMapper.isMember(groupId, userId)) {
            log.warn("用户不是群成员: groupId={}, userId={}", groupId, userId);
            throw new IllegalStateException("不是群组成员");
        }
        List<GroupMember> members = groupMemberMapper.selectGroupMembers(groupId);
        if (members.isEmpty()) {
            return new ArrayList<>();
        }
        Set<Long> userIds = members.stream()
                .map(GroupMember::getUserId)
                .collect(Collectors.toSet());
        Map<Long, User> userMap = userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
        return members.stream().map(member -> {
            GroupMemberVO vo = new GroupMemberVO();
            vo.setUserId(member.getUserId());
            vo.setRole(member.getRole());
            vo.setGroupNickname(member.getNickname());
            vo.setJoinTime(member.getJoinTime());
            User user = userMap.get(member.getUserId());
            if (user != null) {
                vo.setNickname(user.getNickname());
                vo.setAvatarUrl(user.getAvatarUrl());
                vo.setAvatarColor(user.getAvatarColor());
            }
            return vo;
        }).collect(Collectors.toList());
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateGroup(Long groupId, Long userId, String name, String description) {
        ValidationUtils.validateId(groupId, "群组ID");
        ValidationUtils.validateUserId(userId);
        if (name != null) {
            ValidationUtils.validateNotEmpty(name, "群组名称");
            ValidationUtils.validateLength(name, 50, "群组名称");
        }
        if (description != null) {
            ValidationUtils.validateLength(description, 200, "群组描述");
        }
        log.info("更新群组信息: groupId={}, userId={}, name={}", groupId, userId, name);
        Group group = groupMapper.selectById(groupId);
        if (group == null || group.getIsDeleted()) {
            log.warn("群组不存在或已删除: groupId={}", groupId);
            throw new IllegalArgumentException("群组不存在");
        }
        if (!groupMemberMapper.isAdmin(groupId, userId)) {
            log.warn("操作者不是管理员: groupId={}, userId={}", groupId, userId);
            throw new IllegalStateException("不是群组管理员");
        }
        LambdaUpdateWrapper<Group> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(Group::getId, groupId);
        if (name != null && !name.trim().isEmpty()) {
            updateWrapper.set(Group::getName, name.trim());
        }
        if (description != null) {
            updateWrapper.set(Group::getDescription, description.trim());
        }
        groupMapper.update(null, updateWrapper);
        log.info("群组信息更新成功: groupId={}", groupId);
        return true;
    }
}
