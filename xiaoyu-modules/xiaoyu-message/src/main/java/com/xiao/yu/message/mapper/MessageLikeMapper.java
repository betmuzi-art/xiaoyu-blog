package com.xiao.yu.message.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiao.yu.message.entity.MessageLike;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface MessageLikeMapper extends BaseMapper<MessageLike> {

    /**
     * 通过 JOIN 查询用户获得的总点赞数
     * 避免使用 inSql 子查询拼接 userId，防止 SQL 注入并提升性能
     *
     * @param userId 用户ID
     * @return 该用户所有留言获得的点赞总数
     */
    @Select("SELECT COUNT(*) FROM tb_message_like ml " +
            "INNER JOIN tb_message m ON ml.message_id = m.id " +
            "WHERE m.user_id = #{userId}")
    Long countLikesByUserId(@Param("userId") Long userId);
}
