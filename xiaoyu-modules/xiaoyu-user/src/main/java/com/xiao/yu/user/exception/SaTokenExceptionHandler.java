package com.xiao.yu.user.exception;

import com.xiao.yu.common.enums.ErrorCode;
import com.xiao.yu.common.result.Result;
import com.xiao.yu.common.utils.StructuredLogger;
import com.xiao.yu.common.utils.TraceIdGenerator;
import cn.dev33.satoken.exception.NotLoginException;
import cn.dev33.satoken.exception.NotPermissionException;
import cn.dev33.satoken.exception.NotRoleException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Sa-Token 异常处理器
 * 处理 Sa-Token 认证/授权相关异常
 * 
 * 通用异常处理已迁移到 framework 模块的 GlobalExceptionHandler
 * 此处仅保留 Sa-Token 特有的异常处理，后续迁移到 user 模块
 */
@Slf4j
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class SaTokenExceptionHandler {

    /** 处理 Sa-Token 未登录异常 */
    @ExceptionHandler(NotLoginException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public Result<Void> handleNotLoginException(NotLoginException e) {
        String traceId = TraceIdGenerator.get();
        StructuredLogger.logWarn("NotLoginException", traceId, ErrorCode.SYS_UNAUTHORIZED.getCode(), e.getMessage());
        Result<Void> result = Result.fail("用户未登录或Token已过期");
        result.setCode(401);
        result.setErrorCode(ErrorCode.SYS_UNAUTHORIZED.getCode());
        return result;
    }

    /** 处理 Sa-Token 角色不足异常 */
    @ExceptionHandler(NotRoleException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public Result<Void> handleNotRoleException(NotRoleException e) {
        String traceId = TraceIdGenerator.get();
        StructuredLogger.logWarn("NotRoleException", traceId, ErrorCode.SYS_FORBIDDEN.getCode(), e.getMessage());
        Result<Void> result = Result.fail("没有操作权限");
        result.setCode(403);
        result.setErrorCode(ErrorCode.SYS_FORBIDDEN.getCode());
        return result;
    }

    /** 处理 Sa-Token 权限不足异常 */
    @ExceptionHandler(NotPermissionException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public Result<Void> handleNotPermissionException(NotPermissionException e) {
        String traceId = TraceIdGenerator.get();
        StructuredLogger.logWarn("NotPermissionException", traceId, ErrorCode.SYS_FORBIDDEN.getCode(), e.getMessage());
        Result<Void> result = Result.fail("没有操作权限");
        result.setCode(403);
        result.setErrorCode(ErrorCode.SYS_FORBIDDEN.getCode());
        return result;
    }
}
