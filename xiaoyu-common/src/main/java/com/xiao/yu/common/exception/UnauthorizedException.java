package com.xiao.yu.common.exception;

import com.xiao.yu.common.enums.ErrorCode;

/**
 * 未授权异常（401）
 * 用于用户未登录或 token 无效的场景
 */
public class UnauthorizedException extends BusinessException {

    public UnauthorizedException(String message) {
        super(ErrorCode.SYS_UNAUTHORIZED, message);
    }

    public UnauthorizedException(String message, Throwable cause) {
        super(ErrorCode.SYS_UNAUTHORIZED, message, cause);
    }
}
