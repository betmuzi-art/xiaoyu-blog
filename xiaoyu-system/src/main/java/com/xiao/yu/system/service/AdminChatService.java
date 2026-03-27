package com.xiao.yu.system.service;

import com.xiao.yu.common.result.PageResult;
import com.xiao.yu.system.dto.request.AdminBatchDeleteMessagesDto;
import com.xiao.yu.system.dto.request.AdminGroupUpdateDto;
import com.xiao.yu.system.vo.adminchat.AdminChatMessageVO;
import com.xiao.yu.system.vo.adminchat.AdminChatStatsVO;
import com.xiao.yu.system.vo.adminchat.AdminFriendRequestVO;
import com.xiao.yu.system.vo.adminchat.AdminFriendshipVO;
import com.xiao.yu.system.vo.adminchat.AdminGroupDetailVO;
import com.xiao.yu.system.vo.adminchat.AdminGroupMemberVO;
import com.xiao.yu.system.vo.adminchat.AdminGroupVO;

import java.util.List;

public interface AdminChatService {

    AdminChatStatsVO getChatStats();

    PageResult<AdminGroupVO> getGroupList(Integer page, Integer pageSize, String keyword);

    AdminGroupDetailVO getGroupDetail(Long id);

    void dismissGroup(Long id);

    void updateGroup(Long id, AdminGroupUpdateDto dto);

    List<AdminGroupMemberVO> getGroupMembers(Long groupId);

    void removeGroupMember(Long groupId, Long userId);

    PageResult<AdminChatMessageVO> getMessageList(Integer page, Integer pageSize, String sessionType, String contentType,
                                                  String keyword, Long senderId);

    void deleteMessage(Long id);

    void batchDeleteMessages(AdminBatchDeleteMessagesDto dto);

    PageResult<AdminChatMessageVO> getGroupChatHistory(Long groupId, Integer page, Integer pageSize);

    PageResult<AdminChatMessageVO> getPrivateChatHistory(Long userId, Long friendId, Integer page, Integer pageSize);

    PageResult<AdminFriendshipVO> getFriendshipList(Integer page, Integer pageSize, String keyword);

    void deleteFriendship(Long userId, Long friendId);

    PageResult<AdminFriendRequestVO> getFriendRequestList(Integer page, Integer pageSize, Integer status);

    void deleteFriendRequest(Long id);
}
