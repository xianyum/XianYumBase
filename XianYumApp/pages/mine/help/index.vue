<template>
  <view class="help-container">
    <view v-for="(item, findex) in list" :key="findex" :title="item.title" class="list-title">
      <view class="text-title">
        <wd-icon :name="item.icon" size="16" custom-class="title-icon" />
        <text>{{ item.title }}</text>
      </view>
      <view class="childList">
        <view v-for="(child, zindex) in item.childList" :key="zindex" class="question" hover-class="hover"
          @click="handleText(child)">
          <view class="text-item">{{ child.title }}</view>
          <view class="line" v-if="zindex !== item.childList.length - 1"></view>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import tab from '@/plugins/tab'

const list = ref([{
  icon: 'user',
  title: '网站问题',
  childList: [{
    title: '后台地址访问地址？',
    content: 'https://base.xianyum.cn'
  }]
},
{
  icon: 'question',
  title: '其他问题',
  childList: [{
    title: '如何退出登录？',
    content: '请点击[我的] - [退出登录]即可退出登录',
  }, {
    title: '如何修改用户头像？',
    content: '请点击[我的] - [选择头像] - [点击提交]即可更换用户头像',
  }, {
    title: '如何修改登录密码？',
    content: '请点击[我的] - [修改密码]即可修改登录密码',
  }]
}])

function handleText(item) {
  tab.navigateTo(`/pages/common/textview/index?title=${item.title}&content=${item.content}`)
}
</script>

<style lang="scss" scoped>
  :deep(.title-icon) {
    font-size: 16px;
    margin-right: 10rpx;
  }

  page {
    background-color: #f8f8f8;
  }

  .help-container {
    margin-bottom: 100rpx;
    padding: 30rpx;
  }

  .list-title {
    margin-bottom: 30rpx;
  }

  .childList {
    background: #ffffff;
    box-shadow: 0px 0px 10rpx rgba(193, 193, 193, 0.2);
    border-radius: 16rpx;
    margin-top: 10rpx;
  }

  .line {
    width: 100%;
    height: 1rpx;
    background-color: #F5F5F5;
  }

  .text-title {
    color: #303133;
    font-size: 32rpx;
    font-weight: bold;
    margin-left: 10rpx;
  }

  .text-item {
    font-size: 28rpx;
    padding: 24rpx;
  }

  .question {
    color: #606266;
    font-size: 28rpx;
  }
</style>
