package com.xiao.yu.message.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xiao.yu.common.exception.ForbiddenException;
import com.xiao.yu.common.result.PageResult;
import com.xiao.yu.common.result.Result;
import com.xiao.yu.framework.web.BaseController;
import com.xiao.yu.framework.web.PageUtils;
import com.xiao.yu.message.dto.MomentDto;
import com.xiao.yu.message.service.MomentService;
import com.xiao.yu.message.support.MomentPermissionInitializer;
import com.xiao.yu.message.vo.MomentVO;
import com.xiao.yu.user.service.PermissionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/moments")
@RequiredArgsConstructor
public class MomentController extends BaseController {

    private final MomentService momentService;
    private final PermissionService permissionService;
    private final MomentPermissionInitializer momentPermissionInitializer;

    @GetMapping
    public Result<PageResult<MomentVO>> list(
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "10") Integer pageSize
    ) {
        Page<MomentVO> mybatisPlusPage = momentService.getMomentPage(page, pageSize);
        return Result.success(PageUtils.toPageResult(mybatisPlusPage));
    }

    @PostMapping
    public Result<MomentVO> create(@Valid @RequestBody MomentDto dto) {
        Long userId = getCurrentUserIdOrThrow();
        momentPermissionInitializer.ensureInitialized();
        if (!permissionService.hasPermission(userId, MomentPermissionInitializer.MOMENT_CREATE_PERMISSION)) {
            throw new ForbiddenException("您的角色暂无「发布说说」权限，请联系管理员开通");
        }
        return Result.success(momentService.createMoment(dto, userId));
    }

    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable Long id) {
        Long userId = getCurrentUserIdOrThrow();
        boolean success = momentService.deleteMoment(id, userId);
        return success ? Result.success(true) : Result.fail("删除失败，无权限或说说不存在");
    }
}