package com.xiao.yu.message.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiao.yu.message.entity.Comment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface CommentMapper extends BaseMapper<Comment> {
    // 查询某条留言的所有已审核通过的评论
    @Select("SELECT * FROM tb_comment WHERE message_id = #{messageId} AND (status = 1 OR status IS NULL) ORDER BY create_time DESC")
    List<Comment> selectCommentsByMsgId(Long messageId);

    // 查询某条留言的评论：已审核通过的 + 当前用户自己的待审核评论
    @Select("<script>" +
            "SELECT * FROM tb_comment WHERE message_id = #{messageId} AND (" +
            "  (status = 1 OR status IS NULL)" +
            "  <if test='userId != null'> OR (status = 0 AND user_id = #{userId})</if>" +
            ") ORDER BY create_time DESC" +
            "</script>")
    List<Comment> selectCommentsByMsgIdWithPending(@org.apache.ibatis.annotations.Param("messageId") Long messageId,
                                                    @org.apache.ibatis.annotations.Param("userId") Long userId);
}
