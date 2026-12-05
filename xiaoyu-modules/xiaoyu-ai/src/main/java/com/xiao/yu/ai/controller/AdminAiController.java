package com.xiao.yu.ai.controller;

import com.xiao.yu.ai.service.AiAdminService;
import com.xiao.yu.ai.vo.AiStatusVO;
import com.xiao.yu.ai.vo.AiTestVO;
import com.xiao.yu.common.result.Result;
import com.xiao.yu.framework.web.BaseController;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 管理端 AI 运营接口。
 *
 * <p>路径位于 /api/admin/** 下，由 SaTokenConfig 统一校验 ROLE_ADMIN。
 */
@Slf4j
@RestController
@RequestMapping("/api/admin/ai")
@RequiredArgsConstructor
public class AdminAiController extends BaseController {

    private final AiAdminService adminService;

    /**
     * AI 状态总览（配置是否就绪、各能力开关、今日调用量）。
     */
    @GetMapping("/status")
    public Result<AiStatusVO> status() {
        return Result.success(adminService.getStatus());
    }

    /**
     * 连通性测试。
     */
    @PostMapping("/test")
    public Result<AiTestVO> test() {
        return Result.success(adminService.testConnection());
    }

    /**
     * 读取 AI 配置（密钥脱敏）。
     *
     * <p>与通用的 /api/admin/sys-config/ai 相比，这里额外做密钥脱敏，
     * 前端配置页优先使用本接口。
     */
    @GetMapping("/config")
    public Result<Map<String, String>> config() {
        return Result.success(adminService.getConfigForAdmin());
    }

    /**
     * 保存 AI 配置（识别脱敏回填，保留原密钥）。
     */
    @PostMapping("/config")
    public Result<Void> saveConfig(@org.springframework.web.bind.annotation.RequestBody Map<String, String> configs) {
        adminService.saveConfig(configs);
        return Result.success(null);
    }
}
