package com.xiao.yu.admin.controller;

import com.xiao.yu.admin.dto.response.AdminFriendLinkApplicationVO;
import com.xiao.yu.admin.service.AdminFriendLinkApplicationService;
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
 * 管理端友链申请管理控制器
 * 提供友链申请的查询、状态更新和删除功能
 */
@RestController
@RequestMapping("/api/admin/friend-links/applications")
@RequiredArgsConstructor
public class AdminFriendLinkApplicationController extends BaseController {

    private final AdminFriendLinkApplicationService adminFriendLinkApplicationService;

    /**
     * 分页查询友链申请列表
     * @param page 页码
     * @param pageSize 每页大小
     * @param keyword 搜索关键词
     * @param status 申请状态
     * @return 友链申请分页结果
     */
    @GetMapping
    public Result<PageResult<AdminFriendLinkApplicationVO>> page(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status) {
        return Result.success(adminFriendLinkApplicationService.getApplicationPage(page, pageSize, keyword, status));
    }

    /**
     * 更新友链申请状态
     * @param id 申请ID
     * @param status 新状态
     * @return 更新结果
     */
    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        adminFriendLinkApplicationService.updateStatus(id, status, getCurrentUserIdOrThrow());
        return Result.success(null);
    }

    /**
     * 删除友链申请
     * @param id 申请ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        adminFriendLinkApplicationService.delete(id);
        return Result.success(null);
    }
}