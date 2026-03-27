package com.xiao.yu.user.controller;

import com.xiao.yu.user.service.PublicMediaProxyService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

/**
 * 公开媒体代理控制器。
 * 对前台暴露受签名保护的视频播放地址，避免直接暴露真实资源地址。
 */
@RestController
@RequestMapping("/api/auth/media")
@RequiredArgsConstructor
public class PublicMediaController {

    private final PublicMediaProxyService publicMediaProxyService;

    @GetMapping("/video/{token:.+}")
    public ResponseEntity<StreamingResponseBody> streamVideo(
            @PathVariable String token,
            @RequestHeader(value = HttpHeaders.RANGE, required = false) String rangeHeader) {
        return publicMediaProxyService.streamVideo(token, rangeHeader);
    }
}
