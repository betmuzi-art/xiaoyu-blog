package com.xiao.yu.social.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiao.yu.social.entity.Friend;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 好友关系 Mapper 接口
 */
@Mapper
public interface FriendMapper extends BaseMapper<Friend> {
    
    /**
     * 查询用户的所有好友ID列表
     * @param userId 用户ID
     * @return 好友ID列表
     */
    @Select("SELECT friend_id FROM tb_friend " +
            "WHERE user_id = #{userId} AND status = 1")
    List<Long> selectFriendIds(@Param("userId") Long userId);
    
    /**
     * 查询用户的所有好友关系（用于缓存）
     * @param userId 用户ID
     * @return 好友关系列表
     */
    @Select("SELECT * FROM tb_friend " +
            "WHERE user_id = #{userId} AND status = 1")
    List<Friend> selectFriendsByUserId(@Param("userId") Long userId);
    
    /**
     * 查询用户的好友列表（包含好友信息）
     * @param userId 用户ID
     * @return 好友列表
     */
    @Select("SELECT f.*, u.nickname, u.avatar_url, u.avatar_color " +
            "FROM tb_friend f " +
            "INNER JOIN sys_user u ON f.friend_id = u.id " +
            "WHERE f.user_id = #{userId} AND f.status = 1 " +
            "ORDER BY f.create_time DESC")
    List<Friend> selectFriendsWithInfo(@Param("userId") Long userId);
    
    /**
     * 检查是否为好友关系
     * @param userId 用户ID
     * @param friendId 好友ID
     * @return 是否为好友
     */
    @Select("SELECT COUNT(*) > 0 FROM tb_friend " +
            "WHERE user_id = #{userId} " +
            "AND friend_id = #{friendId} " +
            "AND status = 1")
    boolean isFriend(@Param("userId") Long userId, 
                    @Param("friendId") Long friendId);
    
    /**
     * 查询互为好友的关系
     * @param userId1 用户1 ID
     * @param userId2 用户2 ID
     * @return 好友关系列表
     */
    @Select("SELECT * FROM tb_friend " +
            "WHERE (user_id = #{userId1} AND friend_id = #{userId2}) " +
            "   OR (user_id = #{userId2} AND friend_id = #{userId1})")
    List<Friend> selectMutualFriendship(@Param("userId1") Long userId1, 
                                       @Param("userId2") Long userId2);
    
    /**
     * 检查两个用户是否互为好友
     * @param userId1 用户1 ID
     * @param userId2 用户2 ID
     * @return 是否互为好友
     */
    @Select("SELECT COUNT(*) > 0 FROM tb_friend " +
            "WHERE user_id = #{userId1} " +
            "AND friend_id = #{userId2} " +
            "AND status = 1")
    boolean areFriends(@Param("userId1") Long userId1, 
                      @Param("userId2") Long userId2);
}
