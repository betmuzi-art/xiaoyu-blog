package com.xiao.yu.chat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiao.yu.chat.entity.ChatMessage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 聊天消息 Mapper 接口
 */
@Mapper
public interface ChatMessageMapper extends BaseMapper<ChatMessage> {
    
    /**
     * 查询两个用户之间的私聊消息
     * @param userId1 用户1 ID
     * @param userId2 用户2 ID
     * @param limit 限制条数
     * @return 消息列表
     */
    @Select("SELECT * FROM tb_chat_message " +
            "WHERE session_type = 'PRIVATE' " +
            "AND is_deleted = 0 " +
            "AND ((sender_id = #{userId1} AND receiver_id = #{userId2}) " +
            "     OR (sender_id = #{userId2} AND receiver_id = #{userId1})) " +
            "ORDER BY create_time DESC " +
            "LIMIT #{offset}, #{size}")
    List<ChatMessage> selectPrivateMessages(@Param("userId1") Long userId1, 
                                           @Param("userId2") Long userId2,
                                           @Param("offset") Integer offset,
                                           @Param("size") Integer size);
    
    /**
     * 查询群聊消息
     * @param groupId 群组ID
     * @param limit 限制条数
     * @return 消息列表
     */
    @Select("SELECT * FROM tb_chat_message " +
            "WHERE session_type = 'GROUP' " +
            "AND receiver_id = #{groupId} " +
            "AND is_deleted = 0 " +
            "ORDER BY create_time DESC " +
            "LIMIT #{offset}, #{size}")
    List<ChatMessage> selectGroupMessages(@Param("groupId") Long groupId, 
                                          @Param("offset") Integer offset,
                                          @Param("size") Integer size);
    
    /**
     * 标记消息为已读
     * @param messageIds 消息ID列表
     * @return 更新条数
     */
    @Update("<script>" +
            "UPDATE tb_chat_message SET is_read = 1 " +
            "WHERE id IN " +
            "<foreach collection='messageIds' item='id' open='(' separator=',' close=')'>" +
            "#{id}" +
            "</foreach>" +
            "</script>")
    int markAsRead(@Param("messageIds") List<Long> messageIds);
    
    /**
     * 查询未读消息数量
     * @param userId 用户ID
     * @param senderId 发送者ID
     * @return 未读消息数
     */
    @Select("SELECT COUNT(*) FROM tb_chat_message " +
            "WHERE receiver_id = #{userId} " +
            "AND sender_id = #{senderId} " +
            "AND session_type = 'PRIVATE' " +
            "AND is_read = 0 " +
            "AND is_deleted = 0")
    int countUnreadPrivateMessages(@Param("userId") Long userId, 
                                   @Param("senderId") Long senderId);
    
    /**
     * 查询群组未读消息数量
     * @param groupId 群组ID
     * @param userId 用户ID
     * @param lastReadTime 最后阅读时间
     * @return 未读消息数
     */
    @Select("SELECT COUNT(*) FROM tb_chat_message " +
            "WHERE receiver_id = #{groupId} " +
            "AND session_type = 'GROUP' " +
            "AND sender_id != #{userId} " +
            "AND create_time > #{lastReadTime} " +
            "AND is_deleted = 0")
    int countUnreadGroupMessages(@Param("groupId") Long groupId, 
                                 @Param("userId") Long userId, 
                                 @Param("lastReadTime") String lastReadTime);
}
