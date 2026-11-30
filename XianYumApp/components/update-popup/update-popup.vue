<template>
  <view class="mask flex-center" v-if="showPopup">
    <view class="content botton-radius" @click.stop>
      <!-- 顶部背景图和标题 -->
      <view class="content-top">
        <text class="content-top-text">✨ 新鲜版本出炉啦</text>
        <!-- 替换为你提供的顶部背景图路径 -->
        <image class="content-top-bg" width="100%" height="100%" src="/static/images/update/bg_top.png"></image>
      </view>

      <!-- 头部间距 -->
      <view class="content-header"></view>

      <!-- 主体内容 -->
      <view class="content-body">
        <!-- 版本标题 -->
        <view class="title">
          <text>发现新版本</text>
          <text class="content-body-version">v{{ updateInfo.version }}</text>
        </view>

        <!-- 更新日志区域：内容少时自适应高度，内容多时滚动 -->
        <view class="body">
          <view class="box-des" :style="{ height: logBoxHeight }">
            <text v-for="(item, index) in updateLogList" :key="index" class="log-item">• {{ item }}</text>
          </view>
        </view>

        <!-- 下载进度 -->
        <view class="progress-box flex-column" v-if="showProgress">
          <wd-progress
              custom-class="progress"
              :percentage="Math.round(downloadProgress)"
              color="#3DA7FF"
              :duration="0"
              :percent-position="{ align: 'right', type: 'inner' }"
          />
          <view style="width: 100%; font-size: 28rpx; display: flex; justify-content: space-around">
            <text>安装包下载中，请稍后</text>
            <text>({{ downloadedSize }}/{{ packageFileSize }}M)</text>
          </view>
        </view>

        <!-- 操作按钮 -->
        <view class="footer flex-center" v-if="!showProgress">
          <view class="content-button cancel-btn" v-if="!isForceUpdate" @click="closePopup">
            <text>稍后更新</text>
          </view>
          <view class="content-button confirm-btn" @click="startUpdate">
            <text>{{ isForceUpdate ? '立即更新' : '前往更新' }}</text>
          </view>
        </view>
      </view>

      <!-- 关闭按钮 -->
      <image v-if="!isForceUpdate" class="close-img" src="/static/images/update/app_update_close.png"
      @click.stop="closePopup"></image>
    </view>
  </view>
</template>

<script setup>
import { ref, computed } from 'vue'

