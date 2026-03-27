package com.xiao.yu.social.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiao.yu.social.entity.GroupMember;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 群成员 Mapper 接口
 */
@Mapper
public interface GroupMemberMapper extends BaseMapper<GroupMember> {
    
    /**
     * 查询群组的所有成员
     * @param groupId 群组ID
     * @return 成员列表
     */
    @Select("SELECT gm.*, u.nickname, u.avatar_url, u.avatar_color " +
            "FROM tb_group_member gm " +
            "INNER JOIN sys_user u ON gm.user_id = u.id " +
            "WHERE gm.group_id = #{groupId} " +
            "ORDER BY gm.join_time ASC")
    List<GroupMember> selectGroupMembers(@Param("groupId") Long groupId);
    
    /**
     * 查询群组的所有成员ID
     * @param groupId 群组ID
     * @return 成员ID列表
     */
    @Select("SELECT user_id FROM tb_group_member " +
            "WHERE group_id = #{groupId}")
    List<Long> selectGroupMemberIds(@Param("groupId") Long groupId);
    
    /**
     * 查询用户加入的所有群组ID（用于缓存）
     * @param userId 用户ID
     * @return 群组ID集合
     */
    @Select("SELECT group_id FROM tb_group_member " +
            "WHERE user_id = #{userId}")
    java.util.Set<Long> selectGroupIdsByUserId(@Param("userId") Long userId);
    
    /**
     * 查询群组的所有成员ID（返回Set，用于缓存）
     * @param groupId 群组ID
     * @return 成员ID集合
     */
    @Select("SELECT user_id FROM tb_group_member " +
            "WHERE group_id = #{groupId}")
    java.util.Set<Long> selectUserIdsByGroupId(@Param("groupId") Long groupId);
    
    /**
     * 检查用户是否为群成员
     * @param groupId 群组ID
     * @param userId 用户ID
     * @return 是否为群成员
     */
    @Select("SELECT COUNT(*) > 0 FROM tb_group_member " +
            "WHERE group_id = #{groupId} AND user_id = #{userId}")
    boolean isMember(@Param("groupId") Long groupId, 
                    @Param("userId") Long userId);
    
    /**
     * 检查用户是否为群主或管理员
     * @param groupId 群组ID
     * @param userId 用户ID
     * @return 是否为管理员
     */
    @Select("SELECT COUNT(*) > 0 FROM tb_group_member " +
            "WHERE group_id = #{groupId} " +
            "AND user_id = #{userId} " +
            "AND role IN ('OWNER', 'ADMIN')")
    boolean isAdmin(@Param("groupId") Long groupId, 
                   @Param("userId") Long userId);
    
    /**
     * 查询用户在群组中的角色
     * @param groupId 群组ID
     * @param userId 用户ID
     * @return 角色
     */
    @Select("SELECT role FROM tb_group_member " +
            "WHERE group_id = #{groupId} AND user_id = #{userId}")
    String selectMemberRole(@Param("groupId") Long groupId, 
                           @Param("userId") Long userId);
    
    /**
     * 批量查询用户在多个群组中的角色
     * @param groupIds 群组ID列表
     * @param userId 用户ID
     * @return 包含 group_id 和 role 的 Map 列表
     */
    @Select("<script>" +
            "SELECT group_id, role FROM tb_group_member " +
            "WHERE user_id = #{userId} " +
            "AND group_id IN " +
            "<foreach collection='groupIds' item='id' open='(' separator=',' close=')'>" +
            "#{id}" +
            "</foreach>" +
            "</script>")
    List<java.util.Map<String, Object>> selectMemberRolesBatch(@Param("groupIds") List<Long> groupIds,
                                                                @Param("userId") Long userId);
}
