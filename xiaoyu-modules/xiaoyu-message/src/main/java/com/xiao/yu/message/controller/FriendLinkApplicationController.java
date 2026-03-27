package com.xiao.yu.message.controller;

import com.xiao.yu.common.result.Result;
import com.xiao.yu.framework.web.BaseController;
import com.xiao.yu.message.dto.FriendLinkApplicationSubmitDto;
import com.xiao.yu.message.service.FriendLinkApplicationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/friend-links/applications")
@RequiredArgsConstructor
public class FriendLinkApplicationController extends BaseController {

    private final FriendLinkApplicationService friendLinkApplicationService;

    @PostMapping
    public Result<Long> submit(@Valid @RequestBody FriendLinkApplicationSubmitDto dto) {
        Long userId = getCurrentUserId();
        return Result.success(friendLinkApplicationService.submitApplication(dto, userId));
    }
}
