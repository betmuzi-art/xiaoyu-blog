package com.xiao.yu.admin.helper;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiao.yu.user.entity.User;
import com.xiao.yu.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Collections;
import java.util.List;

/**
 * 用户搜索辅助类
 * 提取重复的用户搜索逻辑
 */
@Component
@RequiredArgsConstructor
public class UserSearchHelper {

    private final UserService userService;

    /**
     * 根据关键词搜索用户ID列表
     *
     * @param keyword 搜索关键词（用户名或昵称）
     * @return 匹配的用户ID列表，如果没有匹配则返回空列表
     */
    public List<Long> searchUserIdsByKeyword(String keyword) {
        if (!StringUtils.hasText(keyword)) {
            return null;
        }

        List<User> matchedUsers = userService.list(
                new LambdaQueryWrapper<User>()
                        .like(User::getUsername, keyword.trim())
                        .or()
                        .like(User::getNickname, keyword.trim())
        );

        if (matchedUsers.isEmpty()) {
            return Collections.emptyList();
        }

        return matchedUsers.stream()
                .map(User::getId)
                .toList();
    }
}
