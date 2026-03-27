package com.xiao.yu.system.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

@Slf4j
@Configuration
public class FileUploadConfig implements WebMvcConfigurer {

    @Value("${file.upload.path:uploads}")
    private String uploadPath;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String absolutePath;
        if (Paths.get(uploadPath).isAbsolute()) {
            absolutePath = uploadPath;
        } else {
            String projectRoot = System.getProperty("user.dir");
            absolutePath = Paths.get(projectRoot, uploadPath).toAbsolutePath().toString();
        }

        if (!absolutePath.endsWith("/") && !absolutePath.endsWith("\\")) {
            absolutePath += "/";
        }

        registry.addResourceHandler("/uploads/**")
                .addResourceLocations("file:" + absolutePath)
                .setCacheControl(CacheControl.maxAge(7, TimeUnit.DAYS)
                        .cachePublic()
                        .mustRevalidate());

        log.info("Static resource mapping configured: /uploads/** -> file:{}", absolutePath);
        log.info("Upload resource cache policy: maxAge=7d, public, mustRevalidate");
    }
}
