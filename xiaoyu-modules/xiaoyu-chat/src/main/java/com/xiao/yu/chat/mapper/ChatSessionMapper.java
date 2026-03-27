package com.xiao.yu.chat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiao.yu.chat.entity.ChatSession;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 会话 Mapper 接口
 */
@Mapper
public interface ChatSessionMapper extends BaseMapper<ChatSession> {
    
    /**
     * 查询用户的所有会话列表
     * @param userId 用户ID
     * @return 会话列表
     */
    @Select("SELECT * FROM tb_chat_session " +
            "WHERE user_id = #{userId} " +
            "ORDER BY is_top DESC, last_message_time DESC")
    List<ChatSession> selectUserSessions(@Param("userId") Long userId);
    
    /**
     * 查询用户的未读消息总数
     * @param userId 用户ID
     * @return 未读消息总数
     */
    @Select("SELECT COALESCE(SUM(unread_count), 0) FROM tb_chat_session " +
            "WHERE user_id = #{userId}")
    int countTotalUnread(@Param("userId") Long userId);
    
    /**
     * 清空会话的未读数
     * @param sessionId 会话ID
     * @return 更新条数
     */
    @Update("UPDATE tb_chat_session SET unread_count = 0 " +
            "WHERE id = #{sessionId}")
    int clearUnreadCount(@Param("sessionId") Long sessionId);
    
    /**
     * 增加会话的未读数
     * @param userId 用户ID
     * @param targetId 目标ID
     * @param sessionType 会话类型
     * @param increment 增量
     * @return 更新条数
     */
    @Update("UPDATE tb_chat_session " +
            "SET unread_count = unread_count + #{increment} " +
            "WHERE user_id = #{userId} " +
            "AND target_id = #{targetId} " +
            "AND session_type = #{sessionType}")
    int incrementUnreadCount(@Param("userId") Long userId, 
                            @Param("targetId") Long targetId, 
                            @Param("sessionType") String sessionType, 
                            @Param("increment") Integer increment);
    
    /**
     * 查询指定会话
     * @param userId 用户ID
     * @param targetId 目标ID
     * @param sessionType 会话类型
     * @return 会话
     */
    @Select("SELECT * FROM tb_chat_session " +
            "WHERE user_id = #{userId} " +
            "AND target_id = #{targetId} " +
            "AND session_type = #{sessionType}")
    ChatSession selectSession(@Param("userId") Long userId, 
                             @Param("targetId") Long targetId, 
                             @Param("sessionType") String sessionType);
    
    /**
     * 批量插入或更新会话
     * 
     * 性能优化：将 N 次数据库操作合并为 1 次
     * 适用场景：群聊消息发送时批量更新所有成员的会话
     * 
     * @param sessions 会话列表
     * @return 影响行数
     */
    @org.apache.ibatis.annotations.Insert({
        "<script>",
        "INSERT INTO tb_chat_session (user_id, target_id, session_type, last_message_id, ",
        "last_message_time, last_message_content, unread_count, is_top, is_muted, create_time, update_time) VALUES ",
        "<foreach collection='sessions' item='item' separator=','>",
        "(#{item.userId}, #{item.targetId}, #{item.sessionType}, #{item.lastMessageId}, ",
        "#{item.lastMessageTime}, #{item.lastMessageContent}, #{item.unreadCount}, ",
        "COALESCE(#{item.isTop}, 0), COALESCE(#{item.isMuted}, 0), #{item.createTime}, #{item.updateTime})",
        "</foreach>",
        "ON DUPLICATE KEY UPDATE ",
        "last_message_id = VALUES(last_message_id), ",
        "last_message_time = VALUES(last_message_time), ",
        "last_message_content = VALUES(last_message_content), ",
        "unread_count = unread_count + VALUES(unread_count), ",
        "update_time = VALUES(update_time)",
        "</script>"
    })
    int batchInsertOrUpdate(@Param("sessions") List<ChatSession> sessions);
}
