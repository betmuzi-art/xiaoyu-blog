package com.xiao.yu.common.exception;

import com.xiao.yu.common.enums.ErrorCode;

/**
 * 业务异常基类
 * 用于业务逻辑错误的场景
 *
 * @author xiaoyu
 * @since 1.0
 */
public class BusinessException extends RuntimeException {

    private final String code;
    private final ErrorCode errorCode;

    /**
     * 推荐：使用标准错误码构造异常
     *
     * @param errorCode 错误码枚举
     */
    public BusinessException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
        this.code = errorCode.getCode();
    }

    /**
     * 推荐：使用标准错误码并自定义消息
     *
     * @param errorCode     错误码枚举
     * @param customMessage 自定义错误消息
     */
    public BusinessException(ErrorCode errorCode, String customMessage) {
        super(customMessage);
        this.errorCode = errorCode;
        this.code = errorCode.getCode();
    }

    /**
     * 推荐：使用标准错误码、自定义消息和原始异常
     *
     * @param errorCode     错误码枚举
     * @param customMessage 自定义错误消息
     * @param cause         原始异常
     */
    public BusinessException(ErrorCode errorCode, String customMessage, Throwable cause) {
        super(customMessage, cause);
        this.errorCode = errorCode;
        this.code = errorCode.getCode();
    }

    /**
     * 使用自定义错误码和消息
     *
     * @param code    错误码字符串
     * @param message 错误消息
     */
    public BusinessException(String code, String message) {
        super(message);
        this.errorCode = null;
        this.code = code;
    }

    /**
     * 兼容旧代码：仅使用消息构造
     *
     * @param message 错误消息
     * @deprecated 请使用 {@link #BusinessException(ErrorCode)} 或 {@link #BusinessException(String, String)}
     */
    @Deprecated
    public BusinessException(String message) {
        super(message);
        this.errorCode = null;
        this.code = "SYS_001";
    }

    /**
     * 兼容旧代码：使用消息和原因构造
     *
     * @param message 错误消息
     * @param cause   原始异常
     * @deprecated 请使用 {@link #BusinessException(ErrorCode, String, Throwable)}
     */
    @Deprecated
    public BusinessException(String message, Throwable cause) {
        super(message, cause);
        this.errorCode = null;
        this.code = "SYS_001";
    }

    public String getCode() {
        return code;
    }

    /**
     * 获取标准错误码枚举
     *
     * @return ErrorCode 枚举值，如果异常不是通过 ErrorCode 构造则返回 null
     */
    public ErrorCode getErrorCode() {
        return errorCode;
    }
}
