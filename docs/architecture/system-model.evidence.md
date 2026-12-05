# 小羽博客系统架构证据索引

- 模型范围：`xiaoyu-blog-plus` 当前状态（current-state），不包含目标架构。
- 证据类型：代码、Maven 配置、Spring 配置、SQL Schema、前端路由/API 客户端、README。
- 置信度：`high` 直接代码/配置证据；`medium` 多个部分信号一致但无直接运行证据；`low` 仅命名/结构推断；`unknown` 待验证。
- 生成日期：2026-10-20。
- 说明：本文件是 `system-model.dsl`、`system-context.dsl`、`system-modules.dot`、`article-publish-audit.dot` 的证据底稿。

## 1. 参与者与系统边界

| ID | 类型 | 名称 | 置信度 | 证据 |
| --- | --- | --- | --- | --- |
| ACT-01 | actor | 访客 / 注册用户 | high | `README.md:20-28`；`web-ui-user/src/router/index.ts:35-123` |
| ACT-02 | actor | 管理员 | high | `xiaoyu-modules/xiaoyu-user/src/main/java/com/xiao/yu/user/config/SaTokenConfig.java:61-63`；`web-ui-admin/src/router/index.ts:194-228` |
| SYS-01 | software system | 小羽博客社区系统 | high | `README.md:4-20`；`pom.xml:22-29` |
| EXT-01 | external system | QQ OAuth | high | `xiaoyu-modules/xiaoyu-user/src/main/java/com/xiao/yu/user/service/impl/QQOAuthStrategy.java:23-26` |
| EXT-02 | external system | 微信开放平台 | high | `xiaoyu-modules/xiaoyu-user/src/main/java/com/xiao/yu/user/service/impl/WeChatOAuthStrategy.java:20-22` |
| EXT-03 | external system | 微信公众号平台 | high | `xiaoyu-modules/xiaoyu-user/src/main/java/com/xiao/yu/user/service/impl/WeChatMpStrategy.java:36-38` |
| EXT-04 | external system | SMTP 邮件服务 | high | `xiaoyu-modules/xiaoyu-user/pom.xml:41`；`xiaoyu-modules/xiaoyu-user/src/main/java/com/xiao/yu/user/config/DynamicMailConfig.java:33-50` |
| EXT-05 | external system | 对象存储（OSS / COS / 七牛） | high | `xiaoyu-server/src/main/resources/application.yml:31-48`；`xiaoyu-system/src/main/java/com/xiao/yu/system/storage/FileStorageFactory.java:45-56` |
| EXT-06 | external system | 外部媒体源（inferred） | low | `xiaoyu-modules/xiaoyu-user/src/main/java/com/xiao/yu/user/service/PublicMediaProxyService.java:100-106` 显示远程视频转发分支，但实际配置地址不在仓库中 |

## 2. 容器节点

| ID | 类型 | 名称 | 置信度 | 证据 |
| --- | --- | --- | --- | --- |
| CT-01 | container | 用户端 SPA | high | `web-ui-user/package.json:13-29`；`web-ui-user/vite.config.ts:114-127` |
| CT-02 | container | 管理端 SPA | high | `web-ui-admin/package.json:13-24`；`web-ui-admin/vite.config.ts:31-45` |
| CT-03 | container | 后端服务（REST + WebSocket） | high | `xiaoyu-server/src/main/java/com/xiao/yu/XiaoYuApplication.java:20-24`；`xiaoyu-server/pom.xml:23-65`；`xiaoyu-server/src/main/resources/application-dev.yml:4-5` |
| CT-04 | data store | MySQL 业务数据库 | high | `xiaoyu-server/src/main/resources/application-dev.yml:7-21`；`sql/xiaoyu-blog.sql:8-1695`（59 张表） |
| CT-05 | data store | Redis | high | `xiaoyu-server/src/main/resources/application-dev.yml:36-49`；`xiaoyu-modules/xiaoyu-user/pom.xml:31` |
| CT-06 | data store | 本地上传目录 `uploads/` | high | `xiaoyu-system/src/main/java/com/xiao/yu/system/config/FileUploadConfig.java:21-41`；`xiaoyu-server/src/main/resources/application.yml:19-29` |

## 3. 后端模块节点

所有模块均为 Maven 模块，最终由 `xiaoyu-server` 打包为一个 Spring Boot 进程；模块不是独立部署单元。

