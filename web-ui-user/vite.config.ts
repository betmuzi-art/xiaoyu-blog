import { fileURLToPath, URL } from 'node:url'

import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import viteCompression from 'vite-plugin-compression'
import AutoImport from 'unplugin-auto-import/vite'
import Components from 'unplugin-vue-components/vite'
import { ElementPlusResolver } from 'unplugin-vue-components/resolvers'

const chunkGroups: Record<string, string[]> = {
  'vue-vendor': ['vue', 'vue-router', 'pinia'],
  'element-plus': ['element-plus', '@element-plus/icons-vue'],
  icons: ['lucide-vue-next'],
  utils: ['@vueuse/core', 'axios', 'nprogress']
}

function matchesPackage(id: string, pkg: string): boolean {
  const normalizedId = id.replace(/\\/g, '/')
  const packagePath = `/node_modules/${pkg}/`

  return normalizedId.includes(packagePath)
}

function manualChunks(id: string): string | undefined {
  if (!id.includes('node_modules')) {
    return undefined
  }

  for (const [chunkName, packages] of Object.entries(chunkGroups)) {
    if (packages.some(pkg => matchesPackage(id, pkg))) {
      return chunkName
    }
  }

  return undefined
}

// https://vite.dev/config/
export default defineConfig({
  base: '/',
  plugins: [
    vue(),
    // Element Plus 按需自动引入（替代全量引入，减少约 60% 体积）
    AutoImport({
      resolvers: [ElementPlusResolver()],
      // 自动引入 Vue 相关函数（ref, computed 等）
      imports: ['vue', 'vue-router'],
      dts: 'src/auto-imports.d.ts'
    }),
    Components({
      resolvers: [ElementPlusResolver()],
      dts: 'src/components.d.ts'
    }),
    // Brotli 压缩（现代浏览器支持，压缩率更高）
    viteCompression({
      algorithm: 'brotliCompress',
      ext: '.br',
      threshold: 10240, // 只压缩 >10KB 的文件
      deleteOriginFile: false
    }),
    // Gzip 压缩（兼容性更好）
    viteCompression({
      algorithm: 'gzip',
      ext: '.gz',
      threshold: 10240,
      deleteOriginFile: false
    })
  ],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url))
    },
  },
  // 优化依赖预构建
  optimizeDeps: {
    include: [
      'vue',
      'vue-router',
      'pinia',
      'axios',
      'element-plus',
      '@element-plus/icons-vue',
      '@vueuse/core',
      'lucide-vue-next',
      'nprogress'
    ]
  },
  build: {
    outDir: 'dist',
    assetsDir: 'assets',
    sourcemap: false,
    minify: 'terser',
    terserOptions: {
      compress: {
        drop_console: true,
        drop_debugger: true
      }
    },
    chunkSizeWarningLimit: 1500,
    // 代码分割配置
    rollupOptions: {
      output: {
        // Vite 8 / Rolldown 仅接受函数形式的手动分包配置
        manualChunks,
        // 分包命名
        chunkFileNames: 'assets/js/[name]-[hash].js',
        entryFileNames: 'assets/js/[name]-[hash].js',
        assetFileNames: 'assets/[ext]/[name]-[hash].[ext]'
      }
    },
    // 启用 CSS 代码分割
    cssCodeSplit: true
  },
  server: {
    proxy: {
      '/api': {
        target: 'https://api.yuforum.cn', // 你的 Spring Boot 端口
        //target: 'http://127.0.0.1:8080',
        changeOrigin: true,
        // rewrite: (path) => path.replace(/^\/api/, '') // 如果后端不需要 /api 前缀则开启
      },
      '/uploads': {
        target: 'https://api.yuforum.cn', // 代理上传的文件访问
        //target: 'http://127.0.0.1:8080',
        changeOrigin: true,
      }
    }
  }
})
