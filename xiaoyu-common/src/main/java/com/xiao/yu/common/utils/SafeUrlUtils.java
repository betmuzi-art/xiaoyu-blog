package com.xiao.yu.common.utils;

import java.util.Locale;
import java.util.Set;

/**
 * 安全 URL 工具。
 *
 * 用于校验展示型资源地址（头像、封面、图片、视频等）：
 * 1. 允许站内相对路径
 * 2. 允许 http / https
 * 3. 拒绝 javascript: / data: / //cdn... 等危险或不明确来源
 */
public final class SafeUrlUtils {

    private static final Set<String> SAFE_PROTOCOLS = Set.of("http", "https");

    private SafeUrlUtils() {
        throw new UnsupportedOperationException("工具类不允许实例化");
    }

    /**
     * 将资源 URL 规范化为安全值。
     *
     * @param url 原始地址
     * @return 安全地址；若为空返回 null；若不安全返回 null
     */
    public static String normalizeHttpOrRelativeUrl(String url) {
        if (url == null) {
            return null;
        }
        String trimmed = url.trim();
        if (trimmed.isEmpty()) {
            return null;
        }

        String normalized = stripInvisibleCharacters(trimmed);
        if (normalized.isEmpty() || normalized.startsWith("//")) {
            return null;
        }
        if (isRelativeUrl(trimmed, normalized)) {
            return trimmed;
        }

        String scheme = extractScheme(normalized);
        if (scheme == null) {
            return null;
        }
        return SAFE_PROTOCOLS.contains(scheme.toLowerCase(Locale.ROOT)) ? trimmed : null;
    }

    /**
     * 判断输入是否为空，或为安全的资源 URL。
     *
     * @param url 原始地址
     * @return true 表示为空或安全；false 表示存在非空的不安全地址
     */
    public static boolean isBlankOrSafeHttpOrRelativeUrl(String url) {
        return url == null || url.trim().isEmpty() || normalizeHttpOrRelativeUrl(url) != null;
    }

    private static boolean isRelativeUrl(String rawValue, String normalized) {
        if (rawValue.startsWith("/") || rawValue.startsWith("./") || rawValue.startsWith("../")
                || rawValue.startsWith("?") || rawValue.startsWith("#")) {
            return true;
        }
        return extractScheme(normalized) == null && !normalized.contains(":");
    }

    private static String extractScheme(String value) {
        int colonIndex = value.indexOf(':');
        if (colonIndex <= 0 || !Character.isLetter(value.charAt(0))) {
            return null;
        }
        for (int i = 1; i < colonIndex; i++) {
            char current = value.charAt(i);
            boolean valid = Character.isLetterOrDigit(current) || current == '+' || current == '-' || current == '.';
            if (!valid) {
                return null;
            }
        }
        return value.substring(0, colonIndex);
    }

    private static String stripInvisibleCharacters(String value) {
        StringBuilder builder = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char current = value.charAt(i);
            if (Character.isWhitespace(current) || Character.isISOControl(current)) {
                continue;
            }
            builder.append(current);
        }
        return builder.toString();
    }
}
