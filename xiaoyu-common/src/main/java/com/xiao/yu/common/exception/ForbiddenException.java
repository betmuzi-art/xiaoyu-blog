package com.xiao.yu.common.exception;

import com.xiao.yu.common.enums.ErrorCode;

/**
 * 禁止访问异常（403）
 * 用于用户无权访问资源的场景
 */
public class ForbiddenException extends BusinessException {

    public ForbiddenException(String message) {
        super(ErrorCode.SYS_FORBIDDEN, message);
    }

    public ForbiddenException(String message, Throwable cause) {
        super(ErrorCode.SYS_FORBIDDEN, message, cause);
    }
}
