package com.xiao.yu.common.enums;

import lombok.Getter;

/**
 * 统一错误码枚举
 * <p>
 * 错误码格式：模块_序号
 * - SYS: 系统级错误
 * - USER: 用户模块错误
 * - ARTICLE: 文章模块错误
 * - COMMENT: 评论模块错误
 * - MSG: 留言模块错误
 * - FRIEND: 好友模块错误
 * - GROUP: 群组模块错误
 * - MESSAGE: 消息模块错误
 * - CHAT: 聊天模块错误
 * - FILE: 文件模块错误
 * - TOKEN: Token 相关错误
 */
@Getter
public enum ErrorCode {

    // ========== 系统级错误 ==========

    /** 系统内部错误 */
    SYS_INTERNAL_ERROR("SYS_001", "系统内部错误"),

    /** 参数校验失败 */
    SYS_PARAM_INVALID("SYS_002", "参数校验失败"),

    /** 请求方法不支持 */
    SYS_METHOD_NOT_SUPPORTED("SYS_003", "请求方法不支持"),

    /** 未授权访问 */
    SYS_UNAUTHORIZED("SYS_004", "未授权访问"),

    /** 权限不足 */
    SYS_FORBIDDEN("SYS_005", "权限不足"),

    /** 请求过于频繁 */
    SYS_RATE_LIMIT_EXCEEDED("SYS_006", "请求过于频繁"),

    // ========== 用户模块错误 ==========

    /** 用户不存在 */
    USER_NOT_FOUND("USER_001", "用户不存在"),

    /** 密码错误 */
    USER_PASSWORD_INCORRECT("USER_002", "密码错误"),

    /** 用户已存在 */
    USER_ALREADY_EXISTS("USER_003", "用户已存在"),

    /** 用户已被禁用 */
    USER_DISABLED("USER_004", "用户已被禁用"),

    // ========== 文章模块错误 ==========

    /** 文章不存在 */
    ARTICLE_NOT_FOUND("ARTICLE_001", "文章不存在"),

    /** 文章已删除 */
    ARTICLE_DELETED("ARTICLE_002", "文章已删除"),

    // ========== 评论模块错误 ==========

    /** 评论不存在 */
    COMMENT_NOT_FOUND("COMMENT_001", "评论不存在"),

    // ========== 留言模块错误 ==========

    /** 留言不存在 */
    MSG_NOT_FOUND("MSG_001", "留言不存在"),

    // ========== 好友模块错误 ==========

    /** 好友不存在 */
    FRIEND_NOT_FOUND("FRIEND_001", "好友不存在"),

    /** 好友请求已存在 */
    FRIEND_REQUEST_EXISTS("FRIEND_002", "好友请求已存在"),

    /** 好友请求不存在 */
    FRIEND_REQUEST_NOT_FOUND("FRIEND_003", "好友请求不存在"),

    /** 已经是好友关系 */
    FRIEND_ALREADY_EXISTS("FRIEND_004", "已经是好友关系"),

    /** 不能添加自己为好友 */
    FRIEND_CANNOT_ADD_SELF("FRIEND_005", "不能添加自己为好友"),

    /** 不是好友关系 */
    FRIEND_NOT_EXISTS("FRIEND_006", "不是好友关系"),

    /** 该好友请求已处理 */
    FRIEND_REQUEST_ALREADY_HANDLED("FRIEND_007", "该好友请求已处理"),

    /** 无权处理此好友请求 */
    FRIEND_REQUEST_NO_PERMISSION("FRIEND_008", "无权处理此好友请求"),

    // ========== 群组模块错误 ==========

    /** 群组不存在 */
    GROUP_NOT_FOUND("GROUP_001", "群组不存在"),

    /** 群组已存在 */
    GROUP_ALREADY_EXISTS("GROUP_002", "群组已存在"),

    /** 不是群组成员 */
    GROUP_NOT_MEMBER("GROUP_003", "不是群组成员"),

    /** 不是群组管理员 */
    GROUP_NOT_ADMIN("GROUP_004", "不是群组管理员"),

    /** 不是群主 */
    GROUP_NOT_OWNER("GROUP_005", "不是群主"),

    /** 群成员数量已达上限 */
    GROUP_MEMBER_LIMIT_EXCEEDED("GROUP_006", "群成员数量已达上限"),

    /** 不能移除群主 */
    GROUP_CANNOT_REMOVE_OWNER("GROUP_007", "不能移除群主"),

    /** 群主不能直接退出群组 */
    GROUP_OWNER_CANNOT_QUIT("GROUP_008", "群主不能直接退出群组"),

    /** 已经是群成员 */
    GROUP_ALREADY_MEMBER("GROUP_009", "已经是群成员"),

    // ========== 消息模块错误 ==========

    /** 消息不存在 */
    MESSAGE_NOT_FOUND("MESSAGE_001", "消息不存在"),

    /** 消息内容不能为空 */
    MESSAGE_CONTENT_EMPTY("MESSAGE_002", "消息内容不能为空"),

    /** 消息内容过长 */
    MESSAGE_CONTENT_TOO_LONG("MESSAGE_003", "消息内容过长"),

    /** 消息发送失败 */
    MESSAGE_SEND_FAILED("MESSAGE_004", "消息发送失败"),

    // ========== 聊天模块错误 ==========

    /** 聊天会话不存在 */
    CHAT_SESSION_NOT_FOUND("CHAT_001", "聊天会话不存在"),

    /** 无效的会话类型 */
    CHAT_SESSION_TYPE_INVALID("CHAT_002", "无效的会话类型"),

    // ========== 文件模块错误 ==========

    /** 文件不能为空 */
    FILE_EMPTY("FILE_001", "文件不能为空"),

    /** 文件大小超过限制 */
    FILE_SIZE_EXCEEDED("FILE_002", "文件大小超过限制"),

    /** 不支持的文件类型 */
    FILE_TYPE_NOT_SUPPORTED("FILE_003", "不支持的文件类型"),

    /** 文件上传失败 */
    FILE_UPLOAD_FAILED("FILE_004", "文件上传失败"),

    // ========== Token 相关错误 ==========

    /** Token 无效 */
    TOKEN_INVALID("TOKEN_001", "Token 无效"),

    /** Token 已过期 */
    TOKEN_EXPIRED("TOKEN_002", "Token 已过期"),

    /** Token 已失效 */
    TOKEN_REVOKED("TOKEN_003", "Token 已失效"),

    // ========== AI 模块错误 ==========

    /** AI 功能未启用 */
    AI_DISABLED("AI_001", "AI 功能未启用"),

    /** AI 模型未配置 */
    AI_NOT_CONFIGURED("AI_002", "AI 模型未配置，请先在后台填写 API Key"),

    /** AI 服务调用失败 */
    AI_REQUEST_FAILED("AI_003", "AI 服务调用失败"),

    /** AI 服务响应超时 */
    AI_TIMEOUT("AI_004", "AI 服务响应超时"),

    /** AI 调用配额已用完 */
    AI_QUOTA_EXCEEDED("AI_005", "今日 AI 调用次数已达上限"),

    /** AI 输入内容为空或不合法 */
    AI_INVALID_INPUT("AI_006", "输入内容为空或不合法");

    private final String code;
    private final String message;

    ErrorCode(String code, String message) {
        this.code = code;
        this.message = message;
    }
}
