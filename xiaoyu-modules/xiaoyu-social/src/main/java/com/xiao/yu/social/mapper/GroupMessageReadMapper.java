package com.xiao.yu.social.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiao.yu.social.entity.GroupMessageRead;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 群聊消息已读状态Mapper
 */
@Mapper
public interface GroupMessageReadMapper extends BaseMapper<GroupMessageRead> {
    
    /**
     * 获取消息的已读用户ID列表
     * @param messageId 消息ID
     * @return 已读用户ID列表
     */
    @Select("SELECT user_id FROM tb_group_message_read WHERE message_id = #{messageId}")
    List<Long> selectReadUserIds(@Param("messageId") Long messageId);
    
    /**
     * 获取消息的已读人数
     * @param messageId 消息ID
     * @return 已读人数
     */
    @Select("SELECT COUNT(*) FROM tb_group_message_read WHERE message_id = #{messageId}")
    int countReadUsers(@Param("messageId") Long messageId);
    
    /**
     * 批量获取多条消息的已读人数
     * @param messageIds 消息ID列表
     * @return 消息ID和已读人数的映射
     */
    @Select("<script>" +
            "SELECT message_id, COUNT(*) as read_count " +
            "FROM tb_group_message_read " +
            "WHERE message_id IN " +
            "<foreach collection='messageIds' item='id' open='(' separator=',' close=')'>" +
            "#{id}" +
            "</foreach>" +
            "GROUP BY message_id" +
            "</script>")
    List<java.util.Map<String, Object>> selectReadCountByMessageIds(@Param("messageIds") List<Long> messageIds);
    
    /**
     * 批量获取多条消息的已读人数（排除发送者）
     * @param messageIds 消息ID列表
     * @return 消息ID和已读人数的映射
     */
    @Select("<script>" +
            "SELECT r.message_id, COUNT(*) as read_count " +
            "FROM tb_group_message_read r " +
            "INNER JOIN tb_chat_message m ON r.message_id = m.id " +
            "WHERE r.message_id IN " +
            "<foreach collection='messageIds' item='id' open='(' separator=',' close=')'>" +
            "#{id}" +
            "</foreach>" +
            "AND r.user_id != m.sender_id " +
            "GROUP BY r.message_id" +
            "</script>")
    List<java.util.Map<String, Object>> selectReadCountByMessageIdsExcludingSender(@Param("messageIds") List<Long> messageIds);
    
    /**
     * 检查用户是否已读某条消息
     * @param messageId 消息ID
     * @param userId 用户ID
     * @return 是否已读
     */
    @Select("SELECT COUNT(*) > 0 FROM tb_group_message_read WHERE message_id = #{messageId} AND user_id = #{userId}")
    boolean hasUserRead(@Param("messageId") Long messageId, @Param("userId") Long userId);

    /**
     * 批量查询用户已读过的消息ID
     * @param messageIds 消息ID列表
     * @param userId 用户ID
     * @return 已读消息ID列表
     */
    @Select("<script>" +
            "SELECT message_id FROM tb_group_message_read " +
            "WHERE user_id = #{userId} " +
            "AND message_id IN " +
            "<foreach collection='messageIds' item='id' open='(' separator=',' close=')'>" +
            "#{id}" +
            "</foreach>" +
            "</script>")
    List<Long> selectUserReadMessageIds(@Param("messageIds") List<Long> messageIds,
                                        @Param("userId") Long userId);
    
    /**
     * 获取群组中用户未读的消息数量
     * @param groupId 群组ID
     * @param userId 用户ID
     * @return 未读消息数量
     */
    @Select("SELECT COUNT(*) FROM tb_chat_message m " +
            "WHERE m.session_type = 'GROUP' " +
            "AND m.receiver_id = #{groupId} " +
            "AND m.sender_id != #{userId} " +
            "AND m.is_deleted = 0 " +
            "AND NOT EXISTS (" +
            "  SELECT 1 FROM tb_group_message_read r " +
            "  WHERE r.message_id = m.id AND r.user_id = #{userId}" +
            ")")
    int countUnreadMessages(@Param("groupId") Long groupId, @Param("userId") Long userId);

    /**
     * 批量插入已读记录（依赖 message_id + user_id 唯一约束避免重复）
     * @param messageIds 消息ID列表
     * @param groupId 群组ID
     * @param userId 用户ID
     * @param readTime 已读时间
     * @return 影响行数
     */
    @Insert("<script>" +
            "INSERT INTO tb_group_message_read (message_id, group_id, user_id, read_time) VALUES " +
            "<foreach collection='messageIds' item='messageId' separator=','>" +
            "(#{messageId}, #{groupId}, #{userId}, #{readTime})" +
            "</foreach>" +
            " ON DUPLICATE KEY UPDATE read_time = VALUES(read_time)" +
            "</script>")
    int batchInsertReads(@Param("messageIds") List<Long> messageIds,
                         @Param("groupId") Long groupId,
                         @Param("userId") Long userId,
                         @Param("readTime") java.time.LocalDateTime readTime);
}