| ID | 模块 | 职责（证据支持） | 置信度 | 证据 |
| --- | --- | --- | --- | --- |
| MOD-01 | `xiaoyu-common` | 统一结果、异常、工具、注解、枚举 | high | `xiaoyu-common/src/main/java/com/xiao/yu/common`；`xiaoyu-framework/pom.xml:21` |
| MOD-02 | `xiaoyu-framework` | Web 配置、全局异常、Redis 工具、限流切面、TraceId、异步配置 | high | `xiaoyu-framework/src/main/java/com/xiao/yu/framework`；`xiaoyu-server/pom.xml:23` |
| MOD-03 | `xiaoyu-user` | 认证、OAuth、邮箱验证码、RBAC、等级、签到、钱包、媒体代理 | high | `xiaoyu-modules/xiaoyu-user/src/main/java/com/xiao/yu/user`；`xiaoyu-server/pom.xml:29` |
| MOD-04 | `xiaoyu-content` | 文章、分类、标签、专栏、相册、文章评论、版本历史 | high | `xiaoyu-modules/xiaoyu-content/src/main/java/com/xiao/yu/content`；`xiaoyu-server/pom.xml:33` |
| MOD-05 | `xiaoyu-message` | 留言、留言评论、说说、弹幕、友链申请、社交聚合入口 | high | `xiaoyu-modules/xiaoyu-message/src/main/java/com/xiao/yu/message`；`xiaoyu-server/pom.xml:37` |
| MOD-06 | `xiaoyu-chat` | 私聊、群聊、通知、未读、WebSocket | high | `xiaoyu-modules/xiaoyu-chat/src/main/java/com/xiao/yu/chat`；`xiaoyu-server/pom.xml:41` |
| MOD-07 | `xiaoyu-social` | 好友、好友请求、群组关系 | high | `xiaoyu-modules/xiaoyu-social/src/main/java/com/xiao/yu/social`；`xiaoyu-server/pom.xml:45` |
| MOD-08 | `xiaoyu-system` | 配置、字典、文件上传、搜索、缓存管理、管理端聊天、存储抽象 | high | `xiaoyu-system/src/main/java/com/xiao/yu/system`；`xiaoyu-server/pom.xml:49` |
| MOD-09 | `xiaoyu-admin` | 管理端控制器与服务编排（用户、角色、审核、存储、仪表盘等） | high | `xiaoyu-admin/src/main/java/com/xiao/yu/admin/controller`；`xiaoyu-server/pom.xml:53` |
| MOD-10 | `xiaoyu-server` | 启动类、Profile、WebSocket 依赖、MySQL 驱动、Redisson | high | `xiaoyu-server/src/main/java/com/xiao/yu/XiaoYuApplication.java:20-24`；`xiaoyu-server/pom.xml:23-65` |

## 4. 模块编译期依赖

边方向：调用方 → 被依赖方。均为 Maven 编译依赖，不代表运行时网络调用。

| ID | From | To | 证据 |
| --- | --- | --- | --- |
| DEP-01 | framework | common | `xiaoyu-framework/pom.xml:21` |
| DEP-02 | user | framework | `xiaoyu-modules/xiaoyu-user/pom.xml:22` |
| DEP-03 | social | framework | `xiaoyu-modules/xiaoyu-social/pom.xml:22` |
| DEP-04 | social | user | `xiaoyu-modules/xiaoyu-social/pom.xml:27` |
| DEP-05 | content | framework | `xiaoyu-modules/xiaoyu-content/pom.xml:22` |
| DEP-06 | content | user | `xiaoyu-modules/xiaoyu-content/pom.xml:27` |
| DEP-07 | message | framework | `xiaoyu-modules/xiaoyu-message/pom.xml:22` |
| DEP-08 | message | user | `xiaoyu-modules/xiaoyu-message/pom.xml:27` |
| DEP-09 | message | content | `xiaoyu-modules/xiaoyu-message/pom.xml:31` |
| DEP-10 | message | chat | `xiaoyu-modules/xiaoyu-message/pom.xml:35` |
| DEP-11 | chat | framework | `xiaoyu-modules/xiaoyu-chat/pom.xml:22` |
| DEP-12 | chat | user | `xiaoyu-modules/xiaoyu-chat/pom.xml:27` |
| DEP-13 | chat | social | `xiaoyu-modules/xiaoyu-chat/pom.xml:31` |
| DEP-14 | system | framework | `xiaoyu-system/pom.xml:21` |
| DEP-15 | system | user | `xiaoyu-system/pom.xml:26` |
| DEP-16 | system | content | `xiaoyu-system/pom.xml:30` |
| DEP-17 | system | message | `xiaoyu-system/pom.xml:34` |
| DEP-18 | system | chat | `xiaoyu-system/pom.xml:38` |
| DEP-19 | system | social | `xiaoyu-system/pom.xml:42` |
| DEP-20 | admin | framework | `xiaoyu-admin/pom.xml:25` |
| DEP-21 | admin | user | `xiaoyu-admin/pom.xml:31` |
| DEP-22 | admin | content | `xiaoyu-admin/pom.xml:35` |
| DEP-23 | admin | message | `xiaoyu-admin/pom.xml:39` |
| DEP-24 | admin | chat | `xiaoyu-admin/pom.xml:43` |
| DEP-25 | admin | system | `xiaoyu-admin/pom.xml:47` |
| DEP-26 | server | framework / user / content / message / chat / social / system / admin | `xiaoyu-server/pom.xml:23-53` |

