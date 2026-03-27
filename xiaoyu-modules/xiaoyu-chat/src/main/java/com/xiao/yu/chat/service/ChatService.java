package com.xiao.yu.chat.service;

import com.xiao.yu.chat.vo.ChatMessageVO;
import com.xiao.yu.chat.vo.ChatSessionVO;
import com.xiao.yu.social.vo.GroupMessageReadVO;

import java.util.List;

/**
 * 聊天服务接口
 */
/**
 * 聊天服务接口
 * 提供私聊和群聊相关的业务操作
 */
public interface ChatService {
    
    /**
     * 获取私聊历史记录
     * @param userId 当前用户ID
     * @param friendId 好友ID
     * @param page 页码
     * @param size 每页大小
     * @return 聊天消息列表
     */
    List<ChatMessageVO> getPrivateChatHistory(Long userId, Long friendId, Integer page, Integer size);
    
    /**
     * 获取群聊历史记录
     * @param userId 当前用户ID
     * @param groupId 群组ID
     * @param page 页码
     * @param size 每页大小
     * @return 聊天消息列表
     */
    List<ChatMessageVO> getGroupChatHistory(Long userId, Long groupId, Integer page, Integer size);
    
    /**
     * 获取聊天会话列表
     * @param userId 用户ID
     * @return 会话列表
     */
    List<ChatSessionVO> getChatSessions(Long userId);
    
    /**
     * 标记消息为已读
     * @param userId 用户ID
     * @param targetId 目标ID（好友ID或群组ID）
     * @param sessionType 会话类型（PRIVATE或GROUP）
     * @return 是否成功
     */
    boolean markMessagesAsRead(Long userId, Long targetId, String sessionType);
    
    /**
     * 删除会话
     * @param userId 用户ID
     * @param sessionId 会话ID
     * @return 是否成功
     */
    boolean deleteSession(Long userId, Long sessionId);
    
    /**
     * 切换会话置顶状态
     * @param userId 用户ID
     * @param sessionId 会话ID
     * @param isTop 是否置顶
     * @return 是否成功
     */
    boolean toggleSessionTop(Long userId, Long sessionId, Boolean isTop);
    
    /**
     * 获取未读消息数
     * @param userId 用户ID
     * @param friendId 好友ID
     * @return 未读消息数
     */
    int getUnreadCount(Long userId, Long friendId);
    
    /**
     * 标记群消息为已读
     * @param messageId 消息ID
     * @param groupId 群组ID
     * @param userId 用户ID
     * @return 是否成功
     */
    boolean markGroupMessageAsRead(Long messageId, Long groupId, Long userId);
    
    /**
     * 批量标记群消息为已读
     * @param messageIds 消息ID列表
     * @param groupId 群组ID
     * @param userId 用户ID
     * @return 已读消息数
     */
    int markGroupMessagesAsRead(List<Long> messageIds, Long groupId, Long userId);
    
    /**
     * 获取群消息已读状态
     * @param messageId 消息ID
     * @param includeUserDetails 是否包含用户详情
     * @return 已读状态信息
     */
    GroupMessageReadVO getGroupMessageReadStatus(Long messageId, boolean includeUserDetails);
    
    /**
     * 获取群组未读消息数
     * @param groupId 群组ID
     * @param userId 用户ID
     * @return 未读消息数
     */
    int getGroupUnreadCount(Long groupId, Long userId);
    
    /**
     * 撤回消息
     * @param messageId 消息ID
     * @param userId 用户ID
     * @return 撤回的消息信息
     */
    ChatMessageVO recallMessage(Long messageId, Long userId);
}
