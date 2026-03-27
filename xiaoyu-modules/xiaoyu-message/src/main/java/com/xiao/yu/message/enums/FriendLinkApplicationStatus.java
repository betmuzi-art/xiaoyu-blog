package com.xiao.yu.message.enums;

import java.util.Arrays;

public enum FriendLinkApplicationStatus {

    PENDING(0, "待处理"),
    APPROVED(1, "已通过"),
    REJECTED(2, "已拒绝");

    private final int value;
    private final String label;

    FriendLinkApplicationStatus(int value, String label) {
        this.value = value;
        this.label = label;
    }

    public int getValue() {
        return value;
    }

    public String getLabel() {
        return label;
    }

    public static boolean isValid(Integer value) {
        if (value == null) {
            return false;
        }
        return Arrays.stream(values()).anyMatch(status -> status.value == value);
    }
}
