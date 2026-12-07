<template>
  <div v-loading="loading" :style="'height:' + height">
    <iframe
      :src="src"
      frameborder="no"
      style="width: 100%; height: 100%"
      scrolling="auto"
    />
  </div>
</template>
<script setup>
import { ref, onMounted, onBeforeUnmount } from 'vue'

defineProps({
  src: {
    type: String,
    required: true
  }
})

const height = ref(document.documentElement.clientHeight - 94.5 + 'px;')
const loading = ref(true)

let timer = null
let resizeHandler = null

onMounted(() => {
  timer = setTimeout(() => {
    loading.value = false
  }, 300)
  resizeHandler = function temp() {
    height.value = document.documentElement.clientHeight - 94.5 + 'px;'
  }
  window.onresize = resizeHandler
})

onBeforeUnmount(() => {
  clearTimeout(timer)
  if (window.onresize === resizeHandler) {
    window.onresize = null
  }
})
</script>