const props = defineProps({
  updateInfo: {
    type: Object,
    required: true
  },
  showPopup: {
    type: Boolean,
    default: false
  },
  forceInstall: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['close'])

const showProgress = ref(false) // 是否显示下载进度
const downloadProgress = ref(0) // 下载进度百分比
const packageUrl = ref('') // 更新包下载地址
const downloadedSize = ref(0) // 已下载大小
const packageFileSize = ref(0) // 包总大小

// 是否强制更新
const isForceUpdate = computed(() => {
  return props.updateInfo.isForceUpdate === 0;
})

// 格式化更新日志为数组
const updateLogList = computed(() => {
  if (!props.updateInfo.updateLog) return ['优化体验，提升稳定性'];
  // 将换行符分割成数组
  return props.updateInfo.updateLog.split(/[\n\r]/).filter(item => item.trim());
})

// 按日志行数动态计算日志区高度（超过上限后由 CSS max-height 接管并滚动）
const LOG_LINE_HEIGHT = 34 // 与 .box-des 的 line-height 保持一致（rpx）
const LOG_ITEM_GAP = 2 // 与 .log-item 的 margin-bottom 保持一致（rpx）
const CHARS_PER_LINE = 20 // 24rpx 字号下每行大约可容纳的字符数

const logBoxHeight = computed(() => {
  const list = updateLogList.value
  if (!list.length) return '0rpx'
  // 长文本按每行字符数估算折行后的实际行数
  const lineCount = list.reduce((total, item) => {
    const len = Array.from(`• ${item}`).length
    return total + Math.max(1, Math.ceil(len / CHARS_PER_LINE))
  }, 0)
  const height = lineCount * LOG_LINE_HEIGHT + (list.length - 1) * LOG_ITEM_GAP
  return `${height}rpx`
})

// 关闭弹窗
function closePopup() {
  emit('close');
}

// 点击遮罩层（强制更新时不关闭）
function handleMaskClick() {
  if (!isForceUpdate.value) {
    closePopup();
  }
}

// 初始化下载地址
function initPackageUrl() {
  if (props.updateInfo.fileInfo && props.updateInfo.fileInfo.fileUrl) {
    packageUrl.value = props.updateInfo.fileInfo.fileUrl;
    return true;
  } else {
    uni.showToast({
      title: '更新包地址为空',
      icon: 'none'
    });
    return false;
  }
}

// 开始更新
function startUpdate() {
  // 初始化下载地址
  if (!initPackageUrl()) return;

  // 显示进度条
  showProgress.value = true;
  downloadProgress.value = 0;

  // 开始下载更新包
  downloadPackage();
}

// 下载更新包
function downloadPackage() {
  const downloadTask = uni.downloadFile({
    url: packageUrl.value,
    success: (res) => {
      showProgress.value = false;

      if (res.statusCode === 200) {
        // 下载成功，安装更新包
        installPackage(res.tempFilePath);
      } else {
        handleUpdateError('更新包下载失败');
      }
    },
    fail: (err) => {
      showProgress.value = false;
      handleUpdateError(`下载失败：${err.errMsg}`);
    }
  });

  // 监听下载进度
  downloadTask.onProgressUpdate((progress) => {
    downloadProgress.value = progress.progress;
    // 计算文件大小
    downloadedSize.value = (progress.totalBytesWritten / Math.pow(1024, 2)).toFixed(2);
    packageFileSize.value = (progress.totalBytesExpectedToWrite / Math.pow(1024, 2)).toFixed(2);
  });
}

// 安装更新包
function installPackage(tempFilePath) {
  uni.showLoading({
    title: '安装中...',
    mask: true
  });

  const packageType = props.updateInfo.packageType;
  const forceUpdate = isForceUpdate.value;
  const installOptions = { force: props.forceInstall };

  // WGT热更新包安装
  if (packageType === 1) {
    plus.runtime.install(
        tempFilePath,
        installOptions,
        () => {
          uni.hideLoading();
          uni.showToast({
            title: '重启中',
            icon: 'success'
          });
          setTimeout(() => {
            plus.runtime.restart();
          }, 1500);
        },
        (err) => {
          uni.hideLoading();
          handleUpdateError(`安装失败：${err.message}`);
        }
    );
  }
  // APK整包安装
  else if (packageType === 2) {
    plus.runtime.install(
        tempFilePath,
        installOptions,
        () => {
          uni.hideLoading();
          uni.showToast({
            title: '安装包已准备好',
            icon: 'success'
          });
          // 非强制更新：关闭弹窗
          if (!forceUpdate) {
            closePopup();
          }
        },
        (err) => {
          uni.hideLoading();
          handleUpdateError(`安装失败：${err.message}`);
        }
    );
  }
}

// 处理更新错误
function handleUpdateError(msg) {
  uni.showModal({
    title: '更新失败',
    content: msg,
    showCancel: !isForceUpdate.value,
    confirmText: '重新更新',
    success: (res) => {
      if (res.confirm) {
        startUpdate();
      } else if (!isForceUpdate.value) {
        closePopup();
      }
    }
  });
}
</script>

<style scoped>
page {
  background: transparent;
}

.flex-center {
  display: flex;
  justify-content: center;
  align-items: center;
}

/* 遮罩层 */
.mask {
  position: fixed;
  left: 0;
  top: 0;
  right: 0;
  bottom: 0;
  background-color: rgba(0, 0, 0, 0.65);
  z-index: 9999;
}

.botton-radius {
  border-bottom-left-radius: 30rpx;
  border-bottom-right-radius: 30rpx;
}

/* 弹窗容器 */
.content {
  position: relative;
  top: 0;
  width: 600rpx;
  background-color: #fff;
  box-sizing: border-box;
  padding: 0 50rpx;
  font-family: Source Han Sans CN;
}

/* 顶部区域 */
.content-top {
  position: absolute;
  top: -195rpx;
  left: 0;
  width: 600rpx;
  height: 270rpx;
}

.content-top-text {
  font-size: 45rpx;
  font-weight: bold;
  color: #f8f8fa;
  position: absolute;
  top: 120rpx;
  left: 50rpx;
  z-index: 1;
}

.content-top-bg {
  top: 0;
  width: 100%;
  height: 100%;
}

.content-header {
  height: 70rpx;
}

/* 主体内容 */
.content-body {
  width: 100%;
}

.title {
  display: flex;
  align-items: center;
  font-size: 33rpx;
  font-weight: bold;
  color: #3da7ff;
  line-height: 38px;
}

.content-body-version {
  color: #fff;
  font-size: 22rpx;
  line-height: 1;
  margin-left: 12rpx;
  padding: 4rpx 14rpx;
  border-radius: 8rpx;
  background: #50aefd;
}

/* 更新日志区域 */
.body {
  width: 100%;
  margin-top: 20rpx;
}

.box-des {
  box-sizing: border-box;
  padding: 0 10rpx;
  text-align: left;
  max-height: 45vh; /* 兜底：超过屏幕安全高度时内部滚动 */
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
  font-size: 24rpx;
  color: #333333;
  line-height: 34rpx;
}

.log-item {
  display: block;
  margin-bottom: 2rpx;
  word-break: break-all;
  white-space: pre-wrap;
}

/* 进度条区域 */
.progress-box {
  width: 100%;
}

.flex-column {
  display: flex;
  flex-direction: column;
  align-items: center;
}

:deep(.progress) {
  width: 90%;
  height: 40rpx;
}

/* 底部按钮区域 */
.footer {
  height: 150rpx;
  display: flex;
  align-items: center;
  justify-content: space-around;
}

/* 按钮样式 */
.content-button {
  text-align: center;
  flex: 1;
  font-size: 30rpx;
  font-weight: 400;
  border-radius: 40rpx;
  margin: 0 18rpx;
  height: 80rpx;
  line-height: 80rpx;
  display: flex;
  justify-content: center;
  align-items: center;
}

.cancel-btn {
  background: #f5f5f5;
  color: #666666;
}

.confirm-btn {
  background: linear-gradient(to right, #1785ff, #3da7ff);
  color: #ffffff;
}

/* 关闭按钮 */
.close-img {
  width: 70rpx;
  height: 70rpx;
  z-index: 1000;
  position: absolute;
  bottom: -120rpx;
  left: calc(50% - 70rpx / 2);
}
</style>
