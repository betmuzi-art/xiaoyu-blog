package com.xiao.yu.content.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiao.yu.content.entity.ArticleCategory;
import org.apache.ibatis.annotations.Mapper;

/**
 * 文章分类 Mapper
 */
@Mapper
public interface ArticleCategoryMapper extends BaseMapper<ArticleCategory> {
}
