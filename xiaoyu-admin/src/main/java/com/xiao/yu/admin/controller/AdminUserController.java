package com.xiao.yu.admin.controller;

import com.xiao.yu.admin.dto.request.UserExperienceAdjustDto;
import com.xiao.yu.admin.dto.request.UserLevelAdjustDto;
import com.xiao.yu.admin.dto.request.UserManageDto;
import com.xiao.yu.admin.dto.request.UserQueryDto;
import com.xiao.yu.admin.dto.response.UserExperienceAdjustVO;
import com.xiao.yu.admin.dto.response.UserLevelAdjustVO;
import com.xiao.yu.admin.service.AdminUserService;
import com.xiao.yu.common.result.PageResult;
import com.xiao.yu.common.result.Result;
import com.xiao.yu.framework.web.BaseController;
import com.xiao.yu.user.entity.User;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

/**
 * 管理端用户控制器。
 * 负责用户列表查询、创建、更新、删除等接口。
 */
@Slf4j
@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
public class AdminUserController extends BaseController {

    private final AdminUserService adminUserService;

    /**
     * 分页查询用户列表
     * @param page 页码
     * @param pageSize 每页大小
     * @param keyword 搜索关键词
     * @return 用户分页结果
     */
    @GetMapping
    public Result<PageResult<User>> getUserList(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String keyword) {

        UserQueryDto dto = new UserQueryDto();
        dto.setPage(page);
        dto.setPageSize(pageSize);
        dto.setKeyword(keyword);

        return Result.success(adminUserService.getUserList(dto));
    }

    /**
     * 删除指定用户
     * @param id 用户ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    public Result<Void> deleteUser(@PathVariable Long id) {
        adminUserService.deleteUser(id);
        return Result.success(null);
    }

    /**
     * 创建用户（管理端直建，无需验证码流程）
     * @param dto 用户信息
     * @return 创建结果
     */
    @PostMapping
    public Result<Void> createUser(@Valid @RequestBody UserManageDto dto) {
        adminUserService.createUser(dto);
        return Result.success(null);
    }

    /**
     * 更新用户基本信息
     * @param id 用户ID
     * @param dto 用户信息
     * @return 更新结果
     */
    @PutMapping("/{id}")
    public Result<Void> updateUser(@PathVariable Long id, @Valid @RequestBody UserManageDto dto) {
        adminUserService.updateUser(id, dto);
        return Result.success(null);
    }

    /**
     * 管理员调整指定用户经验值
     * @param id 用户ID
     * @param dto 经验调整信息
     * @return 调整结果
     */
    @PostMapping("/{id}/experience")
    public Result<UserExperienceAdjustVO> adjustUserExperience(@PathVariable Long id,
                                                               @Valid @RequestBody UserExperienceAdjustDto dto) {
        return Result.success(adminUserService.adjustUserExperience(id, dto));
    }

    /**
     * 管理员直接调整指定用户等级
     * @param id 用户ID
     * @param dto 等级调整信息
     * @return 调整结果
     */
    @PostMapping("/{id}/level")
    public Result<UserLevelAdjustVO> adjustUserLevel(@PathVariable Long id,
                                                     @Valid @RequestBody UserLevelAdjustDto dto) {
        return Result.success(adminUserService.adjustUserLevel(id, dto));
    }
}
