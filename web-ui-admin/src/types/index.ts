// ==================== 通用类型 ====================

/** 后端统一返回结构 */
export interface Result<T = any> {
  code: number
  data: T
  msg?: string
  message?: string
  errorCode?: string    // 标准错误码（如 USER_001）
  timestamp?: number    // 响应时间戳（毫秒）
  traceId?: string      // 链路追踪 ID
}

/** 请求配置增强 */
export interface RequestConfig {
  cache?: boolean       // 是否启用缓存
  cacheTTL?: number     // 缓存过期时间（ms）
  retry?: number        // 重试次数
  retryDelay?: number   // 重试间隔（ms）
}

/** 分页查询参数 */
export interface PageQuery {
  page?: number
  pageSize?: number
}

/** 分页返回结构 */
export interface PageResult<T = any> {
  records: T[]
  total: number
  current: number
  size: number
  pages: number
}

// ==================== 用户相关 ====================

export enum UserRole {
  USER = 'ROLE_USER',
  ADMIN = 'ROLE_ADMIN',
  MODERATOR = 'ROLE_MODERATOR',
}

export interface UserInfo {
  id: number
  username: string
  nickname: string
  color: string
  avatarUrl?: string
  signature?: string
  roles?: string[]
  permissions?: string[]
}

export interface LoginForm {
  username: string
  password: string
  captcha?: string
  captchaKey?: string
}

export interface LoginResponse {
  id: number
  token: string
  username: string
  nickname: string
  color: string
  avatarUrl?: string
  signature?: string
  roles?: string[]
  permissions?: string[]
}

export interface CaptchaResponse {
  captchaKey: string
  captchaImage: string
}

// ==================== 业务实体 ====================

export interface UserVO {
  id: number
  username: string
  nickname: string
  avatarColor: string
  avatarUrl?: string
  experience: number
  level: number
  createTime: string
  roles?: string[]
  nextLevel?: number
  nextLevelName?: string
  currentCheckInDays?: number
  currentArticleCount?: number
  currentCommentCount?: number
  missingUpgradeConditions?: string[]
  canUpgrade?: boolean
  maxLevel?: boolean
  levelRequirementSummary?: string
}

export interface ArticleVO {
  id: number
  title: string
  summary?: string
  cover?: string
  contentHtml?: string
  authorId: number
  authorName: string
  authorAvatar?: string
  authorColor?: string
  authorLevel?: number
  categoryId?: number
  categoryName?: string
  views: number
  likes: number
  comments: number
  collections: number
  isTop?: boolean
  isFeatured?: boolean
  isOfficial?: boolean
  status?: number
  createTime: string
  updateTime?: string
  tags?: { id: number; name: string }[]
  hasLiked?: boolean
  hasCollected?: boolean
}

export interface ArticleCommentVO {
  id: number
  articleId: number
  userId: number
  username: string
  nickname: string
  avatarUrl?: string
  avatarColor?: string
  userLevel?: number
  parentId?: number
  content: string
  likes: number
  isDeleted?: boolean
  createTime: string
  replies?: ArticleCommentVO[]
}

export interface MessageVO {
  id: number
  userId: number
  content: string
  category: string
  color: string
  author: string
  authorColor: string
  authorAvatarUrl?: string
  timestamp: string
  likes: number
  views?: number
  likedBy?: string[]
  likedByCurrentUser?: boolean
  comments?: MessageCommentVO[]
}

export interface MessageCommentVO {
  id: number
  userId: number
  author: string
  authorColor: string
  authorAvatarUrl?: string
  content: string
  timestamp: string
  quote?: { content: string; author: string }
}

export interface AdminMomentVO {
  id: number
  userId: number
  authorName: string
  authorColor?: string
  authorAvatarUrl?: string
  content: string
  status: number
  createTime: string
}
export interface AdminBarrageVO {
  id: number
  userId: number
  authorName: string
  authorColor?: string
  authorAvatarUrl?: string
  content: string
  status: number
  createTime: string
}
export interface CommentVO {
  id: number
  userId: number
  author: string
  authorColor: string
  content: string
  timestamp: string
  articleId?: number
  messageId?: number
}

export interface PendingCommentVO {
  id: number
  commentType: 'article' | 'message'
  userId: number
  articleId?: number
  messageId?: number
  content: string
  status: number
  createTime: string
  authorName?: string
}

export interface PendingContentVO {
  id: number
  contentType: 'article' | 'message'
  title?: string
  summary?: string
  content?: string
  authorId?: number
  userId?: number
  categoryId?: number
  authorName?: string
  createTime: string
}

export interface CategoryVO {
  id: number
  name: string
  slug?: string
  description?: string
  icon?: string
  color?: string
  parentId?: number
  sortOrder?: number
  articleCount?: number
  isEnabled?: boolean
}


// ==================== 存储配置相关 ====================

export interface StorageConfigVO {
  id: number
  storageType: string
  isActive: boolean
  endpoint?: string
  accessKey?: string
  secretKey?: string
  bucketName?: string
  customDomain?: string
  region?: string
  pathPrefix?: string
  localPath?: string
  localUrlPrefix?: string
  remark?: string
  createTime?: string
  updateTime?: string
}

/** 存储类型选项 */
export const STORAGE_TYPE_OPTIONS = [
  { value: 'local', label: '📁 本地存储', description: '文件存储在服务器本地磁盘' },
  { value: 'aliyun-oss', label: '☁️ 阿里云OSS', description: '阿里云对象存储服务' },
  { value: 'tencent-cos', label: '☁️ 腾讯云COS', description: '腾讯云对象存储服务' },
  { value: 'qiniu', label: '☁️ 七牛云', description: '七牛云对象存储服务' },
  { value: 'minio', label: '🗄️ MinIO', description: '自建MinIO对象存储' },
] as const


// ==================== 聊天相关 ====================

export interface ChatGroupVO {
  id: number
  name: string
  description?: string
  ownerNickname: string
  memberCount: number
  maxMembers: number
  createTime: string
  updateTime?: string
}

export interface ChatGroupMemberVO {
  userId: number
  groupId: number
  username: string
  userNickname: string
  avatarColor?: string
  role: 'OWNER' | 'ADMIN' | 'MEMBER'
  joinTime: string
}

export interface ChatMessageVO {
  id: number
  senderId: number
  senderNickname: string
  senderAvatarColor?: string
  sessionType: string
  contentType: string
  content: string
  createTime: string
}

export interface FriendshipVO {
  userId: number
  friendId: number
  userNickname: string
  friendNickname: string
  createTime: string
}

