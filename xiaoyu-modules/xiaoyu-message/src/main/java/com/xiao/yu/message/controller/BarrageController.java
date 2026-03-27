package com.xiao.yu.message.controller;

import com.xiao.yu.common.exception.UnauthorizedException;
import com.xiao.yu.common.result.Result;
import com.xiao.yu.framework.web.BaseController;
import com.xiao.yu.message.dto.BarrageDto;
import com.xiao.yu.message.service.BarrageService;
import com.xiao.yu.message.vo.BarrageVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/barrages")
@RequiredArgsConstructor
public class BarrageController extends BaseController {

    private final BarrageService barrageService;

    @GetMapping
    public Result<List<BarrageVO>> list(@RequestParam(required = false, defaultValue = "60") Integer limit) {
        return Result.success(barrageService.getLatestBarrages(limit));
    }

    @PostMapping
    public Result<BarrageVO> create(@Valid @RequestBody BarrageDto dto) {
        Long userId = getCurrentUserId();
        if (userId == null) {
            throw new UnauthorizedException("请先登录");
        }
        return Result.success(barrageService.createBarrage(dto, userId));
    }
}
