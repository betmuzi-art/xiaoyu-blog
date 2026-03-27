package com.xiao.yu.admin.constant;

/**
 * 管理端常量
 */
public class AdminConstants {

    /**
     * 默认角色代码
     */
    public static final String DEFAULT_ROLE_CODE = "ROLE_USER";

    /**
     * 头像颜色数组
     */
    public static final String[] AVATAR_COLORS = {
        "bg-blue-500",
        "bg-green-500",
        "bg-purple-500",
        "bg-indigo-500",
        "bg-pink-500",
        "bg-yellow-500",
        "bg-red-500"
    };

    /**
     * 钱包调整来源
     */
    public static final String WALLET_SOURCE_ADMIN_ADJUST = "ADMIN_ADJUST";

    /**
     * 交易类型
     */
    public static final String TRANSACTION_TYPE_INCOME = "INCOME";
    public static final String TRANSACTION_TYPE_EXPENSE = "EXPENSE";

    private AdminConstants() {
        throw new UnsupportedOperationException("工具类不允许实例化");
    }
}