## 5. 运行时关系

| ID | From | To | 类型 | 协议 / 同步性 | 置信度 | 证据 |
| --- | --- | --- | --- | --- | --- | --- |
| RT-01 | 用户端 SPA | 后端服务 | calls | HTTPS，开发代理 `/api` | high | `web-ui-user/src/utils/request.ts:61-67`；`web-ui-user/vite.config.ts:114-127` |
| RT-02 | 管理端 SPA | 后端服务 | calls | HTTPS，开发代理 `/api` | high | `web-ui-admin/src/utils/request.ts:33-46`；`web-ui-admin/vite.config.ts:31-45` |
| RT-03 | 用户端 SPA | 后端服务 | websocket | WS `/ws/connect`，Sa-Token 握手校验 | high | `xiaoyu-server/src/main/java/com/xiao/yu/XiaoYuApplication.java:52-53`；`xiaoyu-modules/xiaoyu-chat/src/main/java/com/xiao/yu/chat/websocket/config/WebSocketConfig.java:32-47` |
| RT-04 | 后端服务 | MySQL | reads / writes | JDBC，MyBatis-Plus | high | `xiaoyu-server/src/main/resources/application-dev.yml:7-21`；`xiaoyu-modules/xiaoyu-content/src/main/java/com/xiao/yu/content/entity/Article.java:18` |
| RT-05 | 后端服务 | Redis | reads / writes | Lettuce；Sa-Token 会话、限流、计数、缓存 | high | `application-dev.yml:36-49`；`RateLimitAspect.java:48-71,123-141`；`ViewCountSyncTask.java:44-122` |
| RT-06 | 后端服务 | 本地上传目录 | reads / writes | File I/O | high | `FileUploadConfig.java:21-41` |
| RT-07 | 后端服务 | 对象存储 | reads / writes | HTTPS SDK，按 DB 配置动态选择 | high | `FileStorageFactory.java:33-65`；`application.yml:31-48` |
| RT-08 | 后端服务 | SMTP | calls | SMTP | high | `EmailVerificationServiceImpl.java:36-75`；`DynamicMailConfig.java:33-50` |
| RT-09 | 后端服务 | QQ / 微信 / 公众号平台 | calls | HTTPS OAuth | high | `OAuthController.java:57-138`；三个 Strategy 的 URL 常量 |
| RT-10 | `xiaoyu-message` | `xiaoyu-chat` | calls | 进程内 Java 调用，创建通知 | high | `MessageServiceImpl.java:336`；`CommentServiceImpl.java:74` |
| RT-11 | `xiaoyu-content` | `xiaoyu-user` | publishes / subscribes | Spring `ApplicationEvent`，事务提交后异步处理 | high | `ArticleServiceImpl.java:185-187`；`LevelServiceImpl.java:30-69` |
| RT-12 | `xiaoyu-chat` | 用户浏览器 | websocket push | 进程内 WebSocket 推送 | high | `WebSocketNotificationPusher.java:35-51`；`WebSocketConfig.java:44-46` |
| RT-13 | `xiaoyu-admin` | `xiaoyu-content` / `xiaoyu-message` | calls | 进程内服务调用（审核） | high | `AdminContentAuditService.java:37-39,123-158` |
| RT-14 | `xiaoyu-system` | `xiaoyu-content` / `xiaoyu-user` | calls | 进程内服务调用（搜索/文件） | high | `SearchServiceImpl.java:23-34`；`FileController.java:34-38` |

## 6. 关键行为证据

### 6.1 文章发布与审核状态

