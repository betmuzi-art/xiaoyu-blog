package com.xiao.yu.user.config;

import com.xiao.yu.common.service.SysConfigService;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import java.util.Map;

@Data
@Component
@ConfigurationProperties(prefix = "oauth")
public class OAuthProperties {

    private final SysConfigService sysConfigService;
    private String frontendBaseUrl = "http://localhost:5173";
    private QQ qq = new QQ();
    private WeChat wechat = new WeChat();
    private WeChatMp wechatMp = new WeChatMp();
    private Email email = new Email();

    public OAuthProperties(SysConfigService sysConfigService) {
        this.sysConfigService = sysConfigService;
    }

    @PostConstruct
    public void loadFromDatabase() {
        try {
            Map<String, String> config = sysConfigService.getGroupConfig("oauth");
            if (config == null || config.isEmpty()) return;
            if (hasValue(config, "qqAppId")) qq.setAppId(config.get("qqAppId"));
            if (hasValue(config, "qqAppSecret")) qq.setAppSecret(config.get("qqAppSecret"));
            if (hasValue(config, "qqRedirectUri")) qq.setRedirectUri(config.get("qqRedirectUri"));
            if (hasValue(config, "wechatAppId")) wechat.setAppId(config.get("wechatAppId"));
            if (hasValue(config, "wechatAppSecret")) wechat.setAppSecret(config.get("wechatAppSecret"));
            if (hasValue(config, "wechatRedirectUri")) wechat.setRedirectUri(config.get("wechatRedirectUri"));
            if (hasValue(config, "wechatMpAppId")) wechatMp.setAppId(config.get("wechatMpAppId"));
            if (hasValue(config, "wechatMpAppSecret")) wechatMp.setAppSecret(config.get("wechatMpAppSecret"));
            if (hasValue(config, "wechatMpToken")) wechatMp.setToken(config.get("wechatMpToken"));
            if (config.containsKey("emailEnabled")) email.setEnabled("true".equals(config.get("emailEnabled")));
        } catch (Exception e) { /* 静默回退到 yml 配置 */ }
    }

    public void reload() { loadFromDatabase(); }

    public boolean isProviderEnabled(String provider) {
        try {
            String value = sysConfigService.getConfigValue("oauth", provider + "Enabled", "false");
            return "true".equals(value);
        } catch (Exception e) { return false; }
    }

    private boolean hasValue(Map<String, String> config, String key) {
        return config.containsKey(key) && config.get(key) != null && !config.get(key).isEmpty();
    }

    @Data public static class QQ { private String appId; private String appSecret; private String redirectUri; }
    @Data public static class WeChat { private String appId; private String appSecret; private String redirectUri; }
    @Data public static class WeChatMp { private String appId; private String appSecret; private String token; }
    @Data public static class Email { private boolean enabled = true; }
}
