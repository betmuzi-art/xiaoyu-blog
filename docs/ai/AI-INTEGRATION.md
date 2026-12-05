# AI 能力接入设计

> 状态：实施中
> 目标：为 xiaoyu-blog-plus 接入 AI 能力，覆盖内容生产、站内问答、内容审核、聊天陪伴四类场景。

## 1. 总体设计

### 1.1 模块划分

新增 Maven 模块 `xiaoyu-modules/xiaoyu-ai`，依赖 `xiaoyu-framework`（拿到 `SysConfigService`、`RedisUtil`、Jackson）。
其余业务模块（content / message / chat / admin）按需依赖 `xiaoyu-ai`。

```
xiaoyu-common      错误码、Result、限流注解
xiaoyu-framework   基础设施
xiaoyu-ai          ★ 新增：模型客户端 + 五项 AI 能力 + 配置
xiaoyu-content     文章摘要/关键词/标签、写作助手
xiaoyu-message     评论/留言 AI 预审
xiaoyu-chat        AI 聊天伴侣
xiaoyu-system      向量检索所需的文章读取
xiaoyu-admin       管理端 AI 配置与运营接口
```

### 1.2 协议与供应商

统一走 **OpenAI 兼容协议** `POST {baseUrl}/chat/completions`。
默认供应商 DeepSeek，切换供应商只需改 `baseUrl` + `model`，不换代码。

- 默认 baseUrl：`https://api.deepseek.com/v1`
- 默认 model：`deepseek-chat`
- 鉴权：`Authorization: Bearer {apiKey}`

向量化同样走 OpenAI 兼容 `POST {baseUrl}/embeddings`；未配置 embedding 时，RAG 自动降级为关键词检索（保证功能可用）。

### 1.3 配置存储

复用现有 `sys_config` 表，新增 `ai` 分组。管理端通过既有的
`GET/POST /api/admin/sys-config/{group}` 读写，无需新表。

| key | 默认值 | 说明 |
| --- | --- | --- |
| `enabled` | `false` | AI 功能总开关 |
| `provider` | `deepseek` | 供应商标识（仅展示用） |
| `baseUrl` | `https://api.deepseek.com/v1` | OpenAI 兼容端点 |
| `apiKey` | 空 | 密钥，读取时脱敏 |
| `model` | `deepseek-chat` | 对话模型 |
| `embeddingModel` | 空 | 向量模型，留空则 RAG 降级 |
| `temperature` | `0.7` | 采样温度 |
| `maxTokens` | `1024` | 单次输出上限 |
| `timeoutSeconds` | `60` | 请求超时 |
| `summaryEnabled` | `true` | 摘要/关键词/标签生成开关 |
| `writingAssistEnabled` | `true` | 写作助手开关 |
| `ragEnabled` | `true` | 站内问答开关 |
| `auditEnabled` | `false` | 内容 AI 预审开关 |
| `auditMode` | `advisory` | `advisory` 仅提示 / `strict` 命中即拦截 |
| `chatCompanionEnabled` | `false` | 聊天伴侣开关 |
| `chatCompanionName` | `小羽` | 机器人昵称 |
| `chatCompanionPrompt` | （内置） | 机器人系统提示词 |
| `ragTopK` | `5` | 检索片段数 |
| `dailyQuotaPerUser` | `100` | 每用户每日调用上限 |

密钥安全：`GET` 返回时 `apiKey` 脱敏为 `sk-****abcd`；保存时若收到脱敏值则保留原值。

## 2. 后端接口契约

所有接口统一返回 `Result<T>`，`code=200` 为成功。

### 2.1 内容生产（管理端 / 投稿端共用）

`POST /api/ai/content/generate`
生成文章摘要、关键词、标签。

请求：
```json
{ "title": "文章标题", "content": "Markdown 正文", "wantTags": true, "wantKeywords": true }
```
响应 `data`：
```json
{
  "summary": "150 字以内摘要",
  "keywords": ["关键词1", "关键词2"],
  "tags": ["标签1", "标签2"],
  "model": "deepseek-chat",
  "elapsedMs": 1830
}
```

`POST /api/ai/content/assist`
写作助手：续写 / 润色 / 改标题 / 缩写 / 扩写。

