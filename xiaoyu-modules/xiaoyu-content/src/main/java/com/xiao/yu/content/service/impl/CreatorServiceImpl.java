package com.xiao.yu.content.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.xiao.yu.content.entity.Article;
import com.xiao.yu.user.entity.UserFollow;
import com.xiao.yu.content.mapper.ArticleMapper;
import com.xiao.yu.user.mapper.UserFollowMapper;
import com.xiao.yu.content.vo.CreatorStatsVO;
import com.xiao.yu.content.vo.TrendDataVO;
import com.xiao.yu.content.service.CreatorService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

@Service
@RequiredArgsConstructor
public class CreatorServiceImpl implements CreatorService {

    private final ArticleMapper articleMapper;
    private final UserFollowMapper followMapper;

    @Override
    public CreatorStatsVO getStats(Long userId) {
        Long articleCount = articleMapper.selectCount(new LambdaQueryWrapper<Article>()
                .eq(Article::getAuthorId, userId).eq(Article::getStatus, 1));
        QueryWrapper<Article> query = new QueryWrapper<>();
        query.select("IFNULL(SUM(views), 0) as views", "IFNULL(SUM(likes), 0) as likes").eq("author_id", userId);
        Map<String, Object> map = articleMapper.selectMaps(query).get(0);
        Long totalViews = Long.valueOf(map.get("views").toString());
        Long totalLikes = Long.valueOf(map.get("likes").toString());
        Long totalFans = followMapper.selectCount(new LambdaQueryWrapper<UserFollow>().eq(UserFollow::getFollowingId, userId));
        return CreatorStatsVO.builder().articleCount(articleCount.intValue()).totalViews(totalViews).totalLikes(totalLikes).totalFans(totalFans).build();
    }

    @Override
    public List<TrendDataVO> getTrendData(Long userId) {
        List<TrendDataVO> list = new ArrayList<>();
        LocalDate today = LocalDate.now();
        Random random = new Random();
        for (int i = 6; i >= 0; i--) {
            LocalDate date = today.minusDays(i);
            list.add(TrendDataVO.builder().date(date.format(DateTimeFormatter.ofPattern("MM-dd"))).value((long) random.nextInt(100)).build());
        }
        return list;
    }
}
