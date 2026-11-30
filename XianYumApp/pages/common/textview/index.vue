<template>
  <view>
    <wd-card :title="title" custom-class="view-title">
      <text class="view-content">{{ content }}</text>
    </wd-card>
  </view>
</template>

<script setup>
import { getCurrentInstance, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'

const { proxy } = getCurrentInstance()

const title = ref('')
const content = ref('')

onLoad((options) => {
  title.value = options.title
  content.value = options.content
  proxy.$setPageTitle(options.title)
})
</script>

<style scoped>
page {
  background-color: #ffffff;
}

:deep(.wd-card.view-title) {
  margin: 10px;
  padding: 0 8px;
  border-radius: 4px;
  background-color: #fff;
  box-shadow: none;
}

:deep(.view-title .wd-card__title) {
  padding: 10px;
  border-bottom: 1px solid #eee;
}

:deep(.view-title .wd-card__title-text) {
  font-size: 15px;
  font-weight: bold;
  color: #333;
}

:deep(.view-title .wd-card__content) {
  padding: 10px;
}

.view-content {
  font-size: 26rpx;
  padding: 12px 5px 0;
  color: #333;
  line-height: 24px;
  font-weight: normal;
}
</style>
