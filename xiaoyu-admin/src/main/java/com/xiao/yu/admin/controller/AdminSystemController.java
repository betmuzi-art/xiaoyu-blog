package com.xiao.yu.admin.controller;

import com.xiao.yu.admin.service.AdminSystemService;
import com.xiao.yu.common.result.PageResult;
import com.xiao.yu.common.result.Result;
import com.xiao.yu.framework.web.BaseController;
import com.xiao.yu.user.entity.LoginLog;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 管理端系统控制器。
 * 提供登录日志与系统配置相关接口。
 */
@Slf4j
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminSystemController extends BaseController {

    private final AdminSystemService adminSystemService;

    /**
     * 分页查询登录日志
     * @param page 页码
     * @param pageSize 每页大小
     * @param keyword 搜索关键词
     * @param success 登录状态
     * @return 登录日志分页结果
     */
    @GetMapping("/login-logs")
    public Result<PageResult<LoginLog>> getLoginLogs(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Boolean success) {
        return Result.success(adminSystemService.getLoginLogs(page, pageSize, keyword, success));
    }

    /**
     * 清空登录日志
     * @return 清空结果
     */
    @DeleteMapping("/login-logs")
    public Result<Void> clearLoginLogs() {
        adminSystemService.clearLoginLogs();
        return Result.success(null);
    }

    /**
     * 获取指定分组配置
     * @param group 配置分组
     * @return 配置信息
     */
    @GetMapping("/sys-config/{group}")
    public Result<Map<String, String>> getSysConfig(@PathVariable String group) {
        return Result.success(adminSystemService.getSysConfig(group));
    }

    /**
     * 保存指定分组配置
     * @param group 配置分组
     * @param configs 配置信息
     * @return 保存结果
     */
    @PostMapping("/sys-config/{group}")
    public Result<Void> saveSysConfig(@PathVariable String group, @RequestBody Map<String, String> configs) {
        adminSystemService.saveSysConfig(group, configs);
        return Result.success(null);
    }
}