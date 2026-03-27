package com.xiao.yu.social.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiao.yu.social.entity.Group;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 群组 Mapper 接口
 */
@Mapper
public interface GroupMapper extends BaseMapper<Group> {
    
    /**
     * 查询用户加入的所有群组
     * @param userId 用户ID
     * @return 群组列表
     */
    @Select("SELECT g.* FROM tb_group g " +
            "INNER JOIN tb_group_member gm ON g.id = gm.group_id " +
            "WHERE gm.user_id = #{userId} " +
            "AND g.is_deleted = 0 " +
            "ORDER BY gm.join_time DESC")
    List<Group> selectUserGroups(@Param("userId") Long userId);
    
    /**
     * 查询用户创建的群组
     * @param ownerId 群主ID
     * @return 群组列表
     */
    @Select("SELECT * FROM tb_group " +
            "WHERE owner_id = #{ownerId} " +
            "AND is_deleted = 0 " +
            "ORDER BY create_time DESC")
    List<Group> selectGroupsByOwner(@Param("ownerId") Long ownerId);
    
    /**
     * 查询群组成员数量
     * @param groupId 群组ID
     * @return 成员数量
     */
    @Select("SELECT COUNT(*) FROM tb_group_member " +
            "WHERE group_id = #{groupId}")
    int countGroupMembers(@Param("groupId") Long groupId);
    
    /**
     * 批量查询群组成员数量
     * @param groupIds 群组ID列表
     * @return 包含 group_id 和 member_count 的 Map 列表
     */
    @Select("<script>" +
            "SELECT group_id, COUNT(*) AS member_count " +
            "FROM tb_group_member " +
            "WHERE group_id IN " +
            "<foreach collection='groupIds' item='id' open='(' separator=',' close=')'>" +
            "#{id}" +
            "</foreach>" +
            "GROUP BY group_id" +
            "</script>")
    List<java.util.Map<String, Object>> countGroupMembersBatch(@Param("groupIds") List<Long> groupIds);
}
