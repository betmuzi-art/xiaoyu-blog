package com.xiao.yu.admin.controller;

import com.xiao.yu.admin.service.AdminDashboardService;
import com.xiao.yu.common.result.Result;
import com.xiao.yu.framework.web.BaseController;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 管理端仪表盘控制器。
 * 提供后台统计概览接口。
 */
@Slf4j
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminDashboardController extends BaseController {

    private final AdminDashboardService adminDashboardService;

    /**
     * 获取统计数据（概览、趋势、分类分布、系统资源）
     * @return 统计数据
     */
    @GetMapping("/stats")
    public Result<Map<String, Object>> getStats() {
        return Result.success(adminDashboardService.getStats());
    }
}