package com.xiao.yu.user.controller;

import com.xiao.yu.common.result.Result;
import com.xiao.yu.user.dto.ChangePasswordDto;
import com.xiao.yu.user.dto.UpdateProfileDto;
import com.xiao.yu.user.entity.User;
import com.xiao.yu.user.service.UserService;
import com.xiao.yu.framework.web.BaseController;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 用户控制器
 * 处理用户个人信息相关的接口
 */
@RestController
@RequestMapping("/api/users")
public class UserController extends BaseController {

    @Autowired
    private UserService userService;

    /**
     * 修改用户密码
     * @param dto 包含旧密码和新密码的请求体
     * @return 修改结果
     */
    @PostMapping("/change-password")
    public Result<String> changePassword(@RequestBody ChangePasswordDto dto) {
        Long userId = getCurrentUserIdOrThrow();

        // 验证新密码不能为空
        if (dto.getNewPassword() == null || dto.getNewPassword().trim().isEmpty()) {
            return Result.fail("新密码不能为空");
        }

        // 验证新密码长度
        if (dto.getNewPassword().length() < 6) {
            return Result.fail("新密码长度不能少于6位");
        }

        boolean success = userService.changePassword(userId, dto.getOldPassword(), dto.getNewPassword());
        if (success) {
            return Result.success("密码修改成功");
        } else {
            return Result.fail("旧密码错误");
        }
    }

    /**
     * 更新用户个人信息
     * @param dto 包含昵称、头像颜色、签名、头像URL等信息的请求体
     * @return 更新后的用户信息
     */
    @PutMapping("/profile")
    public Result<Map<String, Object>> updateProfile(@RequestBody UpdateProfileDto dto) {
        Long userId = getCurrentUserIdOrThrow();

        // 验证昵称
        if (dto.getNickname() != null && dto.getNickname().trim().isEmpty()) {
            return Result.fail("昵称不能为空");
        }

        User user = userService.updateProfile(
                userId,
                dto.getNickname(),
                dto.getAvatarColor(),
                dto.getSignature(),
                dto.getAvatarUrl()
        );
        if (user == null) {
            return Result.fail("更新失败");
        }
        
        // 返回更新后的用户信息
        Map<String, Object> result = new HashMap<>();
        result.put("username", user.getUsername());
        result.put("nickname", user.getNickname());
        result.put("color", user.getAvatarColor());
        result.put("avatarUrl", user.getAvatarUrl());
        result.put("signature", user.getSignature());
        result.put("title", user.getTitle());
        return Result.success(result);
    }

    /**
     * 获取指定用户的公开信息
     * 无需登录即可访问
     */
    @GetMapping("/{userId}")
    public Result<Map<String, Object>> getUserInfo(@PathVariable Long userId) {
        User user = userService.getById(userId);
        if (user == null) {
            return Result.fail("用户不存在");
        }
        
        // 只返回公开信息
        Map<String, Object> result = new HashMap<>();
        result.put("id", user.getId());
        result.put("username", user.getUsername());
        result.put("nickname", user.getNickname());
        result.put("color", user.getAvatarColor());
        result.put("avatarUrl", user.getAvatarUrl());
        result.put("signature", user.getSignature());
        result.put("title", user.getTitle());
        return Result.success(result);
    }

    /**
     * 获取指定用户的统计信息
     * 无需登录即可访问
     */
    @GetMapping("/{userId}/stats")
    public Result<Map<String, Object>> getUserStatsByUserId(@PathVariable Long userId) {
        // 验证用户是否存在
        User user = userService.getById(userId);
        if (user == null) {
            return Result.fail("用户不存在");
        }
        
        Map<String, Object> stats = userService.getUserStats(userId);
        return Result.success(stats);
    }
}
