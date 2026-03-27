package com.xiao.yu.chat.service;

/**
 * 在线状态服务接口
 * 用于查询用户的在线状态
 */
public interface OnlineStatusService {
    
    /**
     * 检查用户是否在线
     * @param userId 用户ID
     * @return 是否在线
     */
    boolean isUserOnline(Long userId);
}
