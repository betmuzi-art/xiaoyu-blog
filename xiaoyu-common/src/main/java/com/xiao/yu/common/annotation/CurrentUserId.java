package com.xiao.yu.common.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 当前用户ID注解
 * 用于在 Controller 方法参数中自动注入当前登录用户的 ID
 * 
 * 使用示例：
 * <pre>
 * {@code @PostMapping("/api/messages")}
 * public Result<Void> createMessage(
 *     {@code @RequestBody} MessageDto dto,
 *     {@code @CurrentUserId} Long userId  // 自动注入当前用户ID
 * ) {
 *     messageService.create(dto, userId);
 *     return Result.success();
 * }
 * </pre>
 * 
 * 注意：
 * - 如果用户未登录，注入的值为 null
 * - 如果需要强制登录，请在 SaTokenConfig 中配置相应的路径需要认证
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface CurrentUserId {
}
