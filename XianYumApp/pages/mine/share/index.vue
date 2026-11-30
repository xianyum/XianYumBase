<template>
  <view class="share-page">
    <!-- 应用信息 -->
    <view class="app-header">
      <image class="logo" src="/static/logo.png" mode="aspectFit"></image>
      <text class="app-name">XianYumApp</text>
      <text class="app-slogan">XianYum · 一站式服务平台</text>
      <view class="version-pill">v{{ appVersion }}</view>
    </view>

    <!-- 下载二维码 -->
    <view class="qr-section">
      <text class="qr-title">扫码下载体验</text>
      <text class="qr-subtitle">使用手机相机或扫码工具扫描</text>
      <view class="qr-tile">
        <wd-qr-code
            :text="downLoadUrl"
            :size="200"
            correct-level="H"
            :margin="10"
            logo="/static/logo.png"
            :logo-width="40"
            :logo-height="40"
            custom-class="qrcode-component"
        />
      </view>
      <view class="qr-meta" v-if="expireTime">
        <wd-icon name="info-circle" :size="13" color="#9aa4b8" />
        <text>有效期至 {{ formatTime(expireTime) }}</text>
      </view>
    </view>

    <!-- 应用功能 -->
    <view class="feature-card">
      <view class="panel-head">
        <view class="panel-bar"></view>
        <text class="panel-title">热门功能</text>
      </view>
      <view class="feature-row">
        <view class="feature-item" v-for="item in features" :key="item.name">
          <view class="feature-icon" :style="{ backgroundColor: item.bgColor }">
            <wd-icon class-prefix="icon" :name="item.icon" :size="22" color="#ffffff" custom-class="feature-iconfont" />
          </view>
          <text class="feature-name">{{ item.name }}</text>
        </view>
      </view>
    </view>

    <view class="platform-note">
      <view class="note-line"></view>
      <text>支持 iOS / Android / H5 / 小程序</text>
      <view class="note-line"></view>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { getLastApkApp as fetchLastApkApp } from '@/api/app/appVersionControl'
import { getMenuClickRank } from '@/api/system/menu/menu'
import { getToken } from '@/utils/auth'
import { formatTime } from '@/utils/dateFormat.js'

const downLoadUrl = ref('')
const appVersion = ref('v1.0.0')
const expireTime = ref(undefined)
// 默认展示四个真实菜单，登录后会用首页常用功能的数据覆盖
const features = ref([
  { name: '行驶记录', icon: 'hangshijilu', bgColor: '#5b8cff' },
  { name: 'API密钥', icon: 'api-key', bgColor: '#7c5cff' },
  { name: '在线用户', icon: 'zaixianyonghu', bgColor: '#34c77b' },
  { name: '操作日志', icon: 'caozuorizhi', bgColor: '#ff9f43' }
])

// 后端图标可能携带 icon- 前缀，统一转成 iconfont 的类名后缀
function toIconName(icon) {
  return icon ? String(icon).replace(/^icon-/, '') : ''
}

async function getFeatures() {
  // 未登录（如外部扫码打开分享页）时直接使用默认功能，避免触发登录过期弹窗
  if (!getToken()) return
  try {
    const res = await getMenuClickRank()
    if (res.code === 200 && res.data && res.data.length) {
      features.value = res.data.slice(0, 4).map(item => ({
        name: item.menuName,
        icon: toIconName(item.icon) || 'app',
        bgColor: item.iconBgColor || '#607d8b'
      }))
    }
  } catch (e) {
    // 未登录或接口异常时保留默认功能
  }
}

function getLastApkApp() {
  const appBaseInfo = uni.getAppBaseInfo()
  // #ifdef APP-PLUS
  appVersion.value = appBaseInfo.appWgtVersion
  // #endif

  // #ifdef H5
  // official: getAppBaseInfo().appVersion 仍有效，HBuilderX 误按 getSystemInfoSync 的废弃字段划线，用中括号取值规避提示
  appVersion.value = appBaseInfo['appVersion']
  // #endif

  fetchLastApkApp().then(res => {
    downLoadUrl.value = res.data.fileInfo.fileUrl
    expireTime.value = res.data.fileInfo.expireTime
  })
}

