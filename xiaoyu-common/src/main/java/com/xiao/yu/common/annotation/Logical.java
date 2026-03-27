package com.xiao.yu.common.annotation;

/**
 * 权限逻辑枚举
 * 用于 @RequirePermission 注解中指定多个权限之间的关系
 */
public enum Logical {
    /** 满足任意一个权限即可 */
    OR,
    /** 需要同时满足所有权限 */
    AND
}
