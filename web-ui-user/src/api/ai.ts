import { get, post } from '@/utils/request';

/**
 * AI 能力接口封装（用户端）
 *
 * 契约见 docs/ai/AI-INTEGRATION.md 第 2 章。
 * 注意：request 的 baseURL 已包含 /api，因此此处路径不带 /api 前缀。
 * AI 请求耗时较长（后端默认超时 60s），故单独放宽 axios 超时时间。
 */

// AI 接口通用超时时间（毫秒）
const AI_TIMEOUT = 90000;

// ==================== 内容生产 ====================

/** 摘要 / 关键词 / 标签生成请求 */
export interface AiGenerateRequest {
  /** 文章标题 */
  title?: string;
  /** Markdown 正文 */
  content: string;
  /** 是否需要生成标签 */
  wantTags?: boolean;
  /** 是否需要生成关键词 */
  wantKeywords?: boolean;
}

/** 摘要 / 关键词 / 标签生成结果 */
export interface AiGenerateResponse {
  /** 150 字以内摘要 */
  summary: string;
  /** SEO 关键词 */
  keywords?: string[];
  /** 推荐标签 */
  tags?: string[];
  model?: string;
  elapsedMs?: number;
}

/** 写作助手动作类型 */
export type AiAssistAction =
  | 'continue'
  | 'polish'
  | 'rewrite_title'
  | 'shorten'
  | 'expand'
  | 'custom';

/** 写作助手请求 */
export interface AiAssistRequest {
  action: AiAssistAction;
  title?: string;
  content?: string;
  /** action=custom 时的自定义指令 */
  instruction?: string;
}

/** 写作助手结果 */
export interface AiAssistResponse {
  action: AiAssistAction;
  /** 处理后的文本 */
  result: string;
  model?: string;
  elapsedMs?: number;
}

// ==================== 站内 RAG 问答 ====================

/** RAG 问答请求 */
export interface AiRagRequest {
  question: string;
  topK?: number;
}

/** RAG 引用文章 */
export interface AiRagReference {
  articleId: number;
  title: string;
  snippet: string;
  score?: number;
}

/** 检索模式：vector 向量检索 / keyword 关键词降级 */
export type AiRagMode = 'vector' | 'keyword';

/** RAG 问答响应 */
export interface AiRagResponse {
  /** 回答正文（Markdown） */
  answer: string;
  references?: AiRagReference[];
  mode?: AiRagMode;
  model?: string;
  elapsedMs?: number;
}

// ==================== 聊天伴侣 ====================

/** 聊天伴侣资料 */
export interface AiCompanionProfile {
  enabled: boolean;
  name: string;
  avatarUrl?: string;
  description?: string;
}

/** 聊天伴侣请求 */
export interface AiCompanionChatRequest {
  message: string;
  /** 缺省按用户维度 */
  conversationId?: string;
}

/** 聊天伴侣响应 */
export interface AiCompanionChatResponse {
  reply: string;
  conversationId?: string;
  model?: string;
  elapsedMs?: number;
}

// ==================== 接口方法 ====================

/**
 * AI 接口统一配置：
 * - timeout 放宽到 90s（后端默认 60s）
 * - showErrorToast=false：AI 失败由调用方做局部提示，避免与全局 toast 重复弹出
 */
const aiConfig = { timeout: AI_TIMEOUT, showErrorToast: false };

/** 生成文章摘要 / 关键词 / 标签 */
export function generateContent(data: AiGenerateRequest) {
  return post<AiGenerateResponse>('/ai/content/generate', data, aiConfig);
}

/** 写作助手：续写 / 润色 / 改标题 / 缩写 / 扩写 / 自定义 */
export function assistWriting(data: AiAssistRequest) {
  return post<AiAssistResponse>('/ai/content/assist', data, aiConfig);
}

/** 站内 RAG 问答 */
export function askRag(data: AiRagRequest) {
  return post<AiRagResponse>('/ai/rag/ask', data, aiConfig);
}

/** 获取聊天伴侣资料 */
export function getCompanionProfile() {
  return get<AiCompanionProfile>('/ai/companion/profile', aiConfig);
}

/** 与聊天伴侣对话 */
export function chatWithCompanion(data: AiCompanionChatRequest) {
  return post<AiCompanionChatResponse>('/ai/companion/chat', data, aiConfig);
}
