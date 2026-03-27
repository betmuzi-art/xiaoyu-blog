package com.xiao.yu.common.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 权限校验注解（参考若依 @RequiresPermissions）
 * 
 * 标注在 Controller 方法上，AOP 切面会自动校验当前用户是否拥有指定权限。
 * 管理员（ROLE_ADMIN）自动放行。
 * 
 * 使用示例：
 * <pre>
 * // 需要单个权限
 * {@code @RequirePermission("article:publish")}
 * public Result<Void> publishArticle(...) { ... }
 * 
 * // 需要多个权限中的任意一个（默认 OR 逻辑）
 * {@code @RequirePermission(value = {"article:edit", "article:delete"}, logical = Logical.OR)}
 * 
 * // 需要同时拥有多个权限（AND 逻辑）
 * {@code @RequirePermission(value = {"article:edit", "article:publish"}, logical = Logical.AND)}
 * </pre>
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequirePermission {

    /**
     * 需要的权限码，如 "article:publish"
     */
    String[] value();

    /**
     * 多个权限之间的逻辑关系，默认 OR（满足任意一个即可）
     */
    Logical logical() default Logical.OR;
}
