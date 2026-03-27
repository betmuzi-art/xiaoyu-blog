package com.xiao.yu.common.constants;

/**
 * Redis Key 命名规范常量类
 *
 * 命名规范：{业务模块}:{数据类型}:{具体标识}
 * 例如：im:user:info:1001 表示 IM 模块的用户信息，用户 ID 为 1001
 *
 * 设计原则：
 * 1. 使用冒号分隔，便于 Redis 可视化工具分组展示
 * 2. 业务模块前缀统一，避免 Key 冲突
 * 3. 包含过期时间说明，便于维护
 *
 * @author xiaoyu
 */
public class RedisKeyConstants {

    /**
     * ========== TTL 时间常量（单位：秒）==========
     */

    /** 5 分钟 */
    public static final long TTL_5_MINUTES = 5 * 60;

    /** 10 分钟 */
    public static final long TTL_10_MINUTES = 10 * 60;

    /** 30 分钟 */
    public static final long TTL_30_MINUTES = 30 * 60;

    /** 1 小时 */
    public static final long TTL_1_HOUR = 60 * 60;

    /** 1 天 */
    public static final long TTL_1_DAY = 24 * 60 * 60;

    /**
     * ========== 用户相关缓存 ==========
     */
    
    /**
     * 用户基本信息缓存
     * Key: im:user:info:{userId}
     * Value: User 对象（JSON）
     * TTL: 30 分钟
     * 
     * 使用场景：
     * - WebSocket 握手时验证用户
     * - 消息发送时获取发送者信息
     * - 好友列表展示时获取用户头像、昵称
     */
    public static final String USER_INFO = "im:user:info:";
    
    /**
     * 用户在线状态
     * Key: im:user:online:{userId}
     * Value: "1"（在线）或不存在（离线）
     * TTL: 5 分钟（通过心跳续期）
     * 
     * 使用场景：
     * - 判断用户是否在线
     * - 消息推送时选择推送策略
     */
    public static final String USER_ONLINE = "im:user:online:";
    
    /**
     * 用户 WebSocket Session ID
     * Key: im:user:session:{userId}
     * Value: WebSocket Session ID（String）
     * TTL: 与在线状态同步
     * 
     * 使用场景：
     * - 根据用户 ID 查找 WebSocket Session
     * - 实现消息推送
     */
    public static final String USER_SESSION = "im:user:session:";

    /**
     * ========== 好友关系缓存 ==========
     */
    
    /**
     * 用户的好友列表
     * Key: im:friend:list:{userId}
     * Value: Set<Long>（好友 ID 集合）
     * TTL: 30 分钟
     * 
     * 使用场景：
     * - 快速判断两个用户是否为好友关系
     * - 消息发送前的权限校验
     * 
     * 为什么用 Set：
     * - 支持 O(1) 时间复杂度的成员判断（SISMEMBER）
     * - 自动去重
     */
    public static final String FRIEND_LIST = "im:friend:list:";
    
    /**
     * 好友详细信息（包含备注等）
     * Key: im:friend:info:{userId}:{friendId}
     * Value: Friend 对象（JSON）
     * TTL: 30 分钟
     * 
     * 使用场景：
     * - 获取好友备注名
     * - 获取好友关系创建时间
     */
    public static final String FRIEND_INFO = "im:friend:info:";

    /**
     * ========== 群组关系缓存 ==========
     */
    
    /**
     * 用户加入的群组列表
     * Key: im:group:user:{userId}
     * Value: Set<Long>（群组 ID 集合）
     * TTL: 30 分钟
     * 
     * 使用场景：
     * - 快速判断用户是否在某个群组
     * - 群消息发送前的权限校验
     */
    public static final String GROUP_USER_LIST = "im:group:user:";
    
    /**
     * 群组成员列表
     * Key: im:group:members:{groupId}
     * Value: Set<Long>（成员 ID 集合）
     * TTL: 30 分钟
     * 
     * 使用场景：
     * - 群消息推送时获取所有成员
     * - 判断用户是否为群成员
     */
    public static final String GROUP_MEMBERS = "im:group:members:";
    
