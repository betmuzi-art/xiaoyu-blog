package com.xiao.yu.content.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiao.yu.content.entity.ArticleComment;
import org.apache.ibatis.annotations.Mapper;

/**
 * 文章评论 Mapper
 */
@Mapper
public interface ArticleCommentMapper extends BaseMapper<ArticleComment> {
}
