package com.xiao.yu.user.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.xiao.yu.user.entity.User;
import com.xiao.yu.user.dto.RegisterDto;

import java.util.List;
import java.util.Map;

public interface UserService extends IService<User> {
    User getByUsername(String username);
    boolean register(RegisterDto dto);
    Map<String, Object> getUserStats(Long userId);
    boolean changePassword(Long userId, String oldPassword, String newPassword);
    User updateProfile(Long userId, String nickname, String avatarColor, String signature, String avatarUrl);
    List<String> getUserRoles(Long userId);
    Map<Long, List<String>> batchGetUserRoles(List<Long> userIds);
}
