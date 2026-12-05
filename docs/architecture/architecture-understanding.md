# 小羽博客业务架构理解

- 项目：`xiaoyu-blog-plus`
- 视角：业务能力、参与者、数据所有权、生命周期与端到端链路
- 场景技能：`system-modeler`（Business Application Fitness 视角）
- 日期：2026-10-20

## 1. 产品定位

README 将系统描述为“基于 Spring Boot 3 与 Vue 3 的前后端分离博客社区系统”，能力覆盖博客内容、留言互动、说说、弹幕墙、相册、即时通讯、后台管理与权限控制（`README.md:20-41`）。从代码表面看，它不是单一博客，而是 **内容社区 + 即时通讯 + 用户成长** 的组合：

- 内容侧：文章、分类、标签、个人专栏、版本历史、相册。
- 社区侧：留言板、留言评论、文章评论、说说、弹幕、友链申请、通知。
- 社交侧：好友、好友请求、群组、私聊、群聊。
- 成长侧：经验/等级、签到、成就表、积分表、多币种钱包与交易记录。
- 管理侧：用户、角色、权限、字典、配置、审核、存储、登录日志、缓存。

## 2. 业务能力地图

| 能力域 | 主要能力 | 关键入口 | 证据 |
| --- | --- | --- | --- |
| 身份与访问 | 注册、密码登录、图形验证码、邮箱验证码登录、QQ/微信/公众号登录、Token 刷新、账号绑定 | `/api/auth/**`、`/api/auth/oauth/**` | `AuthController.java:31-195`；`OAuthController.java:35-161`；`EmailVerificationServiceImpl.java:36-87` |
| 博客内容 | 文章草稿/发布、分类、标签、专栏、文章评论、点赞、收藏、版本历史、相册 | `/api/article/**`、`/api/column/**`、`/api/albums/**`、`/api/version-history/**` | `ArticleController.java:23-53`；`ArticleServiceImpl.java:75-190`；`README.md:31-42` |
| 社区互动 | 留言、留言评论、说说、弹幕、留言点赞、友链申请、通知 | `/api/messages/**`、`/api/comments/**`、`/api/moments/**`、`/api/barrages/**` | `MessageController.java`、`CommentController.java`、`MomentController.java`、`BarrageController.java`；`sql/xiaoyu-blog.sql:1101-1181` |
| 即时通讯 | 私聊、群聊、会话列表、未读数、撤回、已读回执、WebSocket 实时消息与通知 | `/api/chat/**`、`/api/group/**`、`/api/notifications/**`、`/ws/connect` | `ChatController.java:29`；`WebSocketConfig.java:32-47`；`TokenHandshakeInterceptor.java:22-44` |
| 社交关系 | 好友列表、好友请求、群组与成员关系 | `/api/friend/**`、`/api/group/**` | `FriendController.java:22`；`sql/xiaoyu-blog.sql:934-1058` |
| 用户成长 | 经验、等级、签到、连续签到奖励、成就、积分 | `/api/user-level/**`、`/api/check-in/**` | `UserLevelController.java:19`；`CheckInController.java:16`；`LevelServiceImpl.java:30-69` |
| 钱包 | 余额查询、交易记录、多币种 | `/api/wallet/**` | `WalletController.java:20-59`；`sql/xiaoyu-blog.sql:1640-1694` |
| 文件与媒体 | 头像/文章图片上传、本地/OSS/COS/七牛存储切换、签名媒体播放地址 | `/api/files/**`、`/api/auth/media/**` | `FileController.java:28-106`；`FileStorageFactory.java:33-65`；`PublicMediaProxyService.java:86-106` |
| 系统与运营 | 用户/角色/权限、字典、站点配置、登录日志、缓存管理、内容审核、存储配置、仪表盘 | `/api/admin/**`、`/api/admin/storage/**`、`/api/admin/cache/**` | 管理端控制器清单；`web-ui-admin/src/router/index.ts:24-168` |
| 搜索 | 文章标题/摘要关键词搜索，返回高亮结果 | `/api/search/article` | `SearchServiceImpl.java:27-53` |

## 3. 参与者、权限与边界

### 3.1 参与者

- 访客：可访问公开文章、分类、标签、留言列表、说说与弹幕等只读接口（`SaTokenConfig.java:27-58`）。
- 注册用户：可发布文章/留言/说说、评论、点赞、聊天、签到、上传文件等。
- 管理员：访问 `/api/admin/**`，进行用户、角色、审核、存储与系统配置管理。

