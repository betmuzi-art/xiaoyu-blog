// ==================== 用户相关类型 ====================

/**
 * 用户角色枚举
 */
export enum UserRole {
  USER = 'ROLE_USER',
  ADMIN = 'ROLE_ADMIN',
  MODERATOR = 'ROLE_MODERATOR',
  GUEST = 'ROLE_GUEST'
}

/**
 * 用户信息
 */
export interface UserInfo {
  id?: number; // 用户ID
  username: string;
  nickname: string;
  color: string;
  avatarUrl?: string; // 用户上传的头像URL
  avatarColor?: string; // 头像颜色
  signature?: string; // 个性签名
  title?: string; // 用户称号
  roles?: string[]; // 用户角色列表
  permissions?: string[]; // 用户权限列表
}

/**
 * 用户类型（用于组件）
 */
export interface User {
  id?: number;
  nickname: string;
  avatarUrl?: string;
  color?: string;
  authorColor?: string; // 兼容 MessageVO 和 CommentVO
}

/**
 * 登录响应
 */
export interface LoginResponse {
  id: number; // 用户ID
  token: string;
  username: string;
  nickname: string;
  color: string;
  avatarUrl?: string; // 添加头像URL
  avatarColor?: string; // 头像颜色
  signature?: string; // 个性签名
  title?: string; // 用户称号
  roles?: string[]; // 用户角色列表
  permissions?: string[]; // 用户权限列表
}

export interface RegisterForm {
  username: string;
  nickname: string;
  password: string;
  captcha?: string;
  captchaKey?: string;
}

export interface LoginForm {
  username: string;
  password: string;
  captcha?: string;
  captchaKey?: string;
}

export interface CaptchaResponse {
  captchaKey: string;
  captchaImage: string;
}

// ==================== 留言相关类型 ====================

/**
 * 留言 VO（视图对象）
 */
export interface MessageVO {
  id: number;
  userId: number; // 作者用户ID（用于添加好友）
  content: string;
  category: string;
  categoryIcon?: string; // 分类图标名称
  color: string;
  author: string;
  authorColor: string;
  authorAvatarUrl?: string; // 作者头像URL
  timestamp: string;
  likes: number;
  views?: number; // 浏览量
  status?: number; // 审核状态: 0-待审核, 1-已通过
  likedByCurrentUser: boolean;
  comments?: CommentVO[];
}

/**
 * 留言类型（向后兼容）
 * @deprecated 请使用 MessageVO
 */
export type Message = MessageVO;

/**
 * 评论 VO（视图对象）
 */
export interface CommentVO {
  id: number;
  userId: number; // 评论者用户ID（用于添加好友）
  author: string;
  authorColor: string;
  authorAvatarUrl?: string; // 评论者头像URL
  content: string;
  timestamp: string;
  quote?: Quote;
  status?: number; // 审核状态：0=待审核, 1=已通过, 2=已拒绝
}

/**
 * 评论类型（向后兼容）
 * @deprecated 请使用 CommentVO
 */
export type Comment = CommentVO;

export interface Quote {
  author: string;
  content: string;
}

export interface CreateMessageForm {
  content: string;
  categoryId: number;
  color: string;
}

export interface MomentVO {
  id: number;
  userId: number;
  content: string;
  author: string;
  authorColor: string;
  authorAvatarUrl?: string;
  timestamp: string;
  status?: number;
}

export interface CreateMomentForm {
  content: string;
}
export interface BarrageVO {
  id: number;
  userId: number;
  content: string;
  author: string;
  authorColor: string;
  authorAvatarUrl?: string;
  timestamp: string;
}

export interface CreateBarrageForm {
  content: string;
}

// ==================== 分类相关类型 ====================

/**
 * 分类 VO（视图对象）
 */
export interface CategoryVO {
  id: number;
  name: string;
  icon: string; // 图标名称（字符串），如 "House", "Coffee" 等
  description?: string;
  sort?: number;
  createdAt?: string;
  updatedAt?: string;
}

/**
 * 分类类型（向后兼容）
 * @deprecated 请使用 CategoryVO
 */
export type Category = CategoryVO;

// ==================== API 响应类型 ====================

/**
 * 后端统一返回结构
 * @template T 数据类型
 */
export interface Result<T = any> {
  code: number;
  data: T;
  msg?: string;
  message?: string; // 兼容不同的消息字段
  errorCode?: string;    // 标准错误码（如 USER_001）
  timestamp?: number;    // 响应时间戳（毫秒）
  traceId?: string;      // 链路追踪 ID
}

/**
 * 请求配置增强
 */
export interface RequestConfig {
  cache?: boolean;       // 是否启用缓存
  cacheTTL?: number;     // 缓存过期时间（ms）
  retry?: number;        // 重试次数
  retryDelay?: number;   // 重试间隔（ms）
}

/**
 * 分页查询参数
 */
export interface PageQuery {
  page?: number;
  pageSize?: number;
  current?: number;
  size?: number;
}

/**
 * 分页返回结构
 * @template T 数据类型
 */
export interface PageResult<T = any> {
  records: T[];
  total: number;
  current: number;
  size: number;
  pages: number;
}

/**
 * API 响应类型（向后兼容）
 * @deprecated 请使用 Result<T>
 */
export type ApiResponse<T = any> = Result<T>;

// ==================== 好友相关类型 ====================

/**
 * 好友请求 VO
 */
export interface FriendRequestVO {
  id: number;
  fromUserId: number;
  fromUserNickname: string;
  fromUserAvatarUrl?: string;
  fromUserAvatarColor?: string;
  message: string;
  status: number; // 0-待处理, 1-已同意, 2-已拒绝
  createTime: string;
}

/**
 * 好友 VO
 */
export interface FriendVO {
  friendId: number;
  nickname: string;
  avatarUrl?: string;
  avatarColor?: string;
  signature?: string;
  remark?: string;
  isOnline?: boolean;
  createTime?: string;
}

// ==================== 专栏相关类型 ====================

/**
 * 专栏 VO（视图对象）
 */
export interface ColumnVO {
  id: number;
  name: string;
  description: string;
  coverImage?: string;
  authorId: number;
  authorName: string;
  authorAvatar?: string;
  articleCount: number;
  subscriberCount: number;
  viewCount: number;
  isSubscribed?: boolean;
  createdAt: string;
  updatedAt?: string;
}

/**
 * 专栏文章关联 VO
 */
export interface ColumnArticleVO {
  id: number;
  columnId: number;
  articleId: number;
  sort: number;
  addedAt: string;
}

// 视图类型
export type ViewType = 'home' | 'myPosts' | 'myLikes';

// Toast 类型
export type ToastType = 'success' | 'error' | 'warning' | 'info';

export interface ToastProps {
  id?: number;
  message: string;
  type?: ToastType;
  duration?: number;
}

