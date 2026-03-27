package com.xiao.yu.user.security;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.exception.NotLoginException;
import com.xiao.yu.framework.security.SecurityContextProvider;
import org.springframework.stereotype.Component;

/**
 * 基于 Sa-Token 的安全上下文提供者实现
 */
@Component
public class SaTokenSecurityContextProvider implements SecurityContextProvider {

    @Override
    public Long getCurrentUserId() {
        try {
            return StpUtil.getLoginIdAsLong();
        } catch (NotLoginException e) {
            return null;
        }
    }

    @Override
    public boolean isAdmin() {
        try {
            return StpUtil.hasRole("ROLE_ADMIN");
        } catch (NotLoginException e) {
            return false;
        }
    }
}
