import { computed, ref } from 'vue'
import { defineStore } from 'pinia'

export type AdminThemeMode = 'light' | 'dark' | 'system'

const THEME_STORAGE_KEY = 'admin_theme_mode_v1'

function normalizeThemeMode(value: string | null): AdminThemeMode {
  if (value === 'light' || value === 'dark' || value === 'system') {
    return value
  }
  return 'system'
}

export const useThemeStore = defineStore('admin-theme', () => {
  const themeMode = ref<AdminThemeMode>(
    normalizeThemeMode(typeof window !== 'undefined' ? window.localStorage.getItem(THEME_STORAGE_KEY) : null),
  )
  const systemPrefersDark = ref(false)
  const initialized = ref(false)

  let mediaQuery: MediaQueryList | null = null
  let mediaQueryHandler: ((event: MediaQueryListEvent) => void) | null = null

  const resolvedTheme = computed<'light' | 'dark'>(() => {
    if (themeMode.value === 'system') {
      return systemPrefersDark.value ? 'dark' : 'light'
    }
    return themeMode.value
  })

  const isDark = computed(() => resolvedTheme.value === 'dark')

  function applyTheme() {
    if (typeof document === 'undefined') return

    const root = document.documentElement
    root.dataset.theme = resolvedTheme.value
    root.style.colorScheme = resolvedTheme.value
  }

  function setThemeMode(mode: AdminThemeMode) {
    themeMode.value = mode
    if (typeof window !== 'undefined') {
      window.localStorage.setItem(THEME_STORAGE_KEY, mode)
    }
    applyTheme()
  }

  function initTheme() {
    if (typeof window === 'undefined') return

    if (!mediaQuery) {
      mediaQuery = window.matchMedia('(prefers-color-scheme: dark)')
      systemPrefersDark.value = mediaQuery.matches
    }

    if (!initialized.value && mediaQuery) {
      mediaQueryHandler = (event: MediaQueryListEvent) => {
        systemPrefersDark.value = event.matches
        if (themeMode.value === 'system') {
          applyTheme()
        }
      }

      if (typeof mediaQuery.addEventListener === 'function') {
        mediaQuery.addEventListener('change', mediaQueryHandler)
      } else {
        mediaQuery.addListener(mediaQueryHandler)
      }

      initialized.value = true
    }

    applyTheme()
  }

  return {
    themeMode,
    resolvedTheme,
    isDark,
    initTheme,
    setThemeMode,
  }
})
