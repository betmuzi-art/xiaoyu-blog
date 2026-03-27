/** Tailwind 类名到 CSS 颜色值的映射 */
const TAILWIND_COLOR_MAP: Record<string, string> = {
  'bg-blue-500': '#3b82f6',
  'bg-green-500': '#22c55e',
  'bg-purple-500': '#a855f7',
  'bg-indigo-500': '#6366f1',
  'bg-pink-500': '#ec4899',
  'bg-yellow-500': '#eab308',
  'bg-red-500': '#ef4444',
}

/** 解析颜色值：支持 CSS 颜色、Tailwind 类名，兜底返回默认色 */
export function resolveColor(color?: string, fallback = '#a78bfa'): string {
  if (!color) return fallback
  if (color.startsWith('#') || color.startsWith('rgb')) return color
  return TAILWIND_COLOR_MAP[color] || fallback
}
