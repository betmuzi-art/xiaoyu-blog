package com.xiao.yu;

import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.annotations.Mapper;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.Environment;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.util.Arrays;

/**
 * Spring Boot 启动类
 *
 */
@Slf4j
@SpringBootApplication
@MapperScan(basePackages = "com.xiao.yu", annotationClass = Mapper.class)
@EnableScheduling
@EnableAsync
public class XiaoYuApplication {

    private static final String STARTUP_ART = """
             __  _                               __          __
      __  __/ /_(_)___ _____  ____  __  ____    / /_  ____  / /___  ____ _
     / / / / __/ / __ `/ __ \\/ __ \\/ / / / /   / __ \\/ __ \\/ / __ \\/ __ `/
    / /_/ / /_/ / /_/ / /_/ / /_/ / /_/ / /___/ /_/ / /_/ / / /_/ / /_/ /
    \\__,_/\\__/_/\\__,_/\\____/\\____/\\__,_/_____/_.___/\\____/_/\\____/\\__, /
                                                                  /____/
    """;

    public static void main(String[] args) {
        SpringApplication.run(XiaoYuApplication.class, args);
        log.info("小羽博客后端启动成功!");
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady(ApplicationReadyEvent event) {
        Environment environment = event.getApplicationContext().getEnvironment();
        String port = environment.getProperty("local.server.port",
                environment.getProperty("server.port", "8080"));
        String contextPath = environment.getProperty("server.servlet.context-path", "");
        String profile = Arrays.stream(environment.getActiveProfiles()).findFirst().orElse("default");
        String normalizedContextPath = contextPath.isBlank()
                ? ""
                : (contextPath.startsWith("/") ? contextPath : "/" + contextPath);

        String baseUrl = "http://127.0.0.1:" + port + normalizedContextPath;
        String websocketUrl = "ws://127.0.0.1:" + port + normalizedContextPath + "/ws/connect";

        System.out.println();
        System.out.println(STARTUP_ART);
        System.out.println("==================================================");
        System.out.println("  小羽博客后端启动成功!");
        System.out.println("  Profile   : " + profile);
        System.out.println("  HTTP      : " + baseUrl);
        System.out.println("  WebSocket : " + websocketUrl);
        System.out.println("==================================================");
        System.out.println();
    }
}
