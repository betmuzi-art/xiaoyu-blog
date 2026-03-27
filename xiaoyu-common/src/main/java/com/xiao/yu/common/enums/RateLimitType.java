package com.xiao.yu.common.enums;

import lombok.Getter;

/**
 * 限流类型枚举
 *
 * @author xiaoyu
 */
@Getter
public enum RateLimitType {

    /**
     * 按用户限流
     */
    USER("user", "按用户限流"),

    /**
     * 按IP限流
     */
    IP("ip", "按IP限流"),

    /**
     * 全局限流
     */
    GLOBAL("global", "全局限流");

    private final String code;
    private final String description;

    RateLimitType(String code, String description) {
        this.code = code;
        this.description = description;
    }
}
