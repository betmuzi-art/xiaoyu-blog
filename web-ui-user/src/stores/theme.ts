import { defineStore } from 'pinia'
import { ref, watch } from 'vue'

export type Theme = 'light' | 'dark'

export const useThemeStore = defineStore('theme', () => {
  // 从 localStorage 读取保存的主题，默认为 light
  const theme = ref<Theme>((localStorage.getItem('theme') as Theme) || 'light')

  // 初始化时应用主题
  const applyTheme = (newTheme: Theme) => {
    if (newTheme === 'dark') {
      document.documentElement.classList.add('dark')
    } else {
      document.documentElement.classList.remove('dark')
    }
  }

  // 切换主题 - 使用 View Transition API 实现丝滑过渡
  const toggleTheme = () => {
    const doSwitch = () => {
      theme.value = theme.value === 'light' ? 'dark' : 'light'
    }

    // 支持 View Transition API 的浏览器使用整页快照过渡，非常丝滑
    if (document.startViewTransition) {
      // 在快照期间禁用各元素自身的 transition，避免和 view-transition 冲突导致卡顿
      const disableStyle = document.createElement('style')
      disableStyle.textContent = '::view-transition-old(root), ::view-transition-new(root) { animation-duration: 0.35s; } *, *::before, *::after { transition: none !important; }'
      document.head.appendChild(disableStyle)

      const transition = document.startViewTransition(doSwitch)
      transition.finished.then(() => disableStyle.remove())
    } else {
      // 不支持的浏览器直接切换，用简单的 opacity 过渡兜底
      document.documentElement.style.opacity = '0.92'
      document.documentElement.style.transition = 'opacity 0.15s ease'
      setTimeout(() => {
        doSwitch()
        requestAnimationFrame(() => {
          document.documentElement.style.opacity = '1'
          setTimeout(() => {
            document.documentElement.style.transition = ''
            document.documentElement.style.opacity = ''
          }, 150)
        })
      }, 150)
    }
  }

  // 设置主题
  const setTheme = (newTheme: Theme) => {
    theme.value = newTheme
  }

  // 监听主题变化，自动应用并保存
  watch(theme, (newTheme) => {
    applyTheme(newTheme)
    localStorage.setItem('theme', newTheme)
  }, { immediate: true })

  return {
    theme,
    toggleTheme,
    setTheme
  }
})
