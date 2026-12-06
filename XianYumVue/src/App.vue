<template>
  <el-config-provider :size="size">
    <div id="app">
      <router-view />
      <theme-picker style="display: none" />
    </div>
  </el-config-provider>
</template>

<script>
import ThemePicker from "@/components/ThemePicker";
import { useAppStore } from '@/store/modules/app'

export default {
  name: "App",
  components: { ThemePicker },
  computed: {
    size() {
      const size = useAppStore().size
      if (size === 'medium') return 'default'
      if (size === 'mini') return 'small'
      return size || 'default'
    }
  }
};
</script>
