package com.xiao.yu.social.service;

import com.xiao.yu.social.vo.GroupMemberVO;
import com.xiao.yu.social.vo.GroupVO;

import java.util.List;

/**
 * 群组服务接口
 * 提供群组管理相关的业务操作
 */
public interface GroupService {
    
    /**
     * 获取用户所在的所有群组
     * @param userId 用户ID
     * @return 群组列表
     */
    List<GroupVO> getUserGroups(Long userId);
    
    /**
     * 创建新群组
     * @param userId 创建者用户ID
     * @param name 群组名称
     * @param description 群组描述
     * @return 创建的群组ID
     */
    Long createGroup(Long userId, String name, String description);
    
    /**
     * 获取群组详情
     * @param groupId 群组ID
     * @param userId 查询者用户ID
     * @return 群组详情
     */
    GroupVO getGroupDetail(Long groupId, Long userId);
    
    /**
     * 获取群组成员列表
     * @param groupId 群组ID
     * @param userId 查询者用户ID
     * @return 群组成员列表
     */
    List<GroupMemberVO> getGroupMembers(Long groupId, Long userId);
    
    /**
     * 邀请成员加入群组
     * @param groupId 群组ID
     * @param userId 邀请者用户ID
     * @param inviteeId 被邀请者用户ID
     * @return 邀请是否成功
     */
    boolean inviteMember(Long groupId, Long userId, Long inviteeId);
    
    /**
     * 移除群组成员
     * @param groupId 群组ID
     * @param userId 操作者用户ID
     * @param memberId 被移除成员ID
     * @return 移除是否成功
     */
    boolean removeMember(Long groupId, Long userId, Long memberId);
    
    /**
     * 退出群组
     * @param groupId 群组ID
     * @param userId 用户ID
     * @return 退出是否成功
     */
    boolean leaveGroup(Long groupId, Long userId);
    
    /**
     * 解散群组
     * @param groupId 群组ID
     * @param userId 群主用户ID
     * @return 解散是否成功
     */
    boolean dismissGroup(Long groupId, Long userId);
    
    /**
     * 更新群组信息
     * @param groupId 群组ID
     * @param userId 群主用户ID
     * @param name 新群组名称
     * @param description 新群组描述
     * @return 更新是否成功
     */
    boolean updateGroup(Long groupId, Long userId, String name, String description);
}