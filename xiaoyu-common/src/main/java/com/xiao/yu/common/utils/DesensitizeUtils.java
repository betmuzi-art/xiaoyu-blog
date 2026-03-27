package com.xiao.yu.common.utils;

/**
 * 数据脱敏工具类
 * 统一管理手机号、邮箱、身份证号等敏感信息的脱敏逻辑
 */
public class DesensitizeUtils {

    private DesensitizeUtils() {
        throw new UnsupportedOperationException("工具类不允许实例化");
    }

    /**
     * 脱敏手机号
     * @param phone 手机号
     * @return 脱敏后的手机号（如：138****5678）
     */
    public static String phone(String phone) {
        if (phone == null || phone.length() != 11) {
            return phone;
        }
        return phone.substring(0, 3) + "****" + phone.substring(7);
    }

    /**
     * 脱敏邮箱
     * @param email 邮箱
     * @return 脱敏后的邮箱（如：abc***@example.com）
     */
    public static String email(String email) {
        if (email == null || !email.contains("@")) {
            return email;
        }
        String[] parts = email.split("@");
        if (parts.length != 2) {
            return email;
        }
        String username = parts[0];
        String domain = parts[1];
        if (username.length() <= 3) {
            return username.charAt(0) + "***@" + domain;
        } else {
            return username.substring(0, 3) + "***@" + domain;
        }
    }

    /**
     * 脱敏身份证号
     * @param idCard 身份证号
     * @return 脱敏后的身份证号（如：110***********1234）
     */
    public static String idCard(String idCard) {
        if (idCard == null || idCard.length() < 8) {
            return idCard;
        }
        if (idCard.length() == 18) {
            return idCard.substring(0, 3) + "***********" + idCard.substring(14);
        } else if (idCard.length() == 15) {
            return idCard.substring(0, 3) + "********" + idCard.substring(11);
        }
        return idCard;
    }
}
