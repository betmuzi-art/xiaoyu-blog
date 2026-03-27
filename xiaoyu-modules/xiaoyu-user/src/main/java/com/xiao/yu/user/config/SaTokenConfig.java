package com.xiao.yu.user.config;

import cn.dev33.satoken.interceptor.SaInterceptor;
import cn.dev33.satoken.router.SaRouter;
import cn.dev33.satoken.stp.StpUtil;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Sa-Token 配置类
 * 负责注册 Sa-Token 拦截器和 CORS 配置
 * 
 * 注意：PasswordEncoder 已迁移到 framework 模块的 PasswordEncoderConfig
 */
@Configuration
public class SaTokenConfig implements WebMvcConfigurer {

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new SaInterceptor(handle -> {
            // 登录校验：匹配所有路径，排除公开路径后校验登录
            SaRouter.match("/**")
                .notMatch(
                    // 认证相关接口
                    "/api/auth/**",
                    // 静态资源与 WebSocket
                    "/uploads/**",
                    "/ws/**",
                    // 分类相关（游客可访问）
                    "/api/categories/**",
                    "/api/article-category/**",
                    // 标签只读接口（游客可访问）
                    "/api/tag/list",
                    "/api/tag/hot",
                    // 文章只读接口
                    "/api/article",
                    "/api/article/{id}",
                    "/api/article/{id}/view",
                    // 专栏只读接口
                    "/api/column",
                    "/api/column/{id}",
                    // 留言只读接口
                    "/api/messages",
                    "/api/messages/{id}",
                    // 说说与弹幕只读接口
                    "/api/moments",
                    "/api/barrages",
                    // 用户公开信息
                    "/api/users/{id}",
                    "/api/users/{id}/stats",
                    "/api/users/{id}/articles",
                    "/api/users/{id}/columns"
                )
                .check(r -> StpUtil.checkLogin());

            // 管理员路径校验
            SaRouter.match("/api/admin/**")
                .check(r -> StpUtil.checkRole("ROLE_ADMIN"));
        })).addPathPatterns("/**");
    }

    @Bean
    public CorsFilter corsFilter() {
        CorsConfiguration config = new CorsConfiguration();
        config.addAllowedOriginPattern("https://www.yuforum.cn");
        config.addAllowedOriginPattern("https://yuforum.cn");
        config.addAllowedOriginPattern("http://localhost:5173");
        config.addAllowedOriginPattern("http://localhost:5174");
        config.addAllowedOriginPattern("http://localhost:3001");
        config.addAllowedOriginPattern("http://127.0.0.1:5173");
        config.addAllowedOriginPattern("http://127.0.0.1:5174");
        config.addAllowedOriginPattern("http://127.0.0.1:3001");
        config.addAllowedMethod("*");
        config.addAllowedHeader("*");
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return new CorsFilter(source);
    }
}
