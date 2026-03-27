package com.xiao.yu.common.utils;

import jakarta.servlet.http.HttpServletRequest;

/**
 * IP 工具类
 * 支持 IPv4 和 IPv6
 *
 * @author xiaoyu
 */
public class IpUtils {

    private IpUtils() {
        throw new UnsupportedOperationException("工具类不允许实例化");
    }

    /**
     * 获取客户端真实IP地址（支持 IPv4 和 IPv6）
     *
     * @param request HTTP 请求对象
     * @return 客户端 IP 地址
     */
    public static String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");

        if (isInvalidIp(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (isInvalidIp(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (isInvalidIp(ip)) {
            ip = request.getHeader("HTTP_CLIENT_IP");
        }
        if (isInvalidIp(ip)) {
            ip = request.getHeader("HTTP_X_FORWARDED_FOR");
        }
        if (isInvalidIp(ip)) {
            ip = request.getHeader("X-Real-IP");
        }
        if (isInvalidIp(ip)) {
            ip = request.getRemoteAddr();
        }

        // 对于多级代理，取第一个有效IP
        if (ip != null && ip.contains(",")) {
            String[] ips = ip.split(",");
            for (String ipItem : ips) {
                String trimmedIp = ipItem.trim();
                if (!isInvalidIp(trimmedIp)) {
                    ip = trimmedIp;
                    break;
                }
            }
        }

        // 处理 IPv6 本地回环地址
        if ("0:0:0:0:0:0:0:1".equals(ip) || "::1".equals(ip)) {
            ip = "127.0.0.1";
        }

        return ip;
    }

    /**
     * 判断 IP 是否无效
     *
     * @param ip IP 地址
     * @return true: 无效, false: 有效
     */
    private static boolean isInvalidIp(String ip) {
        return ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip);
    }

    /**
     * 判断是否为 IPv4 地址
     *
     * @param ip IP 地址
     * @return true: IPv4, false: 非 IPv4
     */
    public static boolean isIPv4(String ip) {
        if (ip == null || ip.isEmpty()) {
            return false;
        }
        String ipv4Pattern = "^((25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)\\.){3}(25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)$";
        return ip.matches(ipv4Pattern);
    }

    /**
     * 判断是否为 IPv6 地址
     *
     * @param ip IP 地址
     * @return true: IPv6, false: 非 IPv6
     */
    public static boolean isIPv6(String ip) {
        if (ip == null || ip.isEmpty()) {
            return false;
        }
        // 简化的 IPv6 正则（支持标准格式和压缩格式）
        String ipv6Pattern = "^([0-9a-fA-F]{1,4}:){7}[0-9a-fA-F]{1,4}$|^::([0-9a-fA-F]{1,4}:){0,6}[0-9a-fA-F]{1,4}$|^([0-9a-fA-F]{1,4}:){1,7}:$|^([0-9a-fA-F]{1,4}:){1}(:[0-9a-fA-F]{1,4}){1,6}$|^([0-9a-fA-F]{1,4}:){2}(:[0-9a-fA-F]{1,4}){1,5}$|^([0-9a-fA-F]{1,4}:){3}(:[0-9a-fA-F]{1,4}){1,4}$|^([0-9a-fA-F]{1,4}:){4}(:[0-9a-fA-F]{1,4}){1,3}$|^([0-9a-fA-F]{1,4}:){5}(:[0-9a-fA-F]{1,4}){1,2}$|^([0-9a-fA-F]{1,4}:){6}(:[0-9a-fA-F]{1,4}){1}$";
        return ip.matches(ipv6Pattern) || "::1".equals(ip);
    }
}
