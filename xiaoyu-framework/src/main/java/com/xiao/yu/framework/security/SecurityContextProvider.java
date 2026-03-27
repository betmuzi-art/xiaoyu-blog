package com.xiao.yu.framework.security;

/**
 * 安全上下文提供者接口
 * 
 * 由 framework 层定义，业务模块（如 user 模块）提供具体实现。
 * 用于解耦 BaseController 与具体认证框架（如 Sa-Token）的依赖。
 */
public interface SecurityContextProvider {

    /**
     * 获取当前登录用户的 ID
     * @return 用户ID，未登录返回 null
     */
    Long getCurrentUserId();

    /**
     * 判断当前用户是否为管理员
     * @return true 如果是管理员
     */
    boolean isAdmin();
}
