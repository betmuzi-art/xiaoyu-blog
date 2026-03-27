package com.xiao.yu.social.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 好友申请状态枚举
 */
@Getter
@AllArgsConstructor
public enum FriendRequestStatus {
    PENDING(0),
    ACCEPTED(1),
    REJECTED(2);
    
    private final int value;
    
    public static FriendRequestStatus fromValue(int value) {
        for (FriendRequestStatus status : values()) {
            if (status.value == value) {
                return status;
            }
        }
        throw new IllegalArgumentException("无效的好友申请状态值: " + value);
    }
}
