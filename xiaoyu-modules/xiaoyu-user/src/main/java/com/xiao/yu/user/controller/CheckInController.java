package com.xiao.yu.user.controller;

import com.xiao.yu.common.result.Result;
import com.xiao.yu.user.vo.CheckInVO;
import com.xiao.yu.user.service.CheckInService;
import com.xiao.yu.framework.web.BaseController;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

/**
 * 签到控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/check-in")
@RequiredArgsConstructor
public class CheckInController extends BaseController {
    
    private final CheckInService checkInService;
    
    /**
     * 用户签到
     */
    @PostMapping
    public Result<CheckInVO> checkIn() {
        Long userId = getCurrentUserIdOrThrow();
        CheckInVO vo = checkInService.checkIn(userId);
        return Result.success(vo);
    }
    
    /**
     * 获取签到信息
     */
    @GetMapping("/info")
    public Result<CheckInVO> getCheckInInfo() {
        Long userId = getCurrentUserIdOrThrow();
        CheckInVO vo = checkInService.getCheckInInfo(userId);
        return Result.success(vo);
    }
    
    /**
     * 检查今天是否已签到
     */
    @GetMapping("/today")
    public Result<Boolean> hasCheckedInToday() {
        Long userId = getCurrentUserIdOrThrow();
        boolean hasChecked = checkInService.hasCheckedInToday(userId);
        return Result.success(hasChecked);
    }
}
