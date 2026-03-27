package com.xiao.yu.message.controller;

import com.xiao.yu.common.result.Result;
import com.xiao.yu.common.exception.UnauthorizedException;
import com.xiao.yu.common.exception.ForbiddenException;
import com.xiao.yu.message.dto.CommentDto;
import com.xiao.yu.message.service.CommentService;
import com.xiao.yu.user.service.PermissionService;
import com.xiao.yu.framework.web.BaseController;
import com.xiao.yu.framework.support.FeatureToggleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/comments")
public class CommentController extends BaseController {

    @Autowired
    private CommentService commentService;

    @Autowired
    private PermissionService permissionService;

    @Autowired
    private FeatureToggleService featureToggleService;

    @PostMapping
    public Result<Boolean> create(@RequestBody CommentDto dto) {
        featureToggleService.assertMessageEnabled();
        Long userId = getCurrentUserId();
        if (userId == null) {
            throw new UnauthorizedException("请先登录");
        }
        if (!permissionService.hasPermission(userId, "message:comment")) {
            throw new ForbiddenException("您的角色暂无「评论留言」权限，请联系管理员开通");
        }
        boolean success = commentService.postComment(dto, userId);
        return Result.success(success);
    }
}