onLoad((options) => {
  getLastApkApp()
  getFeatures()
})
</script>

<style lang="scss">
page {
  background-color: #f4f6fb;
}
</style>

<style lang="scss" scoped>
.share-page {
  min-height: 100vh;
  padding: 56rpx 30rpx 60rpx;
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
  align-items: center;
  background: linear-gradient(180deg, #e9effc 0%, #f4f6fb 42%, #f4f6fb 100%);
}

// 应用信息
.app-header {
  display: flex;
  flex-direction: column;
  align-items: center;
  margin-bottom: 44rpx;

  .logo {
    width: 120rpx;
    height: 120rpx;
    border-radius: 28rpx;
    border: 3rpx solid rgba(255, 255, 255, 0.9);
    box-shadow: 0 10rpx 24rpx rgba(23, 43, 99, 0.12);
  }

  .app-name {
    margin-top: 24rpx;
    font-size: 42rpx;
    font-weight: 700;
    color: #1f2430;
    letter-spacing: 1rpx;
  }

  .app-slogan {
    margin-top: 8rpx;
    font-size: 24rpx;
    color: #8a93a6;
  }

  .version-pill {
    margin-top: 18rpx;
    padding: 4rpx 18rpx;
    border-radius: 20rpx;
    background: rgba(79, 124, 255, 0.08);
    color: #4f7cff;
    font-size: 22rpx;
  }
}

// 二维码
.qr-section {
  width: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;

  .qr-title {
    font-size: 30rpx;
    font-weight: 600;
    color: #1f2430;
  }

  .qr-subtitle {
    margin-top: 8rpx;
    font-size: 23rpx;
    color: #9aa4b8;
  }

  .qr-tile {
    margin-top: 28rpx;
    padding: 16rpx;
    background: #ffffff;
    border-radius: 24rpx;
    box-shadow: 0 8rpx 24rpx rgba(23, 43, 99, 0.07);
    display: flex;
    align-items: center;
    justify-content: center;
  }

  :deep(.qrcode-component) {
    display: flex;
    align-items: center;
    justify-content: center;
  }

  .qr-meta {
    margin-top: 24rpx;
    display: flex;
    align-items: center;

    text {
      margin-left: 8rpx;
      font-size: 22rpx;
      color: #9aa4b8;
    }
  }
}

// 应用功能
.feature-card {
  width: 100%;
  margin-top: 28rpx;
  padding: 32rpx;
  background: #ffffff;
  border-radius: 32rpx;
  border: 1rpx solid #eef1f7;
  box-shadow: 0 6rpx 24rpx rgba(23, 43, 99, 0.04);

  .panel-head {
    display: flex;
    align-items: center;
  }

  .panel-bar {
    width: 6rpx;
    height: 26rpx;
    border-radius: 3rpx;
    background: linear-gradient(180deg, #4f7cff, #7c5cff);
    margin-right: 12rpx;
  }

  .panel-title {
    font-size: 28rpx;
    font-weight: 600;
    color: #1f2430;
  }

  .feature-row {
    display: flex;
    margin-top: 28rpx;
  }

  .feature-item {
    flex: 1;
    display: flex;
    flex-direction: column;
    align-items: center;
  }

  .feature-icon {
    width: 72rpx;
    height: 72rpx;
    border-radius: 22rpx;
    display: flex;
    align-items: center;
    justify-content: center;
  }

  // wd-icon 默认使用 wd-icons 字体，这里覆盖为项目 iconfont
  :deep(.feature-iconfont) {
    font-family: 'iconfont' !important;
  }

  .feature-name {
    margin-top: 14rpx;
    font-size: 23rpx;
    line-height: 1.3;
    text-align: center;
    color: #5b6478;
  }
}

.platform-note {
  display: flex;
  align-items: center;
  margin-top: 32rpx;

  text {
    font-size: 22rpx;
    color: #a3abbb;
  }

  .note-line {
    width: 40rpx;
    height: 1rpx;
    background: #dfe4ee;
    margin: 0 16rpx;
  }
}
</style>
