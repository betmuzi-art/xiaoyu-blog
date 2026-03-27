package com.xiao.yu.admin.controller;

import com.xiao.yu.admin.dto.response.AdminMomentVO;
import com.xiao.yu.admin.service.AdminMomentService;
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
 * 管理端说说管理控制器
 * 提供说说的查询、状态更新和删除功能
 */
@RestController
@RequestMapping("/api/admin/moments")
@RequiredArgsConstructor
public class AdminMomentController extends BaseController {

    private final AdminMomentService adminMomentService;

    /**
     * 分页查询说说列表
     * @param page 页码
     * @param pageSize 每页大小
     * @param keyword 搜索关键词
     * @param status 说说状态
     * @return 说说分页结果
     */
    @GetMapping
    public Result<PageResult<AdminMomentVO>> page(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status) {
        return Result.success(adminMomentService.getMomentPage(page, pageSize, keyword, status));
    }

    /**
     * 更新说说状态
     * @param id 说说ID
     * @param status 新状态
     * @return 更新结果
     */
    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        adminMomentService.updateMomentStatus(id, status);
        return Result.success(null);
    }

    /**
     * 删除说说
     * @param id 说说ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        adminMomentService.deleteMoment(id);
        return Result.success(null);
    }
}