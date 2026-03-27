import { ref } from 'vue';
import { getUserStats, getUserStatsByUserId, getUserInfo, type UserStats } from '@/api/user/user';
import { extractApiData, isApiSuccess } from '@/utils/api-helper';
import type { UserInfo } from '@/types';

/**
 * 用户资料数据管理
 */
export function useUserProfile(userId?: number) {
  const userInfo = ref<UserInfo | null>(null);
  const userStats = ref<UserStats>({
    messageCount: 0,
    likeCount: 0,
    commentCount: 0,
    articleCount: 0,
    columnCount: 0,
    followerCount: 0,
    followingCount: 0
  });
  const isLoading = ref(false);

  // 获取用户信息
  const fetchUserInfo = async (targetUserId?: number) => {
    if (!targetUserId && !userId) return;
    
    try {
      isLoading.value = true;
      const response = await getUserInfo(targetUserId || userId!);
      if (isApiSuccess(response)) {
        userInfo.value = extractApiData(response);
      }
    } catch (error) {
      console.error('获取用户信息失败:', error);
      throw error;
    } finally {
      isLoading.value = false;
    }
  };

  // 获取用户统计信息
  const fetchUserStats = async (targetUserId?: number) => {
    try {
      const response = targetUserId || userId
        ? await getUserStatsByUserId(targetUserId || userId!)
        : await getUserStats();
      
      if (isApiSuccess(response)) {
        userStats.value = extractApiData(response);
      }
    } catch (error) {
      console.error('获取统计信息失败:', error);
    }
  };

  // 格式化数字
  const formatNumber = (num: number) => {
    if (num >= 1000) {
      return (num / 1000).toFixed(1) + 'k';
    }
    return num.toString();
  };

  return {
    userInfo,
    userStats,
    isLoading,
    fetchUserInfo,
    fetchUserStats,
    formatNumber
  };
}
