import { get, post } from '@/utils/request';

/**
 * 签到相关接口
 */

// 本周签到记录
export interface WeekCheckInRecord {
  date: string;
  dayOfWeek: number;
  checked: boolean;
  isToday: boolean;
}

// 签到信息VO
export interface CheckInVO {
  hasCheckedInToday: boolean;
  totalDays: number;
  consecutiveDays: number;
  maxConsecutiveDays: number;
  weekRecords: WeekCheckInRecord[];
  currentLevel: string;
  nextLevel: string;
  daysToNextLevel: number;
  todayRewardPoints: number;
}

/**
 * 用户签到
 */
export function checkIn() {
  return post<CheckInVO>('/check-in');
}

/**
 * 获取签到信息
 */
export function getCheckInInfo() {
  return get<CheckInVO>('/check-in/info');
}

/**
 * 检查今天是否已签到
 */
export function hasCheckedInToday() {
  return get<boolean>('/check-in/today');
}