- 前端发布弹窗构造 `status = 0`（草稿）或 `1`（发布），调用 `POST /api/article/publish`：`web-ui-user/src/components/modals/PublishArticleModal.vue:251-264`；`web-ui-user/src/api/content/article.ts:87-89`。
- 控制器按新建/编辑分别检查 `article:publish` / `article:edit` 权限：`ArticleController.java:33-43`。
- 服务端执行敏感词检查、HTML 清洗、等级配额检查，并在 `frontend.articleAudit=true` 且“新建 + 请求发布”时把状态改为 `0`：`ArticleServiceImpl.java:75-121`。
- 新文章写入后创建版本记录与标签关联；仅当保存路径中 `articleStatus == 1` 时发布 `UserActivityEvent`：`ArticleServiceImpl.java:162-187`。
- 管理端待审列表按 `status=0` 查询：`AdminContentAuditService.java:53-84`。
- 审核只允许把 `status=0` 改为 `1` 或 `2`：`AdminContentAuditService.java:123-142`。
- 文章列表只返回 `status=1`，登录作者额外可见自己的 `status=0`：`ArticleServiceImpl.java:269-276`。
- 文章详情接口未看到 `status` 校验：`ArticleServiceImpl.java:200-207`。

### 6.2 留言审核

- 留言创建时按 `frontend.messageAudit` 决定状态：开启则 `0` 待审核，否则 `1` 已通过：`MessageServiceImpl.java:255-279`。
- 审核拒绝时物理删除留言，通过时更新状态：`AdminContentAuditService.java:145-157`。

### 6.3 通知与实时推送

- 留言点赞后调用通知服务：`MessageServiceImpl.java:323-343`。
- 留言评论后调用通知服务：`CommentServiceImpl.java:74`。
- 通知通过 WebSocket 推送给在线用户；推送失败仅记录日志，通知本身已在数据库中：`WebSocketNotificationPusher.java:35-51`。
- WebSocket 握手使用 Sa-Token Token 校验，失败直接拒绝：`TokenHandshakeInterceptor.java:22-44`。

### 6.4 用户成长与等级

- 发布文章事件在事务提交后异步处理，增加经验并检查升级：`LevelServiceImpl.java:30-69`。
- 升级通知方法当前仅记录日志，没有实际通知发送证据：`LevelServiceImpl.java:72-78`。

### 6.5 浏览计数

- 文章/留言浏览先写 Redis 增量，`ViewCountSyncTask` 每 60 秒原子取出并同步到 MySQL：`ViewCountSyncTask.java:44-122`。
- 使用 Lua 脚本保证 GET + DEL 的原子性：`ViewCountSyncTask.java:128-154`。

### 6.6 文件存储

- 存储类型支持 local、阿里云 OSS、腾讯 COS、七牛；启动时优先读取数据库激活配置，失败则回退 `file.storage.type`：`FileStorageFactory.java:33-65`。
- 本地上传目录映射为 `/uploads/**` 静态资源，缓存 7 天：`FileUploadConfig.java:21-41`。
- 头像/文章图片上传前检查 `file:upload` 权限和等级权益：`FileController.java:40-95,122-126`。

### 6.7 认证与权限

- 登录成功后调用 `StpUtil.login`，返回用户、角色和权限列表：`AuthController.java:84-131,211-233`。
- 全局 Sa-Token 拦截器：除公开路径外要求登录；`/api/admin/**` 额外要求 `ROLE_ADMIN`：`SaTokenConfig.java:24-64`。
- 角色/权限由 `StpInterfaceImpl` 从数据库加载：`StpInterfaceImpl.java:23-37`。
- 注解式 `@RequirePermission` / `@RequireRole` 切面存在：`PermissionAspect.java:30-98`。
- 业务层还存在手动权限检查，例如文章发布/删除、文件上传：`ArticleController.java:33-43,164-172`；`FileController.java:122-126`。

### 6.8 OAuth 与邮箱验证码

- OAuth 回调不在 URL 暴露真实 Token，而是写 Redis 一次性临时码（60 秒），前端再换取 Token：`OAuthController.java:96-138`。
- 邮箱验证码保存在 Redis（5 分钟），发送前有 60 秒频控：`EmailVerificationServiceImpl.java:21-46`。

## 7. 数据模型摘要

