import { get, post } from '@/utils/request';

/**
 * 用户等级相关接口
 */

// 等级特权
export interface LevelPrivileges {
  maxDailyPosts?: number;
  maxDailyComments?: number;
  canUploadImage?: boolean;
  canCreateColumn?: boolean;
  canPin?: boolean;
  canRecommend?: boolean;
  canModerate?: boolean;
  canManage?: boolean;
}

// 等级奖励
export interface LevelRewards {
  points?: number;
  title?: string;
}

// 等级配置VO
export interface LevelConfigVO {
  level: number;
  name: string;
  icon: string;
  color: string;
  minPoints: number;
  minCheckInDays: number;
  minArticles: number;
  minComments: number;
  privileges: LevelPrivileges;
  rewards: LevelRewards;
  description: string;
}

// 用户等级信息VO
export interface UserLevelVO {
  currentLevel: number;
  currentLevelName: string;
  currentLevelIcon: string;
  currentLevelColor: string;
  currentPoints: number;
  currentExperience: number;
  nextLevel?: number;
  nextLevelName?: string;
  nextLevelPoints?: number;
  pointsNeeded?: number;
  progressPercentage: number;
  privileges: LevelPrivileges;
  isMaxLevel: boolean;
}

/**
 * 获取当前用户等级信息
 */
export function getUserLevelInfo() {
  return get<UserLevelVO>('/user-level/info');
}

/**
 * 获取所有等级配置
 */
export function getAllLevelConfigs() {
  return get<LevelConfigVO[]>('/user-level/configs');
}

/**
 * 获取指定等级配置
 */
export function getLevelConfig(level: number) {
  return get<LevelConfigVO>(`/user-level/config/${level}`);
}