请求：
```json
{ "action": "polish", "title": "标题", "content": "正文片段", "instruction": "可选补充要求" }
```
`action` 取值：`continue`（续写）、`polish`（润色）、`rewrite_title`（改标题）、`shorten`（缩写）、`expand`（扩写）、`custom`（自定义指令）。

响应 `data`：
```json
{ "action": "polish", "result": "处理后的文本", "model": "deepseek-chat", "elapsedMs": 1200 }
```

### 2.2 站内 RAG 问答（用户端）

`POST /api/ai/rag/ask`
基于站内已发布文章的问答。

请求：
```json
{ "question": "如何配置阿里云 OSS？", "topK": 5 }
```
响应 `data`：
```json
{
  "answer": "回答正文（Markdown）",
  "references": [
    { "articleId": 12, "title": "存储配置说明", "snippet": "命中片段", "score": 0.82 }
  ],
  "mode": "vector",
  "model": "deepseek-chat",
  "elapsedMs": 2600
}
```
`mode` 取值：`vector`（向量检索）、`keyword`（关键词降级）。

### 2.3 内容 AI 预审（后台审核链路）

`POST /api/ai/audit/check`
对单条文本做合规初筛。管理端审核页展示建议，不强制拦截。

请求：
```json
{ "content": "待审文本", "scene": "comment" }
```
`scene` 取值：`comment`（评论）、`message`（留言）、`article`（文章）。

响应 `data`：
```json
{
  "risky": true,
  "level": "high",
  "categories": ["辱骂攻击"],
  "reason": "命中原因说明",
  "suggestion": "reject",
  "model": "deepseek-chat",
  "elapsedMs": 900
}
```
`level` 取值：`none` / `low` / `medium` / `high`；`suggestion` 取值：`pass` / `review` / `reject`。

### 2.4 聊天伴侣（用户端）

`GET /api/ai/companion/profile`
返回机器人资料，供前端置顶展示。

```json
{ "enabled": true, "name": "小羽", "avatarUrl": "", "description": "站内 AI 助手" }
```

`POST /api/ai/companion/chat`
发送消息给机器人（同步返回，便于前端先跑通；WebSocket 推送作为增强）。

请求：
```json
{ "message": "你好", "conversationId": "可选，缺省按用户维度" }
```
响应：
```json
{ "reply": "机器人回复", "conversationId": "u7", "model": "deepseek-chat", "elapsedMs": 1500 }
```

### 2.5 管理端运营接口

`GET /api/admin/ai/status`
返回当前 AI 配置状态与连通性。

```json
{
  "enabled": true,
  "configured": true,
  "provider": "deepseek",
  "model": "deepseek-chat",
  "embeddingEnabled": false,
  "features": { "summary": true, "writingAssist": true, "rag": true, "audit": false, "companion": false },
  "todayCalls": 42,
  "healthy": true,
  "message": "连接正常"
}
```

`POST /api/admin/ai/test`
测试连通性，直接发起一次极短对话，返回耗时与模型回显。

## 3. 前端接入点

### 3.1 管理端（web-ui-admin）

- 新增路由 `/settings/ai` → `views/settings/AiSettings.vue`，侧边栏「系统设置」下新增「AI 配置」。
- 页面包含：总开关、供应商参数（baseUrl / apiKey / model / temperature / maxTokens）、五项能力开关、连通性测试按钮、今日调用量。
- `views/audit/ContentAudit.vue` 与 `views/comment/CommentAudit.vue` 列表行内增加「AI 预审」按钮，点击调用 `/api/ai/audit/check` 并弹出建议结果。

### 3.2 用户端（web-ui-user）

- `components/modals/PublishArticleModal.vue` 增加「AI 摘要/标签」按钮，回填 `summary` 与 `tags`；增加「AI 写作助手」抽屉，对编辑器内容做续写/润色。
- 新增 `components/ai/AiAskPanel.vue` 悬浮问答入口，调用 `/api/ai/rag/ask`，展示回答与引用文章。
- 聊天页 `views/chat/Chat.vue` 侧边栏顶部展示「AI 助手」会话项（数据来自 `/api/ai/companion/profile`），点击后走 `/api/ai/companion/chat`。

## 4. 降级与容错

