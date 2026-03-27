package com.xiao.yu.user.security;

import cn.dev33.satoken.stp.StpUtil;
import com.xiao.yu.common.annotation.Logical;
import com.xiao.yu.common.annotation.RequirePermission;
import com.xiao.yu.common.annotation.RequireRole;
import com.xiao.yu.common.exception.ForbiddenException;
import com.xiao.yu.common.exception.UnauthorizedException;
import com.xiao.yu.user.service.PermissionService;
import com.xiao.yu.user.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;

/**
 * 权限校验切面（参考若依框架 PermissionAspect）
 * 
 * 拦截标注了 @RequirePermission / @RequireRole 的方法，
 * 从请求中解析当前用户，校验其是否拥有所需权限或角色。
 * 
 * 执行顺序：在 RateLimitAspect 之后
 */
@Slf4j
@Aspect
@Component
@Order(2)
@RequiredArgsConstructor
public class PermissionAspect {

    private final PermissionService permissionService;
    private final UserService userService;

    /**
     * 拦截 @RequirePermission 注解
     */
    @Before("@annotation(requirePermission)")
    public void checkPermission(JoinPoint joinPoint, RequirePermission requirePermission) {
        Long userId = getCurrentUserId();
        String[] requiredPerms = requirePermission.value();
        Logical logical = requirePermission.logical();

        // 获取用户权限列表（管理员在 service 层已自动拥有全部权限）
        List<String> userPerms = permissionService.getUserPermissions(userId);

        boolean hasPermission;
        if (logical == Logical.AND) {
            hasPermission = Arrays.stream(requiredPerms).allMatch(userPerms::contains);
        } else {
            hasPermission = Arrays.stream(requiredPerms).anyMatch(userPerms::contains);
        }

        if (!hasPermission) {
            log.warn("用户[{}]缺少权限: {}, 逻辑: {}", userId, Arrays.toString(requiredPerms), logical);
            throw new ForbiddenException("没有操作权限: " + String.join(", ", requiredPerms));
        }
    }

    /**
     * 拦截 @RequireRole 注解
     */
    @Before("@annotation(requireRole)")
    public void checkRole(JoinPoint joinPoint, RequireRole requireRole) {
        Long userId = getCurrentUserId();
        String[] requiredRoles = requireRole.value();
        Logical logical = requireRole.logical();

        List<String> userRoles = userService.getUserRoles(userId);

        boolean hasRole;
        if (logical == Logical.AND) {
            hasRole = Arrays.stream(requiredRoles).allMatch(userRoles::contains);
        } else {
            hasRole = Arrays.stream(requiredRoles).anyMatch(userRoles::contains);
        }

        if (!hasRole) {
            log.warn("用户[{}]缺少角色: {}, 逻辑: {}", userId, Arrays.toString(requiredRoles), logical);
            throw new ForbiddenException("没有操作权限，需要角色: " + String.join(", ", requiredRoles));
        }
    }

    /**
     * 从 Sa-Token 获取当前用户ID
     */
    private Long getCurrentUserId() {
        try {
            return StpUtil.getLoginIdAsLong();
        } catch (Exception e) {
            throw new UnauthorizedException("用户未登录或token已过期");
        }
    }
}
