/**
 * Token 测试工具（Sa-Token 版本）
 * 
 * Sa-Token 的 token 是 uuid 格式，前端无法解析过期时间。
 * 有效性完全由后端管理。
 * 
 * 在浏览器控制台中使用：
 * testToken()
 */

import { 
  isTokenValid, 
  isTokenExpired, 
  debugToken 
} from './token-helper'
import { clearAuthStorage, getAuthToken } from './auth-storage'

/**
 * 测试当前 Token
 */
export function testToken(): void {
  console.group('🔍 Token 测试')
  
  const token = getAuthToken()
  
  if (!token) {
    console.error('❌ 未找到 Token')
    console.log('请先登录')
    console.groupEnd()
    return
  }
  
  console.log('📋 Token 长度:', token.length)
  console.log('📋 Token 前 20 个字符:', token.substring(0, 20) + '...')
  
  // 测试有效性（仅检查非空）
  console.log('\n--- 有效性测试 ---')
  const isValid = isTokenValid(token)
  console.log(isValid ? '✅ Token 格式有效' : '❌ Token 格式无效')
  
  // 过期状态（Sa-Token 前端无法判断）
  console.log('\n--- 过期状态 ---')
  console.log('ℹ️  Sa-Token 的过期检测由后端处理，前端无法判断')
  console.log('isTokenExpired:', isTokenExpired(token))
  
  // 详细信息
  console.log('\n--- 详细信息 ---')
  debugToken(token)
  
  console.groupEnd()
}

/**
 * 测试 Token 过期场景
 */
export function testTokenExpiration(): void {
  console.group('⏰ Token 过期测试')
  
  const token = getAuthToken()
  
  if (!token) {
    console.error('❌ 未找到 Token')
    console.groupEnd()
    return
  }
  
  console.log('ℹ️  Sa-Token 的 token 不包含过期时间')
  console.log('过期检测由后端 401 响应触发')
  console.log('\n测试方法：')
  console.log('1. 等待后端 token 超时（默认 24 小时）')
  console.log('2. 调用后端登出接口使 token 失效')
  console.log('3. 手动清空 Token: clearTokenAndTest()')
  
  console.groupEnd()
}

/**
 * 清空 Token 并测试
 */
export function clearTokenAndTest(): void {
  console.group('🗑️  清空 Token 测试')
  
  console.log('清空前:')
  const beforeToken = getAuthToken()
  console.log('Token 存在:', !!beforeToken)
  
  clearAuthStorage()
  
  console.log('\n清空后:')
  const afterToken = getAuthToken()
  console.log('Token 存在:', !!afterToken)
  
  console.log('\n✅ Token 已清空')
  console.log('刷新页面应该会跳转到登录页')
  
  console.groupEnd()
}

/**
 * 测试 WebSocket 连接
 */
export function testWebSocketConnection(): void {
  console.group('🔌 WebSocket 连接测试')
  
  const token = getAuthToken()
  
  if (!token) {
    console.error('❌ 未找到 Token，无法测试 WebSocket 连接')
    console.groupEnd()
    return
  }
  
  if (!isTokenValid(token)) {
    console.error('❌ Token 格式无效')
    console.groupEnd()
    return
  }
  
  console.log('✅ Token 存在，尝试建立 WebSocket 连接')
  
  import('./socket-service').then(({ SocketService }) => {
    const socket = SocketService.getInstance()
    socket.updateConfig({ debug: true })
    
    socket.on('_connected', () => {
      console.log('✅ WebSocket 连接成功')
    })
    
    socket.on('_disconnected', ({ code, reason }) => {
      console.log('❌ WebSocket 连接断开, 错误码:', code, '原因:', reason)
    })
    
    socket.on('_authError', ({ reason }) => {
      console.error('❌ WebSocket 认证失败, 原因:', reason)
    })
    
    console.log('正在连接 WebSocket...')
    socket.connect(token)
  })
  
  console.groupEnd()
}

/**
 * 显示所有测试命令
 */
export function showTestCommands(): void {
  console.group('📚 Token 测试命令')
  console.log('1. testToken()           - 测试当前 Token')
  console.log('2. testTokenExpiration()  - 测试过期场景')
  console.log('3. clearTokenAndTest()    - 清空 Token')
  console.log('4. testWebSocketConnection() - 测试 WebSocket')
  console.groupEnd()
}

if (typeof window !== 'undefined') {
  (window as any).testToken = testToken;
  (window as any).testTokenExpiration = testTokenExpiration;
  (window as any).clearTokenAndTest = clearTokenAndTest;
  (window as any).testWebSocketConnection = testWebSocketConnection;
  (window as any).showTestCommands = showTestCommands;
}
