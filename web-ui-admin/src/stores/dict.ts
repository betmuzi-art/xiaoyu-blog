import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { getAllDict, type DictData } from '@/api/dict'

export const useDictStore = defineStore('dict', () => {
  const loaded = ref(false)
  const data = ref<DictData>({
    errorCodes: {},
    txTypeLabels: {},
    txSourceLabels: {},
    storageTypes: [],
    roleDisplay: [],
    roles: [],
    appConfig: {},
  })

  async function load() {
    if (loaded.value) return
    try {
      const res = await getAllDict()
      data.value = res.data
      loaded.value = true
    } catch (e) {
      console.warn('[DictStore] 字典加载失败，将使用空值', e)
    }
  }

  async function reload() {
    loaded.value = false
    await load()
  }

  // ===== 错误码 =====
  const errorCodeMap = computed(() => data.value.errorCodes)

  // ===== 存储类型 =====
  const storageTypeOptions = computed(() => data.value.storageTypes)

  // ===== 交易标签 =====
  const txTypeLabels = computed(() => data.value.txTypeLabels)
  const txSourceLabels = computed(() => data.value.txSourceLabels)

  // ===== 角色 =====
  const roles = computed(() => data.value.roles)

  const roleDisplayMap = computed(() => {
    const map: Record<string, { label: string; bg: string; color: string }> = {}
    data.value.roleDisplay.forEach(item => {
      try {
        const style = JSON.parse(item.value || '{}')
        map[item.code] = { label: item.label, bg: style.bg || '', color: style.color || '' }
      } catch {
        map[item.code] = { label: item.label, bg: '', color: '' }
      }
    })
    return map
  })

  // ===== 应用配置 =====
  function getConfig(key: string, fallback = ''): string {
    return data.value.appConfig[key] || fallback
  }

  function getConfigNum(key: string, fallback: number): number {
    const val = Number(data.value.appConfig[key])
    return isNaN(val) ? fallback : val
  }

  const pageSizeDefault = computed(() => getConfigNum('pageSizeDefault', 10))
  const pageSizeMedium = computed(() => getConfigNum('pageSizeMedium', 20))
  const pageSizeChat = computed(() => getConfigNum('pageSizeChat', 30))
  const maxUploadSize = computed(() => getConfigNum('maxUploadSize', 2 * 1024 * 1024))
  const defaultSiteName = computed(() => getConfig('defaultSiteName', 'BoardPro'))

  return {
    loaded, data, load, reload,
    errorCodeMap, storageTypeOptions,
    txTypeLabels, txSourceLabels,
    roles, roleDisplayMap,
    getConfig, getConfigNum,
    pageSizeDefault, pageSizeMedium, pageSizeChat,
    maxUploadSize, defaultSiteName,
  }
})
