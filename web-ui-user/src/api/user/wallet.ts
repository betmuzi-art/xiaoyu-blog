import { request } from '@/utils/request';

/**
 * 钱包相关API
 */

// 获取用户钱包余额
export const getWalletBalance = () => {
  return request({
    url: '/wallet/balance',
    method: 'get'
  });
};

// 获取交易记录
export const getTransactions = (params: {
  page: number;
  size: number;
  currencyId?: number;
  transactionType?: string;
}) => {
  return request({
    url: '/wallet/transactions',
    method: 'get',
    params
  });
};

// 获取货币类型列表
export const getCurrencyTypes = () => {
  return request({
    url: '/wallet/currency-types',
    method: 'get'
  });
};

// 获取钱包统计信息
export const getWalletStats = () => {
  return request({
    url: '/wallet/stats',
    method: 'get'
  });
};
