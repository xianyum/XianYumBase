import { defineConfig, loadEnv } from 'vite'
import vue from '@vitejs/plugin-vue'
import { createSvgIconsPlugin } from 'vite-plugin-svg-icons'
import compression from 'vite-plugin-compression'
import path from 'node:path'

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '')
  const baseApi = env.VITE_APP_BASE_API || '/dev'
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
      proxy: {
        [baseApi]: {
          target: 'http://localhost:9190',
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
              return 'chunk-libs'
            }
          }
        }
      }
    },
    optimizeDeps: {
      entries: ['index.html'],
      include: ['quill', 'echarts/theme/macarons']
    }
  }
})
