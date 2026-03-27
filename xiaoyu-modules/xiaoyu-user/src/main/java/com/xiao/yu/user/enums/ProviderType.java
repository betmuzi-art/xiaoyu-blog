package com.xiao.yu.user.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 第三方登录提供商类型枚举
 */
@Getter
@AllArgsConstructor
public enum ProviderType {
    QQ("qq"),
    WECHAT("wechat"),
    EMAIL("email"),
    WECHAT_MP("wechat_mp");

    private final String value;

    public static ProviderType fromValue(String value) {
        for (ProviderType type : values()) {
            if (type.value.equals(value)) {
                return type;
            }
        }
        throw new IllegalArgumentException("无效的提供商类型值: " + value);
    }
}