    /**
     * 群组基本信息
     * Key: im:group:info:{groupId}
     * Value: Group 对象（JSON）
     * TTL: 30 分钟
     * 
     * 使用场景：
     * - 获取群名称、头像
     * - 获取群主信息
     */
    public static final String GROUP_INFO = "im:group:info:";

    /**
     * ========== 会话（Session）缓存 ==========
     */
    
    /**
     * 用户的会话列表
     * Key: im:session:list:{userId}
     * Value: List<ChatSessionVO>（会话列表，按最后消息时间排序）
     * TTL: 10 分钟
     * 
     * 使用场景：
     * - 用户打开聊天页面时快速加载会话列表
     * - 避免频繁查询数据库
     * 
     * 为什么 TTL 较短：
     * - 会话列表变化频繁（新消息、未读数变化）
     * - 需要保证数据实时性
     */
    public static final String SESSION_LIST = "im:session:list:";
    
    /**
     * 会话未读消息数（Hash 结构）
     * Key: im:session:unread:{userId}
     * Field: {targetId}:{sessionType}
     * Value: Integer（未读数）
     * TTL: 永久（通过业务逻辑清零）
     * 
     * 使用场景：
     * - 实时更新未读消息数
     * - 红点提示
     * - 定时同步到数据库
     * 
     * 为什么使用 Hash：
     * 1. 减少 Key 数量，节省内存
     * 2. 支持批量操作（HGETALL、HMSET）
     * 3. 方便定时同步时扫描
     */
    public static final String SESSION_UNREAD_PREFIX = "im:session:unread:";
    
    /**
     * 会话未读消息数（旧版，已废弃）
     * @deprecated 使用 SESSION_UNREAD_PREFIX 代替
     */
    @Deprecated
    public static final String SESSION_UNREAD = "im:session:unread:";

    /**
     * ========== 消息缓存 ==========
     */
    
    /**
     * 最近消息列表（用于快速加载）
     * Key: im:message:recent:{sessionId}
     * Value: List<ChatMessageVO>（最近 50 条消息）
     * TTL: 5 分钟
     * 
     * 使用场景：
     * - 用户打开聊天窗口时快速加载最近消息
     * - 减少数据库查询压力
     * 
     * 为什么只缓存 50 条：
     * - 平衡内存占用和用户体验
     * - 历史消息通过分页查询数据库
     */
    public static final String MESSAGE_RECENT = "im:message:recent:";

    /**
     * ========== 分布式锁 Key ==========
     */
    
    /**
     * 消息发送锁（防止重复发送）
     * Key: im:lock:send:{userId}:{timestamp}
     * TTL: 5 秒
     */
    public static final String LOCK_MESSAGE_SEND = "im:lock:send:";
    
    /**
     * 好友关系操作锁
     * Key: im:lock:friend:{userId}:{friendId}
     * TTL: 10 秒
     */
    public static final String LOCK_FRIEND_OP = "im:lock:friend:";

    /**
     * ========== 限流 Key ==========
     */
    
    /**
     * 用户消息发送频率限制
     * Key: im:limit:send:{userId}
     * Value: 发送次数
     * TTL: 1 分钟
     * 
     * 限制：每分钟最多 60 条消息
     */
    public static final String LIMIT_MESSAGE_SEND = "im:limit:send:";

    /**
     * ========== 浏览量缓存 ==========
     */

    /**
     * 留言浏览量增量
     * Key: im:msg:views:{messageId}
     * Value: Integer（浏览量增量）
     * TTL: 无过期（由定时任务同步后删除）
     */
    public static final String MESSAGE_VIEWS = "im:msg:views:";

    /**
     * 文章浏览量增量
     * Key: im:article:views:{articleId}
     * Value: Integer（浏览量增量）
     * TTL: 无过期（由定时任务同步后删除）
     */
    public static final String ARTICLE_VIEWS = "im:article:views:";

    /**
     * ========== 文章点赞缓存 ==========
     */

    /**
     * 文章点赞用户集合
     * Key: im:article:like:{articleId}
     * Value: Set<Long>（点赞用户 ID 集合）
     * TTL: 无过期（由定时任务同步后清理）
     *
     * 使用场景：
     * - 记录某篇文章被哪些用户点赞
     * - 快速判断用户是否已点赞（SISMEMBER O(1)）
     */
    public static final String ARTICLE_LIKE = "im:article:like:";

