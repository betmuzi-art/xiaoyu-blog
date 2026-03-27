package com.xiao.yu.framework.support;

import com.xiao.yu.common.exception.ForbiddenException;
import com.xiao.yu.common.service.SysConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 功能开关服务
 */
@Component
@RequiredArgsConstructor
public class FeatureToggleService {

    private static final String FRONTEND_GROUP = "frontend";
    private static final String MESSAGE_ENABLED_KEY = "messageEnabled";
    private static final String CHAT_ENABLED_KEY = "chatEnabled";

    private final SysConfigService sysConfigService;

    public boolean isMessageEnabled() {
        return isEnabled(MESSAGE_ENABLED_KEY, true);
    }

    public boolean isChatEnabled() {
        return isEnabled(CHAT_ENABLED_KEY, true);
    }

    public void assertMessageEnabled() {
        if (!isMessageEnabled()) {
            throw new ForbiddenException("留言功能已关闭");
        }
    }

    public void assertChatEnabled() {
        if (!isChatEnabled()) {
            throw new ForbiddenException("即时通讯功能已关闭");
        }
    }

    private boolean isEnabled(String key, boolean defaultValue) {
        return Boolean.parseBoolean(sysConfigService.getConfigValue(FRONTEND_GROUP, key, Boolean.toString(defaultValue)));
    }
}
