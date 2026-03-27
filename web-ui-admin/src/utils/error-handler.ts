/**
 * 统一错误处理工具（管理端）
 * 错误码映射从字典 Store 动态获取，不再硬编码
 */

import { useDictStore } from '@/stores/dict'

/**
 * 根据 errorCode 获取用户友好的中文提示消息
 * 优先从字典 Store 获取，Store 未加载时返回 undefined
 * @param errorCode 后端返回的错误码（如 USER_001）
 * @returns 用户友好的中文提示消息，未匹配时返回 undefined
 */
export function getErrorMessage(errorCode: string | undefined | null): string | undefined {
  if (!errorCode) return undefined
  try {
    const dictStore = useDictStore()
    return dictStore.errorCodeMap[errorCode]
  } catch {
    // pinia 未初始化时返回 undefined
    return undefined
  }
}
