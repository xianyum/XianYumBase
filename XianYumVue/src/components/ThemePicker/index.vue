<template>
  <el-color-picker
    v-model="theme"
    :predefine="['#409EFF', '#1890ff', '#304156','#212121','#11a983', '#13c2c2', '#6959CD', '#f5222d', ]"
    class="theme-picker"
    popper-class="theme-picker-dropdown"
  />
</template>

<script>
import { useSettingsStore } from '@/store/modules/settings'

const ORIGINAL_THEME = '#409EFF' // default color

export default {
  data() {
    return {
      theme: ''
    }
  },
  computed: {
    defaultTheme() {
      return useSettingsStore().theme
    }
  },
  watch: {
    defaultTheme: {
      handler: function(val) {
        this.theme = val
      },
      immediate: true
    },
    theme(val) {
      this.setTheme(val)
    }
  },
  created() {
    if (this.defaultTheme !== ORIGINAL_THEME) {
      this.setTheme(this.defaultTheme)
    }
  },
  methods: {
    setTheme(val) {
      if (typeof val !== 'string') return
      const theme = val || ORIGINAL_THEME
      const el = document.documentElement
      el.style.setProperty('--el-color-primary', theme)
      for (let i = 1; i <= 9; i++) {
        el.style.setProperty(`--el-color-primary-light-${i}`, this.mix(theme, '#ffffff', i / 10))
      }
      el.style.setProperty('--el-color-primary-dark-2', this.mix(theme, '#000000', 0.2))
      this.$emit('change', val)
    },
    mix(color1, color2, weight) {
      const c1 = this.hexToRgb(color1)
      const c2 = this.hexToRgb(color2)
      if (!c1 || !c2) return color1
      const r = Math.round(c1[0] * (1 - weight) + c2[0] * weight)
      const g = Math.round(c1[1] * (1 - weight) + c2[1] * weight)
      const b = Math.round(c1[2] * (1 - weight) + c2[2] * weight)
      return `#${[r, g, b].map(v => v.toString(16).padStart(2, '0')).join('')}`
    },
    hexToRgb(color) {
      const value = color.replace('#', '')
      if (value.length !== 6) return null
      return [
        parseInt(value.slice(0, 2), 16),
        parseInt(value.slice(2, 4), 16),
        parseInt(value.slice(4, 6), 16)
      ]
    }
  }
}
</script>

<style>
.theme-message,
.theme-picker-dropdown {
  z-index: 99999 !important;
}

.theme-picker .el-color-picker__trigger {
  height: 26px !important;
  width: 26px !important;
  padding: 2px;
}

.theme-picker-dropdown .el-color-dropdown__link-btn {
  display: none;
}
</style>
