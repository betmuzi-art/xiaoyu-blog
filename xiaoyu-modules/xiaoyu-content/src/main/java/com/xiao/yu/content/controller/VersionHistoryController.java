package com.xiao.yu.content.controller;

import com.xiao.yu.common.result.PageResult;
import com.xiao.yu.common.result.Result;
import com.xiao.yu.content.dto.RollbackRequestDto;
import com.xiao.yu.content.enums.VersionContentType;
import com.xiao.yu.content.vo.ContentVersionVO;
import com.xiao.yu.content.vo.VersionDiffVO;
import com.xiao.yu.content.service.ContentVersionService;
import com.xiao.yu.framework.web.BaseController;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

/**
 * 版本历史控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/version-history")
@RequiredArgsConstructor
public class VersionHistoryController extends BaseController {

    private final ContentVersionService contentVersionService;

    /**
     * 获取版本历史列表（分页）
     */
    @GetMapping("/{contentType}/{contentId}/list")
    public Result<PageResult<ContentVersionVO>> getVersionList(
            @PathVariable String contentType,
            @PathVariable Long contentId,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size) {

        VersionContentType typeEnum = parseContentType(contentType);
        var mybatisPage = contentVersionService.getVersionList(typeEnum, contentId, page, size);
        return Result.success(PageResult.of(
                mybatisPage.getRecords(), mybatisPage.getTotal(),
                mybatisPage.getCurrent(), mybatisPage.getSize(),
                mybatisPage.getPages(), mybatisPage.hasPrevious(), mybatisPage.hasNext()));
    }

    /**
     * 获取指定版本详情
     */
    @GetMapping("/{contentType}/{contentId}/version/{versionNumber}")
    public Result<ContentVersionVO> getVersion(
            @PathVariable String contentType,
            @PathVariable Long contentId,
            @PathVariable Integer versionNumber) {

        VersionContentType typeEnum = parseContentType(contentType);
        ContentVersionVO vo = contentVersionService.getVersion(typeEnum, contentId, versionNumber);
        return Result.success(vo);
    }

    /**
     * 对比两个版本的差异
     */
    @GetMapping("/{contentType}/{contentId}/diff")
    public Result<VersionDiffVO> diffVersions(
            @PathVariable String contentType,
            @PathVariable Long contentId,
            @RequestParam Integer from,
            @RequestParam Integer to) {

        VersionContentType typeEnum = parseContentType(contentType);
        VersionDiffVO diffVO = contentVersionService.diffVersions(typeEnum, contentId, from, to);
        return Result.success(diffVO);
    }

    /**
     * 回滚到指定版本（需登录和权限校验）
     */
    @PostMapping("/{contentType}/{contentId}/rollback")
    public Result<String> rollback(
            @PathVariable String contentType,
            @PathVariable Long contentId,
            @RequestBody @Valid RollbackRequestDto dto) {

        VersionContentType typeEnum = parseContentType(contentType);
        Long userId = getCurrentUserIdOrThrow();
        log.info("用户 {} 请求回滚 {} #{} 到版本 {}", userId, contentType, contentId, dto.getTargetVersion());
        contentVersionService.rollbackToVersion(typeEnum, contentId, dto.getTargetVersion(), userId, dto.getEditReason());
        return Result.success();
    }

    /**
     * 将路径参数转换为 VersionContentType
     * @param contentType 路径参数，如 "article" 或 "message"
     * @return VersionContentType 枚举值
     * @throws IllegalArgumentException 如果类型不支持
     */
    private VersionContentType parseContentType(String contentType) {
        try {
            return VersionContentType.valueOf(contentType.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("不支持的内容类型: " + contentType);
        }
    }
}
