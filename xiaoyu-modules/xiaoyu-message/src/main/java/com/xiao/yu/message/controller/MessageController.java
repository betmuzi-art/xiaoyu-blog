package com.xiao.yu.message.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xiao.yu.common.exception.ForbiddenException;
import com.xiao.yu.common.exception.UnauthorizedException;
import com.xiao.yu.common.result.PageResult;
import com.xiao.yu.common.result.Result;
import com.xiao.yu.framework.web.BaseController;
import com.xiao.yu.framework.web.PageUtils;
import com.xiao.yu.framework.support.FeatureToggleService;
import com.xiao.yu.message.dto.MessageDto;
import com.xiao.yu.message.service.MessageService;
import com.xiao.yu.message.vo.MessageVO;
import com.xiao.yu.user.service.PermissionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/messages")
@RequiredArgsConstructor
public class MessageController extends BaseController {

    private final MessageService messageService;
    private final PermissionService permissionService;
    private final FeatureToggleService featureToggleService;

    @GetMapping
    public Result<PageResult<MessageVO>> list(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String viewType,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "12") Integer pageSize
    ) {
        featureToggleService.assertMessageEnabled();
        Long currentUserId = getCurrentUserId();
        Long filterUserId = null;
        Boolean onlyLiked = false;

        if ("myPosts".equals(viewType) && currentUserId != null) {
            filterUserId = currentUserId;
        } else if ("myLikes".equals(viewType) && currentUserId != null) {
            onlyLiked = true;
        } else if (userId != null) {
            filterUserId = userId;
        }

        Page<MessageVO> mybatisPlusPage = messageService.getMessageListPage(
                category, keyword, filterUserId, onlyLiked, currentUserId, page, pageSize);
        return Result.success(PageUtils.toPageResult(mybatisPlusPage));
    }

    @GetMapping("/{id}")
    public Result<MessageVO> getById(@PathVariable Long id) {
        featureToggleService.assertMessageEnabled();
        Long currentUserId = getCurrentUserId();
        MessageVO message = messageService.getMessageById(id, currentUserId);
        if (message == null) {
            return Result.fail("留言不存在");
        }
        return Result.success(message);
    }

    @PostMapping
    public Result<Boolean> create(@Valid @RequestBody MessageDto dto) {
        featureToggleService.assertMessageEnabled();
        Long userId = getCurrentUserId();
        if (userId == null) {
            throw new UnauthorizedException("请先登录");
        }
        if (!permissionService.hasPermission(userId, "message:create")) {
            throw new ForbiddenException("您的角色暂无「发布留言」权限，请联系管理员开通");
        }
        return Result.success(messageService.saveMessage(dto, userId));
    }

    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable Long id) {
        featureToggleService.assertMessageEnabled();
        Long userId = getCurrentUserId();
        if (userId == null) {
            throw new UnauthorizedException("请先登录");
        }

        if (isAdmin()) {
            boolean success = messageService.deleteMessage(id, userId);
            return success ? Result.success(true) : Result.fail("删除失败，留言不存在");
        }

        if (!permissionService.hasPermission(userId, "message:delete")) {
            throw new ForbiddenException("您的角色暂无「删除留言」权限，请联系管理员开通");
        }
        boolean success = messageService.deleteMessage(id, userId);
        return success ? Result.success(true) : Result.fail("删除失败，可能无权限或留言不存在");
    }

    @PutMapping("/{id}")
    public Result<Boolean> update(@PathVariable Long id, @Valid @RequestBody MessageDto dto) {
        featureToggleService.assertMessageEnabled();
        Long userId = getCurrentUserId();
        if (userId == null) {
            throw new UnauthorizedException("请先登录");
        }
        if (!permissionService.hasPermission(userId, "message:edit")) {
            throw new ForbiddenException("您的角色暂无「编辑留言」权限，请联系管理员开通");
        }
        return Result.success(messageService.updateMessage(id, dto.getContent(), userId, null));
    }

    @PostMapping("/{id}/like")
    public Result<Boolean> toggleLike(@PathVariable Long id) {
        featureToggleService.assertMessageEnabled();
        Long userId = getCurrentUserId();
        if (userId == null) {
            throw new UnauthorizedException("请先登录");
        }
        return Result.success(messageService.toggleLike(id, userId));
    }
}
