import { get, post, put, del } from '@/utils/request';
import type { MessageVO, PageResult, PageQuery, ViewType } from '@/types';

/**
 * 留言相关 API（企业级重构版）
 * 
 * 特性：
 * 1. 完整的 TypeScript 类型定义
 * 2. 使用泛型请求方法，提供精确的类型提示
 * 3. 统一的参数和返回值结构
 */

// ==================== 请求参数类型 ====================

/**
 * 留言查询参数
 */
export interface MessageQuery extends PageQuery {
  view?: ViewType;
  category?: string;
  keyword?: string;
  viewType?: string;
}

/**
 * 创建留言参数
 */
export interface CreateMessageDTO {
  content: string;
  categoryId: number;
  color: string;
}

/**
 * 更新留言参数
 */
export interface UpdateMessageDTO {
  content?: string;
  categoryId?: number;
  color?: string;
}

// ==================== API 方法 ====================

/**
 * 获取留言列表（分页）
 * @param params 查询参数
 * @returns Promise<PageResult<MessageVO>>
 */
export function getMessageList(params?: MessageQuery) {
  return get<PageResult<MessageVO>>('/messages', { params });
}

/**
 * 获取单条留言详情
 * @param id 留言ID
 * @returns Promise<MessageVO>
 */
export function getMessageDetail(id: number) {
  return get<MessageVO>(`/messages/${id}`);
}

/**
 * 创建留言
 * @param data 留言数据
 * @returns Promise<MessageVO>
 */
export function createMessage(data: CreateMessageDTO) {
  return post<MessageVO>('/messages', data);
}

/**
 * 更新留言
 * @param id 留言ID
 * @param data 更新数据
 * @returns Promise<MessageVO>
 */
export function updateMessage(id: number, data: UpdateMessageDTO) {
  return put<MessageVO>(`/messages/${id}`, data);
}

/**
 * 删除留言
 * @param id 留言ID
 * @returns Promise<void>
 */
export function deleteMessage(id: number) {
  return del<void>(`/messages/${id}`);
}

/**
 * 点赞留言
 * @param id 留言ID
 * @returns Promise<void>
 */
export function likeMessage(id: number) {
  return post<void>(`/messages/${id}/like`);
}

/**
 * 取消点赞
 * @param id 留言ID
 * @returns Promise<void>
 */
export function unlikeMessage(id: number) {
  return del<void>(`/messages/${id}/like`);
}

/**
 * 获取我的留言
 * @param params 分页参数
 * @returns Promise<PageResult<MessageVO>>
 */
export function getMyMessages(params?: PageQuery) {
  return get<PageResult<MessageVO>>('/messages/my', { params });
}

/**
 * 获取我点赞的留言
 * @param params 分页参数
 * @returns Promise<PageResult<MessageVO>>
 */
export function getMyLikedMessages(params?: PageQuery) {
  return get<PageResult<MessageVO>>('/messages/liked', { params });
}

// ==================== 向后兼容（旧版 API） ====================

/**
 * @deprecated 请使用 getMessageList
 */
export function getMessages(params?: MessageQuery) {
  return getMessageList(params);
}

/**
 * @deprecated 请使用 getMessageDetail
 */
export function getMessageById(id: number) {
  return getMessageDetail(id);
}