- `ai.enabled=false` 或未配置 `apiKey`：所有 AI 接口返回明确的业务错误提示，前端隐藏入口。
- 模型超时/5xx：返回业务错误，不阻塞主业务链路（评论发布、文章发布不因 AI 失败而失败）。
- 预审默认 `advisory` 模式：只提示，不影响既有敏感词硬拦截。
- 未配置 embedding 模型：RAG 自动降级为关键词检索，`mode=keyword`。
- 每日配额：超过 `dailyQuotaPerUser` 时返回配额错误，避免费用失控。

## 5. 数据库

不新增业务表。仅：

1. `sys_config` 新增 `ai` 分组配置项（由初始化器幂等写入）。
2. RAG 向量缓存写入 Redis（`ai:embed:chunk:{articleId}:{index}:{hash}`），不落库。
3. AI 调用计量写入 Redis 计数器（`ai:quota:{userId}:{yyyyMMdd}`）。
4. AI 聊天伴侣的历史上下文写入 Redis（`ai:companion:history:{userId}`），保留最近 10 轮。

## 6. 部署与启用步骤

### 6.1 首次启用

1. 启动后端（首次启动会自动向 `sys_config` 补齐 `ai` 分组 19 项配置）。
2. 进入管理端「系统设置 → AI 配置」。
3. 填写 `apiKey`，按需调整 `baseUrl` 与 `model`（默认 DeepSeek）。
4. 点「测试连通性」确认可用。
5. 打开「AI 功能总开关」，再按需打开各能力开关。
6. 保存。

### 6.2 切换到其他 OpenAI 兼容供应商

只改两处，无需改代码：

- `baseUrl`：如通义 `https://dashscope.aliyuncs.com/compatible-mode/v1`、Kimi `https://api.moonshot.cn/v1`
- `model`：对应模型名

### 6.3 启用向量检索（可选）

默认 `embeddingModel` 为空，RAG 走关键词检索（`mode=keyword`），功能可用但语义召回较弱。
填写支持 `/embeddings` 的模型名后将自动切换为向量检索（`mode=vector`）。
若供应商不提供 embedding 接口，保持留空即可。

## 7. 实施中修复的既有缺陷

接入过程暴露并修复了一个框架级缺陷，单独记录以便排查：

**`@RateLimit` 限流注解此前从未真正生效**

- 现象：`RedisUtil.executeLuaScript` 使用 `RedisTemplate<String,Object>`，其 value 序列化器为 Jackson，会把 Lua 的 `ARGV` 参数 `60` 序列化成带引号的 `"60"`，导致脚本内 `EXPIRE key "60"` 报 `ERR value is not an integer or out of range`。
- 后果：`incrementAndGet` 捕获异常后按 fail-open 返回 0，限流静默失效——注解存在但从不拦截。
- 修复：`RedisUtil` 注入 `StringRedisTemplate` 并仅用于 Lua 脚本执行，保证参数以原始字符串传递。
- 附带影响：修复前产生的限流 key 因 `EXPIRE` 失败而没有 TTL，会永久累积。若曾运行过调用限流接口的版本，建议清理一次：
  `redis-cli --scan --pattern 'rate_limit:*' | xargs -r redis-cli del`

修复后已实测：60 秒窗口内超过 `maxRequests` 会正确返回 `SYS_006 请求过于频繁`，且 key 的 `TTL` 正确为 60。

## 8. 验证结论

| 验证项 | 方式 | 结果 |
| --- | --- | --- |
| 后端全量构建 | `mvn clean install` | 通过 |
| Spring 装配 | 实际启动应用 | 通过，`ai` 分组 19 项自动入库 |
| 五项能力接口 | mock 模型服务实测 | 全部返回 200 且结构正确 |
| RAG 双模式 | 配置 embedding 前后对比 | `mode=vector` / `mode=keyword` 均正常 |
| 密钥脱敏 | GET `/api/admin/sys-config/ai` | 返回 `sk-****abcd` |
| 密钥保留 | 回传掩码后查库 | 真实 key 未被覆盖 |
| 每日配额 | 调小配额后连续调用 | 超限返回 `AI_005` |
| 接口限流 | 窗口内连续调用 | 超限返回 `SYS_006`，TTL 正确 |
| 多轮会话 | 同一 `conversationId` 连续对话 | 上下文正确累积 |
| 管理端类型检查 | `vue-tsc --noEmit` | 0 错误 |
| 用户端类型检查 | `vue-tsc --noEmit` | 仅 1 个改动前已存在的错误，非本次引入 |
| 前端构建 | `vite build` 两端 | 均通过 |
