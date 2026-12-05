import { get, post } from '@/utils/request'

/**
 * AI 能力接口封装（管理端）
 *
 * 契约见 docs/ai/AI-INTEGRATION.md 第 2 章。
 * 注意：request 的 baseURL 已包含 /api，因此此处路径不带 /api 前缀。
 * AI 请求耗时较长（后端默认超时 60s），故单独放宽 axios 超时时间。
 */

// AI 接口通用超时时间（毫秒）
const AI_TIMEOUT = 90000

// ==================== 2.1 内容生产 ====================

/** 内容生成请求 */
export interface AiGenerateRequest {
  /** 文章标题 */
  title?: string
  /** Markdown 正文 */
  content: string
  /** 是否需要生成标签 */
  wantTags?: boolean
  /** 是否需要生成关键词 */
  wantKeywords?: boolean
}

/** 内容生成响应 */
export interface AiGenerateResponse {
  /** 150 字以内摘要 */
  summary: string
  /** SEO 关键词 */
  keywords?: string[]
  /** 推荐标签 */
  tags?: string[]
  /** 实际使用的模型 */
  model?: string
  /** 耗时（毫秒） */
  elapsedMs?: number
}

/** 写作助手动作类型 */
export type AiAssistAction = 'continue' | 'polish' | 'rewrite_title' | 'shorten' | 'expand' | 'custom'

/** 写作助手请求 */
export interface AiAssistRequest {
  action: AiAssistAction
  title?: string
  content?: string
  /** action=custom 时的自定义指令 */
  instruction?: string
}

/** 写作助手响应 */
export interface AiAssistResponse {
  action: AiAssistAction
  /** 处理后的文本 */
  result: string
  model?: string
  elapsedMs?: number
}

// ==================== 2.2 站内 RAG 问答 ====================

/** RAG 问答请求 */
export interface AiRagRequest {
  question: string
  topK?: number
}

/** RAG 引用文章 */
export interface AiRagReference {
  articleId: number
  title: string
  snippet: string
  score?: number
}

/** RAG 检索模式：vector 向量检索 / keyword 关键词降级 */
export type AiRagMode = 'vector' | 'keyword'

/** RAG 问答响应 */
export interface AiRagResponse {
  /** 回答正文（Markdown） */
  answer: string
  references?: AiRagReference[]
  mode?: AiRagMode
  model?: string
  elapsedMs?: number
}

// ==================== 2.3 内容 AI 预审 ====================

/** 预审场景 */
export type AiAuditScene = 'comment' | 'message' | 'article'

/** 预审请求 */
export interface AiAuditRequest {
  content: string
  scene: AiAuditScene
}

/** 风险等级 */
export type AiAuditLevel = 'none' | 'low' | 'medium' | 'high'

/** 处置建议 */
export type AiAuditSuggestion = 'pass' | 'review' | 'reject'

/** 预审响应 */
export interface AiAuditResponse {
  risky: boolean
  level: AiAuditLevel
  categories?: string[]
  reason?: string
  suggestion?: AiAuditSuggestion
  model?: string
  elapsedMs?: number
}

// ==================== 2.4 聊天伴侣 ====================

/** 聊天伴侣资料 */
export interface AiCompanionProfile {
  enabled: boolean
  name: string
  avatarUrl?: string
  description?: string
}

/** 聊天伴侣请求 */
export interface AiCompanionChatRequest {
  message: string
  /** 缺省按用户维度 */
  conversationId?: string
}

/** 聊天伴侣响应 */
export interface AiCompanionChatResponse {
  reply: string
  conversationId?: string
  model?: string
  elapsedMs?: number
}

// ==================== 2.5 管理端运营接口 ====================

/** AI 五项能力开关状态 */
export interface AiStatusFeatures {
  summary?: boolean
  writingAssist?: boolean
  rag?: boolean
  audit?: boolean
  companion?: boolean
}

/** AI 配置状态 */
export interface AiStatus {
  enabled: boolean
  configured: boolean
  provider?: string
  model?: string
  embeddingEnabled?: boolean
  features?: AiStatusFeatures
  todayCalls?: number
  healthy?: boolean
  message?: string
}

/** 连通性测试结果 */
export interface AiTestResponse {
  /** 是否成功 */
  success?: boolean
  /** 回显消息（模型回复或错误信息） */
  message?: string
  /** 实际使用的模型 */
  model?: string
  /** 耗时（毫秒） */
  elapsedMs?: number
}

// ==================== 接口方法 ====================

const aiConfig = { timeout: AI_TIMEOUT }

/** 生成文章摘要 / 关键词 / 标签 */
export function generateContent(data: AiGenerateRequest) {
  return post<AiGenerateResponse>('/ai/content/generate', data, aiConfig)
}

/** 写作助手：续写 / 润色 / 改标题 / 缩写 / 扩写 / 自定义 */
export function assistWriting(data: AiAssistRequest) {
  return post<AiAssistResponse>('/ai/content/assist', data, aiConfig)
}

/** 站内 RAG 问答 */
export function askRag(data: AiRagRequest) {
  return post<AiRagResponse>('/ai/rag/ask', data, aiConfig)
}

/** 内容 AI 预审（只读提示，不拦截） */
export function checkAiAudit(data: AiAuditRequest) {
  return post<AiAuditResponse>('/ai/audit/check', data, aiConfig)
}

/** 获取聊天伴侣资料 */
export function getCompanionProfile() {
  return get<AiCompanionProfile>('/ai/companion/profile', aiConfig)
}

/** 与聊天伴侣对话 */
export function chatWithCompanion(data: AiCompanionChatRequest) {
  return post<AiCompanionChatResponse>('/ai/companion/chat', data, aiConfig)
}

/** 获取 AI 配置状态与连通性 */
export function getAiStatus() {
  return get<AiStatus>('/admin/ai/status', aiConfig)
}

/** 测试 AI 连通性 */
export function testAi() {
  return post<AiTestResponse>('/admin/ai/test', undefined, aiConfig)
}
