import { get, post, del } from '@/utils/request';

/**
 * 好友相关 API
 */

export interface SendFriendRequestParams {
  toUserId: number;
  message: string;
}

/**
 * 发送好友请求
 */
export const sendFriendRequest = (toUserId: number, message: string) => {
  return post('/friend/request', { toUserId, message });
};

/**
 * 获取好友列表
 */
export const getFriendList = () => {
  return get('/friend/list');
};

/**
 * 获取收到的好友请求
 */
export const getReceivedRequests = () => {
  return get('/friend/requests/received');
};

/**
 * 获取发送的好友请求
 */
export const getSentRequests = () => {
  return get('/friend/requests/sent');
};

/**
 * 接受好友请求
 */
export const acceptFriendRequest = (requestId: number) => {
  return post(`/friend/requests/${requestId}/accept`);
};

/**
 * 拒绝好友请求
 */
export const rejectFriendRequest = (requestId: number) => {
  return post(`/friend/requests/${requestId}/reject`);
};

/**
 * 删除好友
 */
export const deleteFriend = (friendId: number) => {
  return del(`/friend/${friendId}`);
};

/**
 * 检查是否为好友
 */
export const checkIsFriend = (userId: number) => {
  return get(`/friend/check/${userId}`);
};

/**
 * 获取未处理的好友申请数量
 */
export const getPendingRequestCount = () => {
  return get('/friend/requests/pending-count');
};
