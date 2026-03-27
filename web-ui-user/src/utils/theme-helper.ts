const DEFAULT_THEME_COLOR = '#f43f5e'
export const THEME_COLOR_VARIABLES_CACHE_KEY = 'site.theme.variables'

function expandShortHex(hex: string) {
  return hex
    .split('')
    .map((char) => `${char}${char}`)
    .join('')
}

export function normalizeHexColor(color?: string) {
  if (!color) return DEFAULT_THEME_COLOR

  const trimmed = color.trim()
  const normalized = trimmed.startsWith('#') ? trimmed.slice(1) : trimmed

  if (/^[0-9a-fA-F]{3}$/.test(normalized)) {
    return `#${expandShortHex(normalized).toLowerCase()}`
  }

  if (/^[0-9a-fA-F]{6}$/.test(normalized)) {
    return `#${normalized.toLowerCase()}`
  }

  return DEFAULT_THEME_COLOR
}

function hexToRgb(hex: string) {
  const normalized = normalizeHexColor(hex).slice(1)

  return {
    red: Number.parseInt(normalized.slice(0, 2), 16),
    green: Number.parseInt(normalized.slice(2, 4), 16),
    blue: Number.parseInt(normalized.slice(4, 6), 16)
  }
}

function rgbToHex(red: number, green: number, blue: number) {
  const toHex = (value: number) => value.toString(16).padStart(2, '0')
  return `#${toHex(red)}${toHex(green)}${toHex(blue)}`
}

function mixHex(color: string, target: string, weight: number) {
  const sourceRgb = hexToRgb(color)
  const targetRgb = hexToRgb(target)

  const mixChannel = (source: number, destination: number) => {
    const mixed = Math.round(source + (destination - source) * weight)
    return Math.min(255, Math.max(0, mixed))
  }

  return rgbToHex(
    mixChannel(sourceRgb.red, targetRgb.red),
    mixChannel(sourceRgb.green, targetRgb.green),
    mixChannel(sourceRgb.blue, targetRgb.blue)
  )
}

export function applyThemeColorVariables(color?: string) {
  const variables = buildThemeColorVariables(color)

  if (typeof document !== 'undefined') {
    const rootStyle = document.documentElement.style
    Object.entries(variables).forEach(([name, value]) => {
      rootStyle.setProperty(name, value)
    })
  }

  if (typeof localStorage !== 'undefined') {
    try {
      localStorage.setItem(THEME_COLOR_VARIABLES_CACHE_KEY, JSON.stringify(variables))
    } catch {
      // 忽略缓存写入失败，避免影响主题应用
    }
  }
}

function buildThemeColorVariables(color?: string) {
  const resolved = normalizeHexColor(color)
  const { red, green, blue } = hexToRgb(resolved)

  return {
    '--theme-color': resolved,
    '--theme-color-rgb': `${red}, ${green}, ${blue}`,
    '--theme-color-gradient-start': mixHex(resolved, '#ffffff', 0.18),
    '--theme-color-gradient-end': mixHex(resolved, '#111827', 0.12),
    '--el-color-primary': resolved,
    '--el-color-primary-light-3': mixHex(resolved, '#ffffff', 0.18),
    '--el-color-primary-light-5': mixHex(resolved, '#ffffff', 0.35),
    '--el-color-primary-light-7': mixHex(resolved, '#ffffff', 0.55),
    '--el-color-primary-light-8': mixHex(resolved, '#ffffff', 0.68),
    '--el-color-primary-light-9': mixHex(resolved, '#ffffff', 0.82),
    '--el-color-primary-dark-2': mixHex(resolved, '#000000', 0.16)
  }
}
