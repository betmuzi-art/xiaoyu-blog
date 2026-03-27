package com.xiao.yu.common.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 角色校验注解（参考若依 @RequiresRoles）
 * 
 * 标注在 Controller 方法上，AOP 切面会自动校验当前用户是否拥有指定角色。
 * 
 * 使用示例：
 * <pre>
 * // 需要管理员角色
 * {@code @RequireRole("ROLE_ADMIN")}
 * 
 * // 需要管理员或版主角色（默认 OR）
 * {@code @RequireRole(value = {"ROLE_ADMIN", "ROLE_MODERATOR"}, logical = Logical.OR)}
 * </pre>
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequireRole {

    /**
     * 需要的角色码，如 "ROLE_ADMIN"
     */
    String[] value();

    /**
     * 多个角色之间的逻辑关系，默认 OR
     */
    Logical logical() default Logical.OR;
}
