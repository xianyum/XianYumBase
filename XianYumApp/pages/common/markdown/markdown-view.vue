<template>
  <view class="page-box">
    <zero-markdown-view
        :markdown="content"
        :aiMode="true"
        themeColor="#cb28f8"
    />
  </view>
</template>

<script setup>
import { getCurrentInstance, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'

const { proxy } = getCurrentInstance()

const title = ref('')
const content = ref('')

function decodeQuery(value) {
  if (!value) return ''
  try {
    return decodeURIComponent(value)
  } catch (e) {
    return value
  }
}

onLoad((options) => {
  title.value = options.markdownTitle || 'Markdown浏览'
  // 来源页面用 encodeURIComponent 传参，App 端部分基座拿到的仍是编码后的原文，这里兜底解码
  content.value = decodeQuery(options.markdownContent)

  // 设置导航标题
  proxy.$setPageTitle(title.value)
})
</script>

<style scoped lang="scss">
.page-box {
  padding: 20rpx;
  min-height: 100vh;
  background: #f5f7fa;
}
</style>
