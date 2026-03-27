package com.xiao.yu.content.controller;

import com.xiao.yu.common.result.Result;
import com.xiao.yu.content.vo.CreatorStatsVO;
import com.xiao.yu.content.vo.TrendDataVO;
import com.xiao.yu.content.service.CreatorService;
import com.xiao.yu.framework.web.BaseController;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 创作者中心控制器
 */
@RestController
@RequestMapping("/api/creator")
public class CreatorController extends BaseController {

    @Autowired
    private CreatorService creatorService;

    /**
     * 获取数据概览
     */
    @GetMapping("/stats")
    public Result<CreatorStatsVO> getStats() {
        Long userId = getCurrentUserIdOrThrow();
        CreatorStatsVO vo = creatorService.getStats(userId);
        return Result.success(vo);
    }

    /**
     * 获取趋势数据
     */
    @GetMapping("/trend")
    public Result<List<TrendDataVO>> getTrend() {
        Long userId = getCurrentUserIdOrThrow();
        List<TrendDataVO> list = creatorService.getTrendData(userId);
        return Result.success(list);
    }
}
