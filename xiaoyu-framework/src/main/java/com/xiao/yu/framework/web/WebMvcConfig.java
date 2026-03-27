package com.xiao.yu.framework.web;

import com.xiao.yu.framework.web.interceptor.TraceIdInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web MVC 配置（框架层）
 * 注册框架级拦截器
 * 
 * 说明：
 * - 认证拦截由 user 模块的 SaTokenConfig 处理
 * - @CurrentUserId 参数解析器由 user 模块注册
 */
@Configuration("frameworkWebMvcConfig")
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {

    private final TraceIdInterceptor traceIdInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(traceIdInterceptor)
                .addPathPatterns("/**")
                .order(0);
    }
}
