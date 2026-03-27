package com.xiao.yu.admin.controller;

import com.xiao.yu.admin.dto.request.AdminUserLevelDto;
import com.xiao.yu.admin.service.AdminUserLevelService;
import com.xiao.yu.common.result.Result;
import com.xiao.yu.framework.web.BaseController;
import com.xiao.yu.user.entity.UserLevel;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 管理端用户等级控制器
 * 提供用户等级配置的增删改查功能
 */
@Slf4j
@RestController
@RequestMapping("/api/admin/user-levels")
@RequiredArgsConstructor
public class AdminUserLevelController extends BaseController {

    private final AdminUserLevelService adminUserLevelService;

    /**
     * 获取所有等级配置列表
     * @return 等级配置列表
     */
    @GetMapping
    public Result<List<UserLevel>> listLevels() {
        return Result.success(adminUserLevelService.listLevels());
    }

    /**
     * 创建新等级配置
     * @param dto 等级配置信息
     * @return 创建结果
     */
    @PostMapping
    public Result<Void> createLevel(@Valid @RequestBody AdminUserLevelDto dto) {
        adminUserLevelService.createLevel(dto);
        return Result.success(null);
    }

    /**
     * 更新等级配置
     * @param id 等级ID
     * @param dto 等级配置信息
     * @return 更新结果
     */
    @PutMapping("/{id}")
    public Result<Void> updateLevel(@PathVariable Integer id, @Valid @RequestBody AdminUserLevelDto dto) {
        adminUserLevelService.updateLevel(id, dto);
        return Result.success(null);
    }

    /**
     * 修改等级启用状态
     * @param id 等级ID
     * @param active 启用状态
     * @return 修改结果
     */
    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Integer id, @RequestParam Boolean active) {
        adminUserLevelService.updateStatus(id, active);
        return Result.success(null);
    }

    /**
     * 删除等级配置
     * @param id 等级ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    public Result<Void> deleteLevel(@PathVariable Integer id) {
        adminUserLevelService.deleteLevel(id);
        return Result.success(null);
    }

    /**
     * 初始化默认等级配置
     * @return 初始化结果
     */
    @PostMapping("/init-defaults")
    public Result<Map<String, Object>> initDefaultLevels() {
        return Result.success(adminUserLevelService.initDefaultLevels());
    }
}
