package com.xiao.yu.common.result;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.xiao.yu.common.enums.ErrorCode;
import com.xiao.yu.common.utils.TraceIdGenerator;
import lombok.Data;

/**
 * 统一响应结果封装类
 *
 * @param <T> 响应数据类型
 */
@Data
public class Result<T> {

    /** 成功状态码 */
    public static final int SUCCESS_CODE = 200;

    /** 失败状态码 */
    public static final int FAIL_CODE = 500;

    /** 成功消息 */
    public static final String SUCCESS_MSG = "success";

    private Integer code;
    private String msg;
    private T data;
    private Long timestamp;
    private String traceId;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String errorCode;

    public static <T> Result<T> success(T data) {
        Result<T> r = new Result<>();
        r.setCode(SUCCESS_CODE);
        r.setMsg(SUCCESS_MSG);
        r.setData(data);
        r.setTimestamp(System.currentTimeMillis());
        r.setTraceId(TraceIdGenerator.get());
        return r;
    }

    public static <T> Result<T> success() {
        Result<T> r = new Result<>();
        r.setCode(SUCCESS_CODE);
        r.setMsg(SUCCESS_MSG);
        r.setTimestamp(System.currentTimeMillis());
        r.setTraceId(TraceIdGenerator.get());
        return r;
    }

    public static <T> Result<T> fail(String msg) {
        Result<T> r = new Result<>();
        r.setCode(FAIL_CODE);
        r.setMsg(msg);
        r.setTimestamp(System.currentTimeMillis());
        r.setTraceId(TraceIdGenerator.get());
        return r;
    }

    public static <T> Result<T> fail(ErrorCode errorCode) {
        Result<T> r = new Result<>();
        r.setCode(FAIL_CODE);
        r.setMsg(errorCode.getMessage());
        r.setErrorCode(errorCode.getCode());
        r.setTimestamp(System.currentTimeMillis());
        r.setTraceId(TraceIdGenerator.get());
        return r;
    }
}
