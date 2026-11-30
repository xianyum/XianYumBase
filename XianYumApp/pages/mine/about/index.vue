<template>
  <view class="about-container">
    <view class="header-section">
      <image style="width: 150rpx;height: 150rpx;" src="/static/logo.png" mode="widthFix">
      </image>
      <text class="about-title">XianYum移动端</text>
    </view>

    <view class="content-section">
      <wd-cell-group custom-class="about-group">
        <wd-cell title="版本信息" :value="'v' + version" />
        <wd-cell title="官方邮箱" value="80616059@qq.com" border />
        <wd-cell title="联系我们" value="Wechat:80616059" border />
        <wd-cell title="公司网站" :value="url" is-link border @click="openSite" />
      </wd-cell-group>
    </view>

    <view class="copyright">
      <view>Copyright &copy; 2026 xianyum.cn All Rights Reserved.</view>
    </view>

    <wd-dialog />
  </view>
</template>

<script setup>
  import { ref } from 'vue'
  import { onShow } from '@dcloudio/uni-app'
  import { useDialog } from '@/uni_modules/wot-ui/components/wd-dialog'

  const url = getApp().globalData.config.appInfo.site_url
  const version = ref('')
  const dialog = useDialog()

  /**
   * 根据运行环境获取对应版本号
   */
  function getVersion() {
    const appBaseInfo = uni.getAppBaseInfo()

    // App端（注意条件编译指令是APP-PLUS，不是APP）
    // #ifdef APP-PLUS
    // 优先使用应用资源版本号覆盖初始值
    if (appBaseInfo.appWgtVersion) {
      version.value = appBaseInfo.appWgtVersion
    }
    // #endif

    // H5端
    // #ifdef H5
    version.value = appBaseInfo['appVersion'] || version.value
    // #endif
  }

  // 打开公司网站（保留原 uni-link 的多端打开逻辑）
  function openSite() {
    const href = url
    // #ifdef APP-PLUS
    plus.runtime.openURL(href)
    // #endif
    // #ifdef H5
    window.open(href)
    // #endif
    // #ifdef MP
    uni.setClipboardData({
      data: href
    })
    dialog.alert({
      msg: '已自动复制网址，请在手机浏览器里粘贴该网址'
    }).catch(() => {})
    // #endif
  }

  onShow(() => {
    getVersion()
  })
</script>

<style lang="scss" scoped>
  page {
    background-color: #f8f8f8;
  }

  .copyright {
    margin-top: 60rpx;
    padding: 0 40rpx 40rpx;
    text-align: center;
    font-size: 22rpx;
    line-height: 1.8;
    color: #b0b6c3;
  }

  .header-section {
    display: flex;
    padding: 30rpx 0 0;
    flex-direction: column;
    align-items: center;
    text-align: center;
  }

  .content-section {
    margin: 15px;

    :deep(.about-group) {
      border-radius: 28rpx;
      overflow: hidden;
      box-shadow: 0 8rpx 30rpx rgba(23, 43, 99, 0.05);
    }

    :deep(.wd-cell) {
      padding: 24rpx 30rpx;
    }

    :deep(.wd-cell__title) {
      font-size: 27rpx;
      color: #2b3240;
    }

    :deep(.wd-cell__left) {
      flex: 0 0 auto;
      margin-right: 24rpx;
    }

    :deep(.wd-cell__right) {
      flex: 1;
    }

    :deep(.wd-cell__value) {
      font-size: 26rpx;
      color: #8a93a6;
      white-space: nowrap;
    }
  }

  .about-title {
    display: block;
    padding: 8px 0;
    font-size: 18px;
    font-weight: bold;
    color: #333;
  }
</style>
