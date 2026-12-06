import js from '@eslint/js'
import pluginVue from 'eslint-plugin-vue'
import globals from 'globals'

export default [
  {
    ignores: [
      'dist/**',
      'node_modules/**',
      'public/**',
      'src/assets/icons/**',
      '**/*.min.js'
    ]
  },
  js.configs.recommended,
  ...pluginVue.configs['flat/essential'],
  {
    files: ['**/*.{js,mjs,vue}'],
    languageOptions: {
      ecmaVersion: 'latest',
      sourceType: 'module',
      globals: {
        ...globals.browser,
        ...globals.node
      }
    },
    rules: {
      // 项目沿用 RuoYi 的命名习惯，单文件页面组件较多
      'vue/multi-word-component-names': 'off',
      // 富文本编辑器等场景需要渲染 HTML
      'vue/no-v-html': 'off',
      // 迁移期保留未使用变量提示，但不阻塞构建
      'no-unused-vars': ['warn', { args: 'none', varsIgnorePattern: '^_' }],
      'no-empty': 'off',
      'no-constant-condition': 'off',
      // 以下为迁移期保留的既有写法，逐个整改会改变业务代码结构，暂不阻塞 lint
      'vue/no-reserved-component-names': 'off',
      'vue/no-unused-components': 'off',
      'vue/no-mutating-props': 'off',
      'vue/no-side-effects-in-computed-properties': 'off',
      'no-useless-escape': 'off'
    }
  }
]
