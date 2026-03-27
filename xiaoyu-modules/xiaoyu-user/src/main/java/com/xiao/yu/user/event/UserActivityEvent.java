package com.xiao.yu.user.event;

import com.xiao.yu.common.enums.ActionType;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

/**
 * 用户活跃事件
 */
@Getter
public class UserActivityEvent extends ApplicationEvent {

    private final Long userId;
    private final ActionType actionType;

    public UserActivityEvent(Object source, Long userId, ActionType actionType) {
        super(source);
        this.userId = userId;
        this.actionType = actionType;
    }
}
