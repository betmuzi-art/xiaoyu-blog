package com.xiao.yu.content.service;

import com.xiao.yu.content.vo.CreatorStatsVO;
import com.xiao.yu.content.vo.TrendDataVO;
import java.util.List;

/**
 * 创作者服务接口
 */
public interface CreatorService {

    /**
     * 获取创作者数据概览
     */
    CreatorStatsVO getStats(Long userId);

    /**
     * 获取最近7天趋势数据 (模拟或查询统计表)
     */
    List<TrendDataVO> getTrendData(Long userId);
}