注册用户与管理员共用 `sys_user` 表，访客无需账号；管理员不是独立账号体系，而是通过角色区分（`sql/xiaoyu-blog.sql:294-310,1310-1311`；`StpInterfaceImpl.java:30-37`）。

### 3.2 权限模型

- 角色与权限：`tb_role`、`tb_permission`、`tb_user_role`、`tb_role_permission`。
- 权限代码示例：`article:publish`、`message:create`、`chat:send`、`file:upload`、`audit:article:pass`（`sql/xiaoyu-blog.sql:1191-1243`）。
- 后端强制边界：
  - 全局登录校验（公开路径除外）。
  - `/api/admin/**` 强制 `ROLE_ADMIN`。
  - 业务方法内的手动权限检查：文章发布/编辑/删除、文件上传等。
- 管理端前端按角色与权限码控制菜单/路由可见性（`web-ui-admin/src/router/index.ts:181-239`）。

需要区分“界面可见性”和“服务端强制”。本次证据显示：`@RequirePermission` / `@RequireRole` 切面已实现（`PermissionAspect.java:30-98`），但在控制器中未观察到注解使用；权限强制主要依赖 Sa-Token 路径规则加业务方法内的手动检查。具体接口的覆盖完整性仍待验证。

### 3.3 租户与数据范围

- 未发现多租户、组织或工作空间概念。
- `tb_role` 存在 `data_scope` 字段（`sql/xiaoyu-blog.sql:1300`），但本次未找到对应的运行时过滤实现；不能据此确认“数据范围”已经生效。
- 个人数据主要通过 `user_id` / `author_id` 归属，例如文章、留言、评论、聊天消息、钱包。

## 4. 数据所有权与生命周期

### 4.1 数据所有权

| 数据 | 所有者 / 存储 | 说明 |
| --- | --- | --- |
| 用户、角色、权限、第三方绑定、登录日志 | MySQL | `sys_user`、`tb_role`、`tb_permission`、`third_party_account`、`login_log` |
| 文章、分类、标签、专栏、版本、相册 | MySQL | `tb_article`、`tb_content_version`、`tb_personal_column`、`tb_album` 等 |
| 留言、评论、说说、弹幕、通知 | MySQL | `tb_message`、`tb_comment`、`tb_moment`、`tb_barrage`、`tb_notification` |
| 会话、消息、群组、好友 | MySQL | `tb_chat_session`、`tb_chat_message`、`tb_group*`、`tb_friend*` |
| 等级、签到、钱包 | MySQL | `tb_user_level*`、`tb_check_in*`、`tb_user_wallet`、`tb_wallet_transaction` |
| 会话与令牌 | Redis | Sa-Token + `sa-token-redis-jackson`（`xiaoyu-modules/xiaoyu-user/pom.xml:31`） |
| 浏览计数增量 | Redis → MySQL | `article:views:*`、`message:views:*`，定时回写 |
| 未读缓存 | Redis → MySQL | 定时同步未读数量（`UnreadSyncTask.java:19-37`） |
| 上传文件 | 本地 `uploads/` 或对象存储 | 由 `FileStorageFactory` 按配置选择 |

### 4.2 生命周期状态

- 文章：`0` 草稿/待审核、`1` 已发布、`2` 下架/拒绝。语义取决于 `frontend.articleAudit` 配置与操作路径。
- 留言：`0` 待审核、`1` 已通过；拒绝时物理删除。
- 文章评论：`0` 待审核、`1` 已通过；另有 `is_deleted` 软删除标志。
- 说说：`0` 隐藏、`1` 显示。
- 聊天消息：`is_read`、`is_deleted`、`is_recalled` 三个标志。
- 通知：`is_read`。
- 钱包：余额表 + 交易记录表；用户端钱包控制器只暴露余额与交易记录查询，未观察到充值/支付网关集成。

## 5. 端到端链路：文章发布与审核

这是本次证据最完整的一条业务路径，详细图见 `article-publish-audit.dot`。

### 5.1 已确认路径

1. 注册用户在用户端打开发布弹窗，提交 `status=0`（草稿）或 `1`（发布）。
   - 证据：`PublishArticleModal.vue:251-264`；`article.ts:87-89`。
