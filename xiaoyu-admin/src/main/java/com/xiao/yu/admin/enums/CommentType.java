package com.xiao.yu.admin.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 评论类型枚举
 */
@Getter
@AllArgsConstructor
public enum CommentType {
    /**
     * 文章评论
     */
    ARTICLE("article", "文章评论"),
    
    /**
     * 留言评论
     */
    MESSAGE("message", "留言评论");

    private final String code;
    private final String description;

    public static CommentType fromCode(String code) {
        for (CommentType type : values()) {
            if (type.code.equals(code)) {
                return type;
            }
        }
        throw new IllegalArgumentException("无效的评论类型: " + code);
    }

    public static boolean isValid(String code) {
        try {
            fromCode(code);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
