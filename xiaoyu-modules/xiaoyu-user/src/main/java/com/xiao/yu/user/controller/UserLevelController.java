package com.xiao.yu.user.controller;

import com.xiao.yu.common.result.Result;
import com.xiao.yu.user.vo.LevelConfigVO;
import com.xiao.yu.user.vo.UserLevelVO;
import com.xiao.yu.user.service.UserLevelService;
import com.xiao.yu.framework.web.BaseController;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 用户等级控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/user-level")
@RequiredArgsConstructor
public class UserLevelController extends BaseController {
    
    private final UserLevelService userLevelService;
    
    /**
     * 获取当前用户等级信息
     */
    @GetMapping("/info")
    public Result<UserLevelVO> getUserLevelInfo() {
        Long userId = getCurrentUserIdOrThrow();
        UserLevelVO vo = userLevelService.getUserLevelInfo(userId);
        return Result.success(vo);
    }
    
    /**
     * 获取所有等级配置
     */
    @GetMapping("/configs")
    public Result<List<LevelConfigVO>> getAllLevelConfigs() {
        List<LevelConfigVO> configs = userLevelService.getAllLevelConfigs();
        return Result.success(configs);
    }
    
    /**
     * 获取指定等级配置
     */
    @GetMapping("/config/{level}")
    public Result<LevelConfigVO> getLevelConfig(@PathVariable Integer level) {
        LevelConfigVO config = userLevelService.getLevelConfig(level);
        return Result.success(config);
    }
    
    /**
     * 手动触发等级检查（管理员功能）
     * 安全加固：仅管理员可以手动触发用户等级升级
     */
    @PostMapping("/check/{userId}")
    public Result<Boolean> checkAndUpgradeLevel(@PathVariable Long userId) {
        // 权限检查：仅管理员可操作
        if (!isAdmin()) {
            log.warn("非管理员用户尝试触发等级升级: currentUserId={}, targetUserId={}", getCurrentUserId(), userId);
            return Result.fail("无权限执行此操作，仅管理员可用");
        }
        
        boolean upgraded = userLevelService.checkAndUpgradeLevel(userId);
        log.info("管理员触发等级检查: adminId={}, targetUserId={}, upgraded={}", getCurrentUserId(), userId, upgraded);
        return Result.success(upgraded);
    }
}
