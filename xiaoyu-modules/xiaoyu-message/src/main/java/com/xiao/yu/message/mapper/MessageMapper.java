package com.xiao.yu.message.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xiao.yu.message.entity.Message;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface MessageMapper extends BaseMapper<Message> {
    
    /**
     * 一次性 JOIN 查询 Message + User + Category
     * 返回 Map 结构，包含所有需要的字段
     */
    @Select("<script>" +
            "SELECT " +
            "  m.id, m.user_id, m.content, m.category_id, m.color, m.views, m.status, m.create_time, " +
            "  u.nickname AS author_nickname, u.avatar_color AS author_color, u.avatar_url AS author_avatar_url, " +
            "  c.name AS category_name " +
            "FROM tb_message m " +
            "LEFT JOIN sys_user u ON m.user_id = u.id " +
            "LEFT JOIN tb_category c ON m.category_id = c.id " +
            "WHERE 1=1 " +
            "AND ((m.status IS NULL OR m.status = 1)" +
            "<if test='currentUserId != null'> OR (m.status = 0 AND m.user_id = #{currentUserId})</if>" +
            ") " +
            "<if test='categoryId != null'> AND m.category_id = #{categoryId} </if>" +
            "<if test='keyword != null and keyword != \"\"'> AND m.content LIKE CONCAT('%', #{keyword}, '%') </if>" +
            "<if test='filterUserId != null'> AND m.user_id = #{filterUserId} </if>" +
            "<if test='likedMessageIds != null and likedMessageIds.size() > 0'> " +
            "  AND m.id IN " +
            "  <foreach collection='likedMessageIds' item='id' open='(' separator=',' close=')'> #{id} </foreach>" +
            "</if>" +
            "ORDER BY m.create_time DESC" +
            "</script>")
    List<Map<String, Object>> selectMessageWithDetails(
            @Param("categoryId") Long categoryId,
            @Param("keyword") String keyword,
            @Param("filterUserId") Long filterUserId,
            @Param("likedMessageIds") List<Long> likedMessageIds,
            @Param("currentUserId") Long currentUserId
    );
    
    /**
     * 分页版本的 JOIN 查询
     */
    @Select("<script>" +
            "SELECT " +
            "  m.id, m.user_id, m.content, m.category_id, m.color, m.views, m.status, m.create_time, " +
            "  u.nickname AS author_nickname, u.avatar_color AS author_color, u.avatar_url AS author_avatar_url, " +
            "  c.name AS category_name " +
            "FROM tb_message m " +
            "LEFT JOIN sys_user u ON m.user_id = u.id " +
            "LEFT JOIN tb_category c ON m.category_id = c.id " +
            "WHERE 1=1 " +
            "AND ((m.status IS NULL OR m.status = 1)" +
            "<if test='currentUserId != null'> OR (m.status = 0 AND m.user_id = #{currentUserId})</if>" +
            ") " +
            "<if test='categoryId != null'> AND m.category_id = #{categoryId} </if>" +
            "<if test='keyword != null and keyword != \"\"'> AND m.content LIKE CONCAT('%', #{keyword}, '%') </if>" +
            "<if test='filterUserId != null'> AND m.user_id = #{filterUserId} </if>" +
            "<if test='likedMessageIds != null and likedMessageIds.size() > 0'> " +
            "  AND m.id IN " +
            "  <foreach collection='likedMessageIds' item='id' open='(' separator=',' close=')'> #{id} </foreach>" +
            "</if>" +
            "ORDER BY m.create_time DESC" +
            "</script>")
    Page<Map<String, Object>> selectMessageWithDetailsPage(
            Page<Map<String, Object>> page,
            @Param("categoryId") Long categoryId,
            @Param("keyword") String keyword,
            @Param("filterUserId") Long filterUserId,
            @Param("likedMessageIds") List<Long> likedMessageIds,
            @Param("currentUserId") Long currentUserId
    );
    
    /**
     * 增量更新浏览量
     */
    @Update("UPDATE tb_message SET views = views + #{increment} WHERE id = #{messageId}")
    int incrementViews(@Param("messageId") Long messageId, @Param("increment") int increment);

    /**
     * 按日期范围分组统计每日新增留言数
     */
    @Select("SELECT DATE(create_time) AS dt, COUNT(*) AS cnt " +
            "FROM tb_message " +
            "WHERE create_time >= #{startDate} AND create_time <= #{endDate} " +
            "GROUP BY DATE(create_time)")
    List<Map<String, Object>> countByDateRange(@Param("startDate") LocalDateTime startDate,
                                                @Param("endDate") LocalDateTime endDate);
}
