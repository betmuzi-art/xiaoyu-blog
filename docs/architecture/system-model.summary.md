# 小羽博客系统架构摘要（当前状态）

- 目标系统：`xiaoyu-blog-plus`
- 视图层级：L1 系统上下文、L2 容器、L3 模块依赖、关键业务链路
- 场景技能：`system-modeler`
- 图形基础：`c4model`（Structurizr DSL）、`graphviz`（DOT）
- 生成日期：2026-10-20
- 证据底稿：`system-model.evidence.md`

## 一句话架构

小羽博客是一个 **前后端分离的模块化单体**：两个 Vue 3 SPA（用户端、管理端）调用同一个 Spring Boot 3 后端进程；后端按业务域拆成 10 个 Maven 模块（含启动模块），统一使用 MySQL 持久化、Redis 承担会话/限流/计数/缓存，并通过 WebSocket 提供即时通讯与通知。

## 系统边界

系统内部：

- 用户端 SPA：`web-ui-user`，Vue 3 + Vite + Pinia + Element Plus，开发端口默认 5173（Vite 默认；README 说明）。
- 管理端 SPA：`web-ui-admin`，Vue 3 + Vite + Element Plus，开发端口 3001。
- 后端服务：`xiaoyu-server` 启动，聚合所有模块，默认端口 8080。
- MySQL 8.0：业务数据、RBAC、配置与状态。
- Redis：Sa-Token 会话、分布式限流、浏览计数、未读缓存、OAuth 临时码、邮件验证码。
- 本地上传目录：`uploads/`，对象存储未启用时的文件落盘位置。

系统外部：

- QQ OAuth、微信开放平台、微信公众号平台。
- SMTP 邮件服务。
- 阿里云 OSS / 腾讯 COS / 七牛（运行时按数据库配置选择）。
- 外部媒体源（inferred，仅在媒体代理配置为远程 URL 时出现）。

## 容器与运行时关系

1. 两个 SPA 都通过 `/api` 访问后端；用户端额外建立 `/ws/connect` WebSocket。
2. 后端是单一 Spring Boot 进程，模块之间是进程内调用或 Spring 事件，不是网络调用。
3. 后端通过 JDBC 读写 MySQL，通过 Redis 协议读写缓存/会话/计数。
4. 文件按配置写入本地 `uploads/` 或对象存储；本地上传通过 `/uploads/**` 直接暴露。
5. 登录、第三方登录、邮箱验证码、内容审核、通知推送都在同一后端进程内完成。

## 模块依赖要点

- 基础层：`xiaoyu-common` ← `xiaoyu-framework`。
- 业务域：`xiaoyu-user` 是最底层业务模块；`content`、`social` 依赖 `user`；`chat` 依赖 `user` + `social`；`message` 依赖 `content` + `chat`。
- 平台层：`xiaoyu-system` 依赖全部业务域模块，承载配置、字典、文件、搜索、缓存、管理端聊天等横切能力。
- 编排层：`xiaoyu-admin` 依赖 `system` 与各业务域，承载管理端控制器与服务编排。
- 打包层：`xiaoyu-server` 依赖并打包全部模块；没有独立部署的后端服务边界。

这意味着修改底层模块（尤其 `user`、`content`）会影响较宽的上层模块集合；模块依赖图见 `system-modules.dot`。

## 数据与状态要点

- MySQL 脚本包含 59 张表，覆盖身份/RBAC、文章与专栏、留言/评论/说说/弹幕、聊天/群组/通知、等级/签到/钱包、系统配置。
- 文章 `status` 语义受配置影响：`0` 可表示草稿或待审核，`1` 已发布，`2` 下架/拒绝。
- 留言 `status`：`0` 待审核、`1` 已通过；审核拒绝时物理删除。
- 文章评论 `status`：`0` 待审核、`1` 已通过。
- 聊天消息使用 `is_read`、`is_deleted`、`is_recalled` 标志，而不是独立状态机字段。
- Redis 中的浏览量增量由 `ViewCountSyncTask` 每 60 秒批量回写 MySQL。

## 关键业务链路

`article-publish-audit.dot` 描述文章发布与审核：

1. 用户端发布弹窗提交 `status=0/1`。
2. 服务端做敏感词检查、HTML 清洗、等级配额检查。
3. 若 `frontend.articleAudit=true` 且为新发布，状态改写为 `0` 待审核。
4. 管理端按 `status=0` 查询并审核为 `1` 或 `2`。
5. 文章列表只公开 `status=1`；详情接口未观察到状态过滤（列为待确认）。
6. 仅保存路径中 `status=1` 时发布经验事件；审核通过路径未观察到该事件（列为待确认）。

## 证据强度

- 高置信度：模块划分与 Maven 依赖、API 路由、认证拦截、SQL Schema、前端路由与请求封装、WebSocket 端点、存储选择逻辑。
- 中置信度：模块之间的进程内协作关系（由 import/调用点确认，但未做运行时追踪）。
- 低置信度 / 未知：生产部署拓扑、外部媒体源、数据范围（`data_scope`）强制逻辑、全部表的生产使用情况、业务级自动化测试覆盖。

## 建议阅读顺序

1. `system-context.dsl`：先看参与者、系统边界与外部依赖。
2. `system-model.dsl`：再看容器、技术选型与主要数据流。
3. `system-modules.dot`：理解后端模块依赖与修改影响面。
4. `article-publish-audit.dot`：用一条真实业务链路理解内容、审核、成长与计数如何协作。
5. `system-model.evidence.md`：核对每个节点/关系的代码与配置证据。
6. `architecture-understanding.md`：从业务能力、数据所有权与权限边界角度理解系统。

## 如何查看

- `.dsl`：用 Qoder 的 Structurizr DSL 格式查看器打开；也可用于兼容 Structurizr 的工具。
- `.dot`：用 Qoder 的 DOT 格式查看器打开；需要静态图片时可执行 `dot -Tsvg system-modules.dot -o system-modules.svg`。
- 本摘要与证据索引是模型说明，不替代源文件。

## 维护说明

- 修改模块依赖、容器、外部系统或关键链路时，先更新 `system-model.evidence.md`，再同步 DSL/DOT。
- 未知项验证后，应降低对应条目的不确定性并更新摘要，而不是只在图上改线。
- 本模型只描述当前状态；目标架构、迁移路线与风险评估不在本次范围。
