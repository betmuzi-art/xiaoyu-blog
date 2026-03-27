package com.xiao.yu.framework.web;

import com.xiao.yu.common.enums.ErrorCode;
import com.xiao.yu.common.exception.BusinessException;
import com.xiao.yu.common.exception.ForbiddenException;
import com.xiao.yu.common.exception.UnauthorizedException;
import com.xiao.yu.common.result.Result;
import com.xiao.yu.common.utils.StructuredLogger;
import com.xiao.yu.common.utils.TraceIdGenerator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

/**
 * 全局异常处理器（通用部分）
 * 处理业务异常、参数校验异常、系统异常等通用异常
 * 
 * Sa-Token 相关异常处理拆分到 user 模块的 SaTokenExceptionHandler
 */
@Slf4j
@RestControllerAdvice
@Order(Ordered.LOWEST_PRECEDENCE)
public class GlobalExceptionHandler {

    /** 处理业务异常 */
    @ExceptionHandler(BusinessException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<Void> handleBusinessException(BusinessException e) {
        String traceId = TraceIdGenerator.get();
        if (e.getErrorCode() != null) {
            StructuredLogger.logWarn("BusinessException", traceId, e.getErrorCode().getCode(), e.getMessage());
            Result<Void> result = Result.fail(e.getMessage());
            result.setErrorCode(e.getErrorCode().getCode());
            return result;
        }
        StructuredLogger.logWarn("BusinessException", traceId, ErrorCode.SYS_INTERNAL_ERROR.getCode(), e.getMessage());
        return Result.fail(e.getMessage());
    }

    /** 处理未授权异常 */
    @ExceptionHandler(UnauthorizedException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public Result<Void> handleUnauthorizedException(UnauthorizedException e) {
        String traceId = TraceIdGenerator.get();
        StructuredLogger.logWarn("UnauthorizedException", traceId, ErrorCode.SYS_UNAUTHORIZED.getCode(), e.getMessage());
        return Result.fail(ErrorCode.SYS_UNAUTHORIZED);
    }

    /** 处理禁止访问异常 */
    @ExceptionHandler(ForbiddenException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public Result<Void> handleForbiddenException(ForbiddenException e) {
        String traceId = TraceIdGenerator.get();
        StructuredLogger.logWarn("ForbiddenException", traceId, ErrorCode.SYS_FORBIDDEN.getCode(), e.getMessage());
        String message = (e.getMessage() != null && !e.getMessage().isEmpty())
                ? e.getMessage() : ErrorCode.SYS_FORBIDDEN.getMessage();
        Result<Void> result = Result.fail(message);
        result.setErrorCode(ErrorCode.SYS_FORBIDDEN.getCode());
        return result;
    }

    /** 处理非法状态异常 */
    @ExceptionHandler(IllegalStateException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<Void> handleIllegalStateException(IllegalStateException e) {
        String traceId = TraceIdGenerator.get();
        StructuredLogger.logWarn("IllegalStateException", traceId, ErrorCode.SYS_INTERNAL_ERROR.getCode(), e.getMessage());
        return Result.fail(ErrorCode.SYS_INTERNAL_ERROR);
    }

    /** 处理参数校验异常 */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<Void> handleValidationException(MethodArgumentNotValidException e) {
        String traceId = TraceIdGenerator.get();
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining(", "));
        StructuredLogger.logWarn("ValidationException", traceId, ErrorCode.SYS_PARAM_INVALID.getCode(), message);
        return Result.fail(ErrorCode.SYS_PARAM_INVALID);
    }

    /** 处理绑定异常 */
    @ExceptionHandler(BindException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<Void> handleBindException(BindException e) {
        String traceId = TraceIdGenerator.get();
        String message = e.getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining(", "));
        StructuredLogger.logWarn("BindException", traceId, ErrorCode.SYS_PARAM_INVALID.getCode(), message);
        return Result.fail(ErrorCode.SYS_PARAM_INVALID);
    }

    /** 处理请求方法不支持异常 */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    @ResponseStatus(HttpStatus.METHOD_NOT_ALLOWED)
    public Result<Void> handleMethodNotSupportedException(HttpRequestMethodNotSupportedException e) {
        String traceId = TraceIdGenerator.get();
        StructuredLogger.logWarn("MethodNotSupportedException", traceId, ErrorCode.SYS_METHOD_NOT_SUPPORTED.getCode(), e.getMessage());
        return Result.fail(ErrorCode.SYS_METHOD_NOT_SUPPORTED);
    }

    /** 处理非法参数异常 */
    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<Void> handleIllegalArgumentException(IllegalArgumentException e) {
        String traceId = TraceIdGenerator.get();
        StructuredLogger.logWarn("IllegalArgumentException", traceId, ErrorCode.SYS_PARAM_INVALID.getCode(), e.getMessage());
        return Result.fail(ErrorCode.SYS_PARAM_INVALID);
    }

    /** 处理空指针异常 */
    @ExceptionHandler(NullPointerException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public Result<Void> handleNullPointerException(NullPointerException e) {
        String traceId = TraceIdGenerator.get();
        StructuredLogger.logError("NullPointerException", traceId, ErrorCode.SYS_INTERNAL_ERROR.getCode(), e.getMessage(), e);
        return Result.fail(ErrorCode.SYS_INTERNAL_ERROR);
    }

    /** 处理运行时异常 */
    @ExceptionHandler(RuntimeException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public Result<Void> handleRuntimeException(RuntimeException e) {
        String traceId = TraceIdGenerator.get();
        StructuredLogger.logError("RuntimeException", traceId, ErrorCode.SYS_INTERNAL_ERROR.getCode(), e.getMessage(), e);
        return Result.fail(ErrorCode.SYS_INTERNAL_ERROR);
    }

    /** 处理所有未捕获的异常 */
    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public Result<Void> handleException(Exception e) {
        String traceId = TraceIdGenerator.get();
        StructuredLogger.logError("SystemException", traceId, ErrorCode.SYS_INTERNAL_ERROR.getCode(), e.getMessage(), e);
        return Result.fail(ErrorCode.SYS_INTERNAL_ERROR);
    }
}
