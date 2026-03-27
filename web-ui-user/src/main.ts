import { createApp } from 'vue'
import { createPinia } from 'pinia'
import 'element-plus/theme-chalk/dark/css-vars.css'
// 服务式组件（ElMessageBox、ElMessage 等）按需引入时需手动导入样式
import 'element-plus/theme-chalk/el-overlay.css'
import 'element-plus/theme-chalk/el-message.css'
import 'element-plus/theme-chalk/el-message-box.css'
import router from './router'
import App from './App.vue'
import permission, { role } from './directives/permission'
import { globalErrorHandler, unhandledRejectionHandler } from './utils/error-handler'

import './assets/main.css'

const app = createApp(App)

// 全局错误处理
app.config.errorHandler = globalErrorHandler
window.addEventListener('unhandledrejection', unhandledRejectionHandler)

const pinia = createPinia()
app.use(pinia)
app.use(router)
app.directive('permission', permission)
app.directive('role', role)

import { useSiteConfigStore } from './stores/siteConfig'
const siteConfigStore = useSiteConfigStore()

// Element Plus 按需引入由 unplugin-vue-components 自动处理
// locale 配置在 App.vue 的 <el-config-provider> 中完成

// 注意：路由守卫已在 router/index.ts 中配置，无需重复安装

// 开发环境：加载 Token 测试工具
if (import.meta.env.DEV) {
  import('./utils/test-token').then(() => {
    console.log('💡 开发模式：Token 测试工具已加载')
    console.log('💡 输入 showTestCommands() 查看所有测试命令')
  })
}

async function bootstrap() {
  await siteConfigStore.loadConfig()
  app.mount('#app')
}

bootstrap()