    /**
     * 文章取消点赞用户集合
     * Key: im:article:unlike:{articleId}
     * Value: Set<Long>（取消点赞的用户 ID 集合）
     * TTL: 无过期（由定时任务同步后清理）
     *
     * 使用场景：
     * - 记录某篇文章被哪些用户取消了点赞
     * - 定时任务同步时批量删除数据库记录
     */
    public static final String ARTICLE_UNLIKE = "im:article:unlike:";

    /**
     * 待同步点赞变更的文章 ID 集合
     * Key: im:article:like:pending
     * Value: Set<Long>（有待同步点赞变更的文章 ID）
     * TTL: 无过期
     *
     * 使用场景：
     * - 定时任务扫描此集合，获取需要同步的文章 ID
     * - 避免全量扫描 Redis key
     */
    public static final String ARTICLE_LIKE_PENDING = "im:article:like:pending";

    /**
     * 构建文章点赞集合 Key
     */
    public static String buildArticleLikeKey(Long articleId) {
        return ARTICLE_LIKE + articleId;
    }

    /**
     * 构建文章取消点赞集合 Key
     */
    public static String buildArticleUnlikeKey(Long articleId) {
        return ARTICLE_UNLIKE + articleId;
    }

    /**
     * ========== 工具方法 ==========
     */
    
    /**
     * 构建用户信息缓存 Key
     */
    public static String buildUserInfoKey(Long userId) {
        return USER_INFO + userId;
    }
    
    /**
     * 构建用户在线状态 Key
     */
    public static String buildUserOnlineKey(Long userId) {
        return USER_ONLINE + userId;
    }
    
    /**
     * 构建用户 Session Key
     */
    public static String buildUserSessionKey(Long userId) {
        return USER_SESSION + userId;
    }
    
    /**
     * 构建好友列表 Key
     */
    public static String buildFriendListKey(Long userId) {
        return FRIEND_LIST + userId;
    }
    
    /**
     * 构建好友信息 Key
     */
    public static String buildFriendInfoKey(Long userId, Long friendId) {
        return FRIEND_INFO + userId + ":" + friendId;
    }
    
    /**
     * 构建用户群组列表 Key
     */
    public static String buildGroupUserListKey(Long userId) {
        return GROUP_USER_LIST + userId;
    }
    
    /**
     * 构建群组成员列表 Key
     */
    public static String buildGroupMembersKey(Long groupId) {
        return GROUP_MEMBERS + groupId;
    }
    
    /**
     * 构建群组信息 Key
     */
    public static String buildGroupInfoKey(Long groupId) {
        return GROUP_INFO + groupId;
    }
    
    /**
     * 构建会话列表 Key
     */
    public static String buildSessionListKey(Long userId) {
        return SESSION_LIST + userId;
    }
    
    /**
     * 构建会话未读数 Key
     */
    public static String buildSessionUnreadKey(Long userId, Long sessionId) {
        return SESSION_UNREAD_PREFIX + userId + ":" + sessionId;
    }
    
    /**
     * 构建最近消息 Key
     */
    public static String buildMessageRecentKey(Long sessionId) {
        return MESSAGE_RECENT + sessionId;
    }
    
    /**
     * 构建消息发送锁 Key
     */
    public static String buildLockMessageSendKey(Long userId, Long timestamp) {
        return LOCK_MESSAGE_SEND + userId + ":" + timestamp;
    }
    
    /**
     * 构建好友操作锁 Key
     */
    public static String buildLockFriendOpKey(Long userId, Long friendId) {
        // 确保两个用户 ID 的顺序一致，避免死锁
        Long minId = Math.min(userId, friendId);
        Long maxId = Math.max(userId, friendId);
        return LOCK_FRIEND_OP + minId + ":" + maxId;
    }
    
    /**
     * 构建消息发送限流 Key
     */
    public static String buildLimitMessageSendKey(Long userId) {
        return LIMIT_MESSAGE_SEND + userId;
    }
}
