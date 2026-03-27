package com.xiao.yu.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 用户行为类型枚举
 */
@Getter
@AllArgsConstructor
public enum ActionType {

    PUBLISH_ARTICLE(20, "发布文章"),
    POST_COMMENT(2, "发表评论"),
    LIKE_ARTICLE(1, "点赞文章");

    private final int xp;
    private final String description;
}
