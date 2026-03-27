/**
 * 颜色相关常量
 */

/**
 * 头像颜色选项
 */
export const AVATAR_COLORS = [
  { label: '蓝色', value: 'bg-blue-500', hex: '#3b82f6' },
  { label: '绿色', value: 'bg-green-500', hex: '#22c55e' },
  { label: '紫色', value: 'bg-purple-500', hex: '#a855f7' },
  { label: '靛蓝', value: 'bg-indigo-500', hex: '#f43f5e' },
  { label: '粉色', value: 'bg-pink-500', hex: '#ec4899' },
  { label: '黄色', value: 'bg-yellow-500', hex: '#eab308' },
  { label: '红色', value: 'bg-red-500', hex: '#ef4444' },
  { label: '青色', value: 'bg-cyan-500', hex: '#06b6d4' },
  { label: '橙色', value: 'bg-orange-500', hex: '#f97316' },
  { label: '玫瑰', value: 'bg-rose-500', hex: '#f43f5e' }
] as const;

/**
 * 默认头像颜色
 */
export const DEFAULT_AVATAR_COLOR = 'bg-blue-500';

/**
 * 根据颜色值获取颜色信息
 */
export function getAvatarColorInfo(value: string) {
  return AVATAR_COLORS.find(color => color.value === value) || {
    label: '蓝色',
    value: DEFAULT_AVATAR_COLOR,
    hex: '#3b82f6'
  };
}
