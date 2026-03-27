package com.xiao.yu.framework.web;

import com.xiao.yu.common.exception.ForbiddenException;
import com.xiao.yu.common.exception.UnauthorizedException;
import com.xiao.yu.framework.security.SecurityContextProvider;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Controller 基类
 * 提供通用的用户认证和权限校验工具方法
 * 
 * 通过注入 SecurityContextProvider 获取当前用户信息，
 * 具体实现由业务模块（如 user 模块）提供。
 */
@Slf4j
public abstract class BaseController {

    @Autowired
    private SecurityContextProvider securityContextProvider;

    /**
     * 获取当前用户ID
     */
    protected Long getCurrentUserId() {
        return securityContextProvider.getCurrentUserId();
    }

    /**
     * 判断当前用户是否为管理员
     */
    protected boolean isAdmin() {
        return securityContextProvider.isAdmin();
    }

    /**
     * 获取当前用户ID，未登录则抛出异常
     */
    protected Long getCurrentUserIdOrThrow() {
        Long userId = getCurrentUserId();
        if (userId == null) {
            throw new UnauthorizedException("用户未登录或token已过期");
        }
        return userId;
    }

    /**
     * 校验资源所有者权限（本人或管理员可操作）
     */
    protected boolean hasPermission(Long resourceOwnerId) {
        Long currentUserId = getCurrentUserId();
        if (currentUserId == null) {
            return false;
        }
        if (currentUserId.equals(resourceOwnerId)) {
            return true;
        }
        return isAdmin();
    }

    /**
     * 校验资源所有者权限，无权限则抛出异常
     */
    protected void requirePermission(Long resourceOwnerId) {
        if (!hasPermission(resourceOwnerId)) {
            throw new ForbiddenException("无权访问该资源");
        }
    }
}
