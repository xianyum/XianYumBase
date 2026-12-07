<template>
  <div>
    <svg-icon :icon-class="isFullscreen?'exit-fullscreen':'fullscreen'" @click="click" />
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount } from 'vue'
import screenfull from 'screenfull'
import { ElMessage } from 'element-plus'

defineOptions({ name: 'Screenfull' })

const isFullscreen = ref(false)

onMounted(() => {
  init()
})

onBeforeUnmount(() => {
  destroy()
})

function click() {
  if (!screenfull.isEnabled) {
    ElMessage({ message: '你的浏览器不支持全屏', type: 'warning' })
    return false
  }
  screenfull.toggle()
}

function change() {
  isFullscreen.value = screenfull.isFullscreen
}

function init() {
  if (screenfull.isEnabled) {
    screenfull.on('change', change)
  }
}

function destroy() {
  if (screenfull.isEnabled) {
    screenfull.off('change', change)
  }
}
</script>

<style scoped>
.screenfull-svg {
  display: inline-block;
  cursor: pointer;
  fill: #5a5e66;;
  width: 20px;
  height: 20px;
  vertical-align: 10px;
}
</style>
