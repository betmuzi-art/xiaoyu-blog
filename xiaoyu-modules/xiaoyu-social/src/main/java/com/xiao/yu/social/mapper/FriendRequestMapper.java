package com.xiao.yu.social.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiao.yu.social.entity.FriendRequest;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 好友申请 Mapper 接口
 */
@Mapper
public interface FriendRequestMapper extends BaseMapper<FriendRequest> {
    
    /**
     * 查询用户收到的好友申请
     * @param userId 用户ID
     * @return 好友申请列表
     */
    @Select("SELECT fr.*, u.nickname as from_user_nickname, u.avatar_url, u.avatar_color " +
            "FROM tb_friend_request fr " +
            "INNER JOIN sys_user u ON fr.from_user_id = u.id " +
            "WHERE fr.to_user_id = #{userId} " +
            "ORDER BY fr.create_time DESC")
    List<FriendRequest> selectReceivedRequests(@Param("userId") Long userId);
    
    /**
     * 查询用户发送的好友申请
     * @param userId 用户ID
     * @return 好友申请列表
     */
    @Select("SELECT fr.*, u.nickname as to_user_nickname, u.avatar_url, u.avatar_color " +
            "FROM tb_friend_request fr " +
            "INNER JOIN sys_user u ON fr.to_user_id = u.id " +
            "WHERE fr.from_user_id = #{userId} " +
            "ORDER BY fr.create_time DESC")
    List<FriendRequest> selectSentRequests(@Param("userId") Long userId);
    
    /**
     * 查询待处理的好友申请数量
     * @param userId 用户ID
     * @return 待处理数量
     */
    @Select("SELECT COUNT(*) FROM tb_friend_request " +
            "WHERE to_user_id = #{userId} AND status = 0")
    int countPendingRequests(@Param("userId") Long userId);
    
    /**
     * 检查是否已存在好友申请
     * @param fromUserId 申请人ID
     * @param toUserId 接收人ID
     * @return 是否存在
     */
    @Select("SELECT COUNT(*) > 0 FROM tb_friend_request " +
            "WHERE from_user_id = #{fromUserId} " +
            "AND to_user_id = #{toUserId} " +
            "AND status = 0")
    boolean existsPendingRequest(@Param("fromUserId") Long fromUserId, 
                                 @Param("toUserId") Long toUserId);
}
