package com.xiao.yu.system.monitor;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.net.InetAddress;
import java.util.HashMap;
import java.util.Map;

@Service
@Slf4j
public class AlertService {

    @Value("${alert.webhook.url:}") private String webhookUrl;
    @Value("${alert.enabled:false}") private boolean alertEnabled;
    private final RestTemplate restTemplate = new RestTemplate();

    public void sendAlert(String title, String message, AlertLevel level) {
        if (!alertEnabled || webhookUrl == null || webhookUrl.isEmpty()) return;
        try {
            Map<String, Object> alert = new HashMap<>();
            alert.put("title", title); alert.put("message", message); alert.put("level", level.name());
            alert.put("timestamp", System.currentTimeMillis());
            alert.put("hostname", InetAddress.getLocalHost().getHostName());
            restTemplate.postForObject(webhookUrl, alert, String.class);
        } catch (Exception e) { log.error("发送告警失败: title={}", title, e); }
    }

    public void sendAlert(String title, String message, AlertLevel level, Map<String, Object> details) {
        if (!alertEnabled || webhookUrl == null || webhookUrl.isEmpty()) return;
        try {
            Map<String, Object> alert = new HashMap<>();
            alert.put("title", title); alert.put("message", message); alert.put("level", level.name());
            alert.put("timestamp", System.currentTimeMillis());
            alert.put("hostname", InetAddress.getLocalHost().getHostName());
            alert.put("details", details);
            restTemplate.postForObject(webhookUrl, alert, String.class);
        } catch (Exception e) { log.error("发送告警失败: title={}", title, e); }
    }

    public enum AlertLevel { INFO, WARNING, ERROR, CRITICAL }
}
