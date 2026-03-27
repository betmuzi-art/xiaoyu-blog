package com.xiao.yu.user.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

/**
 * Web MVC 配置（业务层补充）
 * 
 * 说明：
 * - TraceId 拦截器已迁移到 framework 模块的 WebMvcConfig
 * - 此处仅注册业务相关的参数解析器
 * - 认证拦截由 SaTokenConfig 中的 SaInterceptor 统一处理
 */
@Configuration
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {

    private final CurrentUserIdResolver currentUserIdResolver;

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(currentUserIdResolver);
    }
}
