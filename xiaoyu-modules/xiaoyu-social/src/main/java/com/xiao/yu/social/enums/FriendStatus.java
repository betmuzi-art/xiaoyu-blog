package com.xiao.yu.social.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 好友状态枚举
 */
@Getter
@AllArgsConstructor
public enum FriendStatus {
    PENDING(0),
    ACCEPTED(1),
    BLOCKED(2);
    
    private final int value;
    
    public static FriendStatus fromValue(int value) {
        for (FriendStatus status : values()) {
            if (status.value == value) {
                return status;
            }
        }
        throw new IllegalArgumentException("无效的好友状态值: " + value);
    }
}
