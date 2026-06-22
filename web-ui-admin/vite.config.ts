import { fileURLToPath, URL } from 'node:url'
import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig(({ command }) => ({
  base: '/',
  plugins: [
    vue(),
  ],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },
  build: {
    rollupOptions: {
      output: {
        manualChunks(id) {
          if (!id.includes('node_modules')) return

          if (id.includes('echarts')) return 'echarts'
          if (id.includes('element-plus')) return 'element-plus'
          if (id.includes('axios') || id.includes('nprogress')) return 'network'
          if (id.includes('vue-router') || id.includes('pinia') || id.includes('/vue/')) {
            return 'vue-vendor'
          }
        },
      },
    },
  },
  server: {
    port: 3001,
    proxy: {
      '/api': {
        //target: 'https://api.yuforum.cn',
        target: 'http://127.0.0.1:8080',
        changeOrigin: true,
      },
      '/uploads': {
        //target: 'https://api.yuforum.cn',
        target: 'http://127.0.0.1:8080',
        changeOrigin: true,
      },
    },
  },
}))
