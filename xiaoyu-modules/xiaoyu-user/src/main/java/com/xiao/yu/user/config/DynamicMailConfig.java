package com.xiao.yu.user.config;

import com.xiao.yu.common.service.SysConfigService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import java.util.Map;
import java.util.Properties;

@Slf4j
@Configuration
public class DynamicMailConfig {

    private final SysConfigService sysConfigService;

    public DynamicMailConfig(SysConfigService sysConfigService) {
        this.sysConfigService = sysConfigService;
    }

    @Bean
    @Primary
    public JavaMailSender dynamicMailSender() {
        return new DelegatingMailSender();
    }

    private JavaMailSenderImpl createMailSender() {
        Map<String, String> config = sysConfigService.getGroupConfig("oauth");
        JavaMailSenderImpl sender = new JavaMailSenderImpl();
        sender.setHost(getOrDefault(config, "emailHost", ""));
        sender.setPort(Integer.parseInt(getOrDefault(config, "emailPort", "465")));
        sender.setUsername(getOrDefault(config, "emailUsername", ""));
        sender.setPassword(getOrDefault(config, "emailPassword", ""));
        Properties props = sender.getJavaMailProperties();
        props.put("mail.transport.protocol", "smtp");
        props.put("mail.smtp.auth", "true");
        int port = sender.getPort();
        if (port == 465) {
            props.put("mail.smtp.ssl.enable", "true");
            props.put("mail.smtp.socketFactory.port", "465");
            props.put("mail.smtp.socketFactory.class", "javax.net.ssl.SSLSocketFactory");
        } else {
            props.put("mail.smtp.starttls.enable", "true");
        }
        props.put("mail.smtp.connectiontimeout", "5000");
        props.put("mail.smtp.timeout", "5000");
        props.put("mail.smtp.writetimeout", "5000");
        return sender;
    }

    private String getOrDefault(Map<String, String> config, String key, String defaultValue) {
        if (config == null) return defaultValue;
        String val = config.get(key);
        return (val != null && !val.isEmpty()) ? val : defaultValue;
    }

    private class DelegatingMailSender extends JavaMailSenderImpl {
        @Override public void send(org.springframework.mail.SimpleMailMessage simpleMessage) { createMailSender().send(simpleMessage); }
        @Override public void send(org.springframework.mail.SimpleMailMessage... simpleMessages) { createMailSender().send(simpleMessages); }
        @Override public void send(jakarta.mail.internet.MimeMessage mimeMessage) throws org.springframework.mail.MailException { createMailSender().send(mimeMessage); }
        @Override public void send(jakarta.mail.internet.MimeMessage... mimeMessages) throws org.springframework.mail.MailException { createMailSender().send(mimeMessages); }
        @Override public void send(org.springframework.mail.javamail.MimeMessagePreparator mimeMessagePreparator) { createMailSender().send(mimeMessagePreparator); }
        @Override public void send(org.springframework.mail.javamail.MimeMessagePreparator... mimeMessagePreparators) { createMailSender().send(mimeMessagePreparators); }
        @Override public jakarta.mail.internet.MimeMessage createMimeMessage() { return createMailSender().createMimeMessage(); }
    }
}