2. 后端按新建/编辑检查 `article:publish` / `article:edit` 权限。
   - 证据：`ArticleController.java:33-43`。
3. 服务端执行敏感词检查、HTML 清洗、等级配额与封面上传权限检查。
   - 证据：`ArticleServiceImpl.java:76-121`。
4. 若 `frontend.articleAudit=true` 且为“新建 + 发布”，状态改写为 `0` 待审核；否则保留请求状态。
   - 证据：`ArticleServiceImpl.java:117-121`。
5. 写入文章后创建初始版本与标签关联；仅当保存路径中 `status=1` 时发布用户活跃事件。
   - 证据：`ArticleServiceImpl.java:162-187`。
6. 管理员在管理端查询待审列表（`status=0`），并通过审核接口改为 `1` 或 `2`。
   - 证据：`AdminContentAuditService.java:53-84,123-142`；`web-ui-admin/src/api/settings.ts:103-114`。
7. 文章列表只返回已发布文章；登录作者额外可见自己的 `status=0` 文章。
   - 证据：`ArticleServiceImpl.java:269-276`。

### 5.2 待确认点

- 文章详情接口未校验 `status`（`ArticleServiceImpl.java:200-207`）。待审核或已拒绝文章是否能被任意人通过 ID 读取，需要结合产品预期与实测确认。
- 审核通过路径只更新文章状态，未观察到 `UserActivityEvent` 发布（`AdminContentAuditService.java:140-141`）。因此“审核开启时发布文章是否获得经验”需要产品与实现共同确认。
- 前端编辑器入口位于 `PublishArticleModal.vue`；本次未逐一核对所有入口（首页、个人中心、文章详情等）的权限前置条件。

## 6. 社区与即时通讯链路

- 留言创建时按 `frontend.messageAudit` 决定是否进入待审核；审核拒绝采用物理删除。
- 留言点赞会创建通知；留言评论也会创建通知（`MessageServiceImpl.java:323-343`；`CommentServiceImpl.java:74`）。
- 通知落库后，由 WebSocket 通知推送器尝试实时推送给在线用户；失败不影响主流程（`WebSocketNotificationPusher.java:35-51`）。
- 聊天 WebSocket 在握手阶段用 Sa-Token 校验 Token，未通过直接拒绝连接（`TokenHandshakeInterceptor.java:22-44`）。
- 未发现消息队列或外部推送服务；实时能力完全依赖进程内 WebSocket 会话管理。

## 7. 业务应用适配性观察

这一节不是风险评级，而是说明当前仓库对“业务规则可验证性”和“Agent 协作”的证据覆盖。

- 产品概览：README 覆盖功能列表、技术栈、目录结构、启动方式，但没有系统化的业务规则、角色权限矩阵或关键业务不变量说明。
- Agent 指令：仓库未发现 `AGENTS.md`、`CLAUDE.md` 或 Copilot 指令文件。
- 自动化验证：仅发现 `xiaoyu-common` 下 4 个工具类单元测试（HTML 清洗、HTML 工具、URL 安全、敏感词）；未发现业务集成测试或端到端测试。
- 数据与状态：Schema 与实体较完整，状态字段可定位；但部分状态语义依赖配置（文章审核、留言审核），仅看表结构无法判断运行时语义。
- 端到端路径：文章发布/审核链路有较完整证据；聊天、钱包、签到、等级等链路的“触发到落库”行为尚未逐一验证。

## 8. 未知项

与 `system-model.evidence.md` 第 9 节一致，优先验证：

1. 生产部署拓扑与反向代理/TLS/CI。
2. 文章详情对 `status=0/2` 的可见性。
3. 审核通过后是否应补发经验事件。
4. 服务端权限检查对全部写接口的覆盖程度。
5. `tb_role.data_scope` 是否真正参与查询过滤。
6. 59 张表中哪些是活跃业务表。
7. 业务级集成/E2E 测试与 Agent 指令的补充需求。

## 9. 证据边界

- 本报告只使用仓库内的代码、配置、SQL、前端路由/API 与 README。
- 没有运行时日志、链路追踪、生产数据库或线上配置，因此“运行时实际行为”与“代码可见行为”之间可能存在差异。
- 所有低置信度/未知项都已在图与证据索引中保留，不应被当作已确认架构。
