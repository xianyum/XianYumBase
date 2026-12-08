import { defineConfig, loadEnv } from 'vite'
import vue from '@vitejs/plugin-vue'
import { createSvgIconsPlugin } from 'vite-plugin-svg-icons'
import compression from 'vite-plugin-compression'
import path from 'node:path'

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '')
  const baseApi = env.VITE_APP_BASE_API || '/api'
  const proxyTarget = env.VITE_APP_PROXY_TARGET || 'http://localhost:9190'
  const port = Number(env.port || process.env.port || process.env.npm_config_port || 80)

  return {
    base: '/',
    resolve: {
      alias: {
        '@': path.resolve(__dirname, 'src')
      },
      extensions: ['.mjs', '.js', '.json', '.vue']
    },
    plugins: [
      vue(),
      createSvgIconsPlugin({
        iconDirs: [path.resolve(__dirname, 'src/assets/icons/svg')],
        symbolId: 'icon-[name]'
      }),
      compression({
        threshold: 10240,
        deleteOriginFile: false
      })
    ],
    server: {
      host: '0.0.0.0',
      port,
      open: true,
      // 启动后预先编译首屏相关模块，减少首次打开页面的等待
      warmup: {
        clientFiles: [
          './src/main.js',
          './src/App.vue',
          './src/permission.js',
          './src/router/index.js',
          './src/layout/index.vue',
          './src/views/index.vue'
        ]
      },
      proxy: {
        [baseApi]: {
          target: proxyTarget,
          changeOrigin: true,
          rewrite: (p) => p.replace(new RegExp('^' + baseApi), '')
        }
      }
    },
    css: {
      preprocessorOptions: {
        scss: {
          api: 'modern-compiler',
          additionalData: ''
        }
      }
    },
    build: {
      outDir: 'dist',
      assetsDir: 'static',
      sourcemap: false,
      rollupOptions: {
        output: {
          manualChunks(id) {
            if (id.includes('node_modules')) {
              if (id.includes('element-plus') || id.includes('@element-plus')) {
                return 'chunk-element-plus'
              }
              if (id.includes('echarts') || id.includes('zrender')) {
                return 'chunk-echarts'
              }
              if (id.includes('quill')) {
                return 'chunk-quill'
              }
              return 'chunk-libs'
            }
          }
        }
      }
    },
    optimizeDeps: {
      entries: ['index.html'],
      include: ['echarts', 'echarts/theme/macarons', 'vue3-count-to', 'fuse.js', 'file-saver']
    }
  }
})
