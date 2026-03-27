package com.xiao.yu.admin.controller;

import com.xiao.yu.admin.dto.response.AdminBarrageVO;
import com.xiao.yu.admin.service.AdminBarrageService;
import com.xiao.yu.common.result.PageResult;
import com.xiao.yu.common.result.Result;
import com.xiao.yu.framework.web.BaseController;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端弹幕管理控制器
 * 提供弹幕的查询、状态更新和删除功能
 */
@RestController
@RequestMapping("/api/admin/barrages")
@RequiredArgsConstructor
public class AdminBarrageController extends BaseController {

    private final AdminBarrageService adminBarrageService;

    /**
     * 分页查询弹幕列表
     * @param page 页码
     * @param pageSize 每页大小
     * @param keyword 搜索关键词
     * @param status 弹幕状态
     * @return 弹幕分页结果
     */
    @GetMapping
    public Result<PageResult<AdminBarrageVO>> page(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status) {
        return Result.success(adminBarrageService.getBarragePage(page, pageSize, keyword, status));
    }

    /**
     * 更新弹幕状态
     * @param id 弹幕ID
     * @param status 新状态
     * @return 更新结果
     */
    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        adminBarrageService.updateBarrageStatus(id, status);
        return Result.success(null);
    }

    /**
     * 删除弹幕
     * @param id 弹幕ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        adminBarrageService.deleteBarrage(id);
        return Result.success(null);
    }
}