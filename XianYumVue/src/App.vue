<template>
  <el-config-provider :size="size">
    <div id="app">
      <router-view />
      <theme-picker style="display: none" />
    </div>
  </el-config-provider>
</template>

<script setup>
import { computed } from 'vue'
import ThemePicker from "@/components/ThemePicker"
import { useAppStore } from '@/store/modules/app'

defineOptions({ name: 'App' })

const size = computed(() => {
  const sizeValue = useAppStore().size
  if (sizeValue === 'medium') return 'default'
  if (sizeValue === 'mini') return 'small'
  return sizeValue || 'default'
})
</script>
