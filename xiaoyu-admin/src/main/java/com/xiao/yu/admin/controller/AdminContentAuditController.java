package com.xiao.yu.admin.controller;

import com.xiao.yu.admin.dto.request.ContentAuditDto;
import com.xiao.yu.admin.dto.response.PendingContentVO;
import com.xiao.yu.admin.service.AdminContentAuditService;
import com.xiao.yu.common.result.PageResult;
import com.xiao.yu.common.result.Result;
import com.xiao.yu.framework.web.BaseController;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

/**
 * 管理端内容审核控制器。
 * 负责文章/留言的待审查询、单条审核、批量审核。
 */
@Slf4j
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminContentAuditController extends BaseController {

    private final AdminContentAuditService adminContentAuditService;

    /**
     * 分页查询待审核内容
     * @param type 内容类型
     * @param page 页码
     * @param pageSize 每页大小
     * @return 待审核内容分页结果
     */
    @GetMapping("/pending-content")
    public Result<PageResult<PendingContentVO>> getPendingContent(
            @RequestParam(defaultValue = "article") String type,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer pageSize) {
        return Result.success(adminContentAuditService.getPendingContent(type, page, pageSize));
    }

    /**
     * 审核单条内容
     * @param type 内容类型
     * @param id 内容ID
     * @param status 审核状态
     * @return 审核结果
     */
    @PutMapping("/content/{type}/{id}/audit")
    public Result<Void> auditContent(
            @PathVariable String type,
            @PathVariable Long id,
            @RequestParam Integer status) {
        adminContentAuditService.auditContent(type, id, status);
        return Result.success(null);
    }

    /**
     * 批量审核内容
     * @param type 内容类型
     * @param dto 审核信息
     * @return 批量审核结果
     */
    @PutMapping("/content/{type}/batch-audit")
    public Result<Void> batchAuditContent(
            @PathVariable String type,
            @RequestBody ContentAuditDto dto) {
        adminContentAuditService.batchAuditContent(type, dto.getIds(), dto.getStatus());
        return Result.success(null);
    }
}