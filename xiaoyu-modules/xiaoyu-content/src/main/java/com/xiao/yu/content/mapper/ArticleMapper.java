package com.xiao.yu.content.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiao.yu.content.entity.Article;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface ArticleMapper extends BaseMapper<Article> {
    
    /**
     * 增量更新浏览量
     * 使用 SQL 增量更新，避免并发问题
     * 
     * @param articleId 文章ID
     * @param increment 增量值
     * @return 更新的行数
     */
    @Update("UPDATE tb_article SET views = views + #{increment} WHERE id = #{articleId}")
    int incrementViews(@Param("articleId") Long articleId, @Param("increment") int increment);

    /**
     * 按日期范围分组统计每日新增文章数
     * 用一条 SQL 替代循环中的多次 count 查询
     */
    @Select("SELECT DATE(create_time) AS dt, COUNT(*) AS cnt " +
            "FROM tb_article " +
            "WHERE create_time >= #{startDate} AND create_time <= #{endDate} " +
            "GROUP BY DATE(create_time)")
    List<Map<String, Object>> countByDateRange(@Param("startDate") LocalDateTime startDate,
                                                @Param("endDate") LocalDateTime endDate);
}