| 业务域 | 代表表 | 证据 |
| --- | --- | --- |
| 身份与 RBAC | `sys_user`、`tb_role`、`tb_permission`、`tb_user_role`、`tb_role_permission`、`third_party_account`、`login_log` | `sql/xiaoyu-blog.sql:294-310,1191-1207,1293-1326,1619-1640,1695` |
| 博客内容 | `tb_article`、`tb_article_category`、`tb_tag`、`tb_article_tag`、`tb_article_comment`、`tb_article_like`、`tb_article_collection`、`tb_content_version`、`tb_personal_column`、`tb_column_article_rel`、`tb_album`、`tb_album_photo` | `sql/xiaoyu-blog.sql:418-533,795-807,1249-1262,1435` |
| 社区互动 | `tb_message`、`tb_message_like`、`tb_comment`、`tb_moment`、`tb_barrage`、`tb_friend_link_application`、`tb_notification` | `sql/xiaoyu-blog.sql:645-665,855-878,957-989,1101-1127,1146-1181` |
| 即时通讯与社交 | `tb_chat_session`、`tb_chat_message`、`tb_group`、`tb_group_member`、`tb_group_message_read`、`tb_friend`、`tb_friend_request` | `sql/xiaoyu-blog.sql:689-737,934-1058` |
| 成长与钱包 | `tb_check_in`、`tb_check_in_reward_config`、`tb_user_level`、`tb_user_level_log`、`tb_user_points`、`tb_points_log`、`tb_user_wallet`、`tb_wallet_transaction` | `sql/xiaoyu-blog.sql:747-790,1272-1283,1542-1601,1640-1694` |
| 系统配置 | `sys_config`、`sys_dict`、`sys_storage_config`、`tb_hot_ranking`、`tb_system_icon`、`tb_announcement` | `sql/xiaoyu-blog.sql:33-293,393-417,1079-1100,1374` |

## 8. 假设

1. 访客与注册用户共用 `sys_user`，管理员通过 `ROLE_ADMIN` 区分：`sql/xiaoyu-blog.sql:294-310,1310-1311`；`StpInterfaceImpl.java:30-37`。
2. 两个 SPA 在生产环境独立部署，但仓库只提供 Vite 开发服务器配置，生产 Web 服务器/域名路由未知。
3. 后端只有一个 Spring Boot 进程；没有消息队列、独立搜索服务或微服务调用证据。
4. 对象存储作为外部系统处理；本地 `uploads/` 是对象存储未启用时或开发环境的替代存储。
5. `system`、`admin` 是同一进程内的 Maven 模块，不是独立服务。
6. Redis 在开发配置中为单实例 `localhost:6379`；生产拓扑未知。

## 9. 未知项与验证任务

| ID | 未知项 | 影响 | 验证方式 |
| --- | --- | --- | --- |
| UNK-01 | 生产部署拓扑、反向代理、TLS、CI/CD | 容器视图只能描述逻辑容器，不能确认生产运行形态 | 查找部署仓库、Nginx/网关配置、流水线配置或服务器清单 |
| UNK-02 | 文章详情对 `status=0/2` 的可见性是否符合预期 | 待审核/已拒绝文章可能通过 ID 被读取 | 用不同角色实测 `GET /api/article/{id}`；检查产品规则 |
| UNK-03 | 审核通过后是否应补发文章发布经验事件 | 当前审核通过路径未见 `UserActivityEvent` | 确认产品规则；检查是否存在其他补偿任务 |
| UNK-04 | `@RequirePermission` 的实际覆盖范围 | 注解切面存在，但控制器中未观察到使用；权限可能主要依赖手写检查与角色拦截 | 统计所有写操作入口的服务端权限检查；补充接口级测试 |
| UNK-05 | `tb_role.data_scope` 是否被强制执行 | 角色表有数据范围字段，但本次未找到对应过滤逻辑 | 搜索 `data_scope` / `DataScope` 的运行时使用；做越权测试 |
| UNK-06 | 外部媒体源真实地址与访问策略 | 媒体代理的远程转发目标不可见 | 检查生产 `sys_config` 中的视频配置与网络策略 |
| UNK-07 | 59 张表中哪些是活跃业务表 | 可能存在未使用或历史表 | 检查 Mapper 使用情况、生产数据量与迁移历史 |
| UNK-08 | Redis 持久化、集群与容量策略 | 影响会话、计数与限流可靠性 | 查看生产 Redis 配置与监控 |
| UNK-09 | 业务级自动化验证覆盖 | 仅发现 4 个通用工具单元测试，未发现集成/E2E 测试 | 检查 CI 测试报告；补充关键链路集成测试 |
| UNK-10 | AI/Agent 指令覆盖 | 仓库未发现 `AGENTS.md`、`CLAUDE.md`、Copilot 指令；README 偏产品介绍与启动说明 | 若需要 Agent 协作，补充业务规则、权限边界与回归路径说明 |

## 10. 范围外

本文件不包含技术债评级、风险登记、修复建议、部署方案或目标架构；这些问题应分别交给 `risk-quality-reviewer`、`deployment-topology-analyzer` 或 `evolution-planner`。
