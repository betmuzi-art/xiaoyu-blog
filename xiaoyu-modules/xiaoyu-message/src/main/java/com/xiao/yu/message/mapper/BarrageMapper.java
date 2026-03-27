package com.xiao.yu.message.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiao.yu.message.entity.Barrage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface BarrageMapper extends BaseMapper<Barrage> {

    @Select("SELECT b.id, b.user_id, b.content, b.create_time, " +
            "u.nickname AS author_nickname, u.avatar_color AS author_color, u.avatar_url AS author_avatar_url " +
            "FROM tb_barrage b " +
            "LEFT JOIN sys_user u ON b.user_id = u.id " +
            "WHERE b.status = 1 " +
            "ORDER BY b.create_time DESC, b.id DESC " +
            "LIMIT #{limit}")
    List<Map<String, Object>> selectLatestWithAuthor(@Param("limit") Integer limit);

    @Select("SELECT b.id, b.user_id, b.content, b.create_time, " +
            "u.nickname AS author_nickname, u.avatar_color AS author_color, u.avatar_url AS author_avatar_url " +
            "FROM tb_barrage b " +
            "LEFT JOIN sys_user u ON b.user_id = u.id " +
            "WHERE b.id = #{id} " +
            "LIMIT 1")
    Map<String, Object> selectDetailById(@Param("id") Long id);
}
