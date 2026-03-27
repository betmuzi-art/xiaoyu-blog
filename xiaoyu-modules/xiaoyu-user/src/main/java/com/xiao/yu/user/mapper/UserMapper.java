package com.xiao.yu.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiao.yu.user.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface UserMapper extends BaseMapper<User> {

    /**
     * 根据用户ID查询该用户拥有的所有角色代码
     * 用于登录时将角色信息放入 JWT Token
     *
     * @param userId 用户ID
     * @return 角色代码列表（如 ["ROLE_USER", "ROLE_ADMIN"]）
     */
    @Select("SELECT r.code " +
            "FROM tb_role r " +
            "INNER JOIN tb_user_role ur ON r.id = ur.role_id " +
            "WHERE ur.user_id = #{userId}")
    List<String> selectRoleCodesByUserId(@Param("userId") Long userId);

    /**
     * 批量查询多个用户的角色代码
     * 避免在循环中逐个查询导致 N+1 问题
     *
     * @param userIds 用户ID列表
     * @return 包含 userId 和 roleCode 的 Map 列表
     */
    @Select("<script>" +
            "SELECT ur.user_id AS userId, r.code AS roleCode " +
            "FROM tb_role r " +
            "INNER JOIN tb_user_role ur ON r.id = ur.role_id " +
            "WHERE ur.user_id IN " +
            "<foreach collection='userIds' item='id' open='(' separator=',' close=')'>" +
            "#{id}" +
            "</foreach>" +
            "</script>")
    List<Map<String, Object>> selectBatchRoleCodes(@Param("userIds") List<Long> userIds);

    /**
     * 按日期范围分组统计每日新增用户数
     * 用一条 SQL 替代循环中的多次 count 查询
     *
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return 包含 dt（日期）和 cnt（数量）的 Map 列表
     */
    @Select("SELECT DATE(create_time) AS dt, COUNT(*) AS cnt " +
            "FROM sys_user " +
            "WHERE create_time >= #{startDate} AND create_time <= #{endDate} " +
            "GROUP BY DATE(create_time)")
    List<Map<String, Object>> countByDateRange(@Param("startDate") LocalDateTime startDate,
                                                @Param("endDate") LocalDateTime endDate);

    /**
     * 原子性地增加用户经验值
     * 使用数据库层面的原子操作，避免竞态条件
     *
     * @param userId 用户ID
     * @param experience 增加的经验值
     * @return 影响的行数
     */
    @Update("UPDATE sys_user SET experience = experience + #{experience} WHERE id = #{userId}")
    int addExperienceAtomic(@Param("userId") Long userId, @Param("experience") Integer experience);

    /**
     * 原子性地扣减用户经验值
     * 仅当当前经验值足够时才会成功，避免扣成负数
     *
     * @param userId 用户ID
     * @param experience 扣减的经验值
     * @return 影响的行数
     */
    @Update("UPDATE sys_user SET experience = experience - #{experience} " +
            "WHERE id = #{userId} AND experience >= #{experience}")
    int deductExperienceAtomic(@Param("userId") Long userId, @Param("experience") Integer experience);
}
