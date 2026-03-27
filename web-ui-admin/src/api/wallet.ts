import { get, post, put, del } from '@/utils/request'
import type { PageResult } from '@/types'

/** 获取钱包列表（分页） */
export function getWalletList(params: {
  page?: number; pageSize?: number; keyword?: string; currencyId?: number
}) {
  return get<PageResult<WalletVO>>('/admin/wallets', { params })
}

/** 获取所有货币类型 */
export function getCurrencyTypes() {
  return get<CurrencyTypeVO[]>('/admin/currency-types')
}

/** 获取交易记录列表（分页） */
export function getWalletTransactions(params: {
  page?: number; pageSize?: number; userId?: number; currencyId?: number
  transactionType?: string; keyword?: string
}) {
  return get<PageResult<TransactionVO>>('/admin/wallet-transactions', { params })
}

/** 管理员调整用户余额 */
export function adjustWalletBalance(data: {
  userId: number; currencyId: number; amount: number; remark?: string
}) {
  return post('/admin/wallets/adjust', data)
}

/** 获取钱包统计概览 */
export function getWalletStats() {
  return get<WalletStatsVO>('/admin/wallet-stats')
}

/** 创建货币类型 */
export function createCurrencyType(data: Partial<CurrencyTypeVO>) {
  return post('/admin/currency-types', data)
}

/** 更新货币类型 */
export function updateCurrencyType(id: number, data: Partial<CurrencyTypeVO>) {
  return put(`/admin/currency-types/${id}`, data)
}

/** 删除货币类型 */
export function deleteCurrencyType(id: number) {
  return del(`/admin/currency-types/${id}`)
}

/** 为所有用户补齐缺失的货币钱包 */
export function initAllUserWallets() {
  return post<{ created: number }>('/admin/wallets/init-all')
}

// ==================== 类型定义 ====================

export interface WalletVO {
  id: number
  userId: number
  currencyId: number
  balance: number
  frozenAmount: number
  totalIncome: number
  totalExpense: number
  createTime: string
  updateTime: string
  username: string
  nickname: string
  avatarColor: string
  currencyName: string
  currencyIcon: string
  currencyCode: string
}

export interface CurrencyTypeVO {
  id: number
  code: string
  name: string
  icon: string
  color: string
  description: string
  initialAmount: number
  maxAmount: number
  canTrade: boolean
  canWithdraw: boolean
  exchangeRate: number
  sortOrder: number
  isActive: boolean
}

export interface TransactionVO {
  id: number
  userId: number
  currencyId: number
  transactionType: string
  amount: number
  balanceBefore: number
  balanceAfter: number
  source: string
  remark: string
  createTime: string
  username: string
  nickname: string
  currencyName: string
  currencyIcon: string
}

export interface WalletStatsVO {
  walletCount: number
  transactionCount: number
  currencyCount: number
}
