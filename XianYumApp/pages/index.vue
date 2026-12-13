<template>
  <view
      class="index-container"
      :class="{ 'page-locked': pageLocked }"
      :style="pageLocked ? { top: -lockedScrollTop + 'px' } : {}"
  >
    <view class="header" :style="{ paddingTop: (statusBarHeight + 10) + 'px' }">
      <view class="header-bg">
        <view class="blob blob-1"></view>
        <view class="blob blob-2"></view>
        <view class="blob blob-3"></view>
      </view>
      <view class="header-content">
        <view class="welcome">
          <text class="greeting">{{ greeting }} 👋</text>
          <text class="username">{{ user.nickName || user.username || '未登录' }}</text>
          <text class="today-date">{{ currentDate }}</text>
        </view>
        <view class="avatar-wrapper" @tap="handleToInfo">
          <image class="avatar" :src="avatarSrc" mode="aspectFill"></image>
          <view class="avatar-ring"></view>
        </view>
      </view>
    </view>

    <view class="overview-card">
      <view class="overview-item" v-for="(item, index) in overviewData" :key="index">
        <text class="item-value">{{ formatNumber(item.value) }}</text>
        <text class="item-label">{{ item.label }}</text>
      </view>
    </view>

    <view class="quick-actions">
      <view class="section-header">
        <view class="section-title-wrap">
          <view class="title-bar"></view>
          <text class="section-title">快捷功能</text>
        </view>
        <text class="section-sub">常用菜单直达</text>
      </view>
      <view class="action-grid">
        <view class="action-item" v-for="(item, index) in quickActions" :key="index" @tap="handleQuickAction(item)">
          <view class="icon-box" :style="{ backgroundColor: item.bgColor || defaultBgColor }">
            <wd-icon class-prefix="icon" :name="toIconName(item.icon)" size="26" color="#fff" custom-class="home-icon" />
          </view>
          <text class="action-name">{{ item.name }}</text>
        </view>
        <view class="action-item placeholder" v-if="quickActions.length === 0">
          <view class="icon-box empty-box">
            <wd-icon name="question" size="26" color="#c0c4cc" />
          </view>
          <text class="action-name">暂无数据</text>
        </view>
      </view>
    </view>

    <view class="version-section">
      <view class="section-header">
        <view class="section-title-wrap">
          <view class="title-bar"></view>
          <text class="section-title">版本动态</text>
        </view>
        <text class="section-sub">左右滑动切换</text>
      </view>
      <scroll-view
          class="version-swipe-container"
          scroll-x="true"
          @touchstart="handleTouchStart"
          @touchend="handleTouchEnd"
          scroll-with-animation="true"
          show-scrollbar="false"
          :style="{ pointerEvents: loading ? 'none' : 'auto' }"
      >
        <view class="version-swipe-content">
          <view class="version-list">
            <view
                class="version-item"
                v-for="(item, index) in versionList"
                :key="index"
                @tap="showVersionDetail(item)"
            >
              <view class="version-dot"></view>
              <view class="version-main">
                <view class="version-header">
                  <text class="version-title">{{ item.updateTitle }}</text>
                  <view class="version-badge">
                    <wd-icon name="right" size="12" color="#409eff" />
                  </view>
                </view>
                <view class="version-meta">
                  <view class="meta-item">
                    <wd-icon name="calendar-line" size="12" color="#909399" />
                    <text>{{ formatTime(item.createTime) }}</text>
                  </view>
                </view>
              </view>
            </view>

            <view class="load-more" v-if="loading">
              <wd-loadmore state="loading" />
            </view>

            <view class="no-more" v-if="!loading && pageNum >= totalPage && versionList.length > 0">
              <view class="divider-line"></view>
              <text>已加载全部版本</text>
              <view class="divider-line"></view>
            </view>

            <view class="no-data" v-if="versionList.length === 0 && !loading">
              <image class="no-data-icon" src="https://a0ai.marscode.cn/api/ide/v1/text_to_image?prompt=no%20data%20empty%20state%20illustration%20minimalist%20soft%20colors&image_size=square" mode="aspectFit"></image>
              <text class="no-data-text">暂无版本更新记录</text>
            </view>

            <view class="page-indicator" v-if="total > 0 && !loading">
              <view class="indicator-dots">
                <view
                    class="indicator-dot"
                    :class="{ active: i === pageNum}"
                    v-for="i in totalPage"
                    :key="i"
                ></view>
              </view>
              <text class="indicator-text">{{ pageNum }} / {{ totalPage }}</text>
            </view>

          </view>
        </view>
      </scroll-view>
    </view>

    <wd-popup v-model="versionPopupVisible" position="bottom" :z-index="999" custom-class="version-popup">
      <view class="version-detail-sheet" @touchmove.stop="handlePopupTouch">
        <view class="sheet-handle"></view>

        <view class="sheet-header">
          <view class="sheet-title-row">
            <view class="sheet-icon-box">
              <wd-icon name="info-circle" size="20" color="#fff" />
            </view>
            <view class="sheet-title-wrap">
              <text class="sheet-title">{{ currentVersion.updateTitle || '版本详情' }}</text>
              <text class="sheet-sub">{{ formatTime(currentVersion.createTime) }}</text>
            </view>
            <view class="sheet-version">v{{ currentVersion.version }}</view>
          </view>
          <view class="sheet-tags">
            <text class="tag">{{ currentVersion.packageType === 1 ? 'WGT包' : 'APK包' }}</text>
            <text class="tag warn" v-if="currentVersion.isForceUpdate === 0">强制更新</text>
            <text class="tag normal" v-else>普通更新</text>
          </view>
        </view>

        <scroll-view class="sheet-content" scroll-y="true">
          <view class="log-block">
            <view class="log-block-header">
              <view class="log-block-bar"></view>
              <text class="log-block-title">更新日志</text>
              <text class="log-block-count">{{ formatUpdateLog(currentVersion.updateLog).length }} 项</text>
            </view>
            <view class="log-list">
              <view class="log-line" v-for="(line, idx) in formatUpdateLog(currentVersion.updateLog)" :key="idx">
                <view class="log-dot"></view>
                <text class="log-text">{{ line }}</text>
              </view>
            </view>
          </view>
        </scroll-view>

        <view class="sheet-footer">
          <wd-button custom-class="close-btn" block @click="closeVersionPopup">知道了</wd-button>
        </view>
      </view>
    </wd-popup>

    <UpdatePopup
        :updateInfo="updateInfo"
        :showPopup="showUpdatePopup"
        @close="showUpdatePopup = false"
    />

    <wd-toast />
  </view>
</template>

<script setup>
import { ref, computed, watch, nextTick } from 'vue'
import { onLoad, onShow, onPullDownRefresh, onPageScroll } from '@dcloudio/uni-app'
import { useToast } from '@/uni_modules/wot-ui/components/wd-toast'
import tab from '@/plugins/tab'
import {getUserProfile} from "@/api/system/user";
import defaultAvatar from '@/static/images/profile.jpg'
import {getMsgStatsOverview} from "@/api/message/monitor"
import {getJobLogCount} from "@/api/job/jobLog"
import {getOperLogCount} from "@/api/monitor/operlog"
import { queryMqttTotalCount} from '@/api/iot/fish'
import UpdatePopup from '@/components/update-popup/update-popup.vue';
import {getLastAppVersion, getAppVersionControlPage} from "@/api/app/appVersionControl";
import {getMenuClickRank, reportMenuClick} from "@/api/system/menu/menu";

const toast = useToast()

const avatarSrc = ref('')
const statusBarHeight = ref(0)
const user = ref({})
const showUpdatePopup = ref(false)
const updateInfo = ref({})
const overviewData = ref([
  { label: '操作日志', value: 0 },
  { label: 'IOT上报', value: 0 },
  { label: '消息发送', value: 0 },
  { label: '任务调度', value: 0 },
])
const quickActions = ref([])
const defaultBgColor = '#607d8b'
const versionList = ref([])
const pageNum = ref(1)
const pageSize = ref(5)
const total = ref(0)
const totalPage = ref(0)
const loading = ref(false)
const touchStartX = ref(0)
const touchEndX = ref(0)
const swipeThreshold = ref(50)
const currentVersion = ref({})
const pageLocked = ref(false)
const pageScrollTop = ref(0)
const lockedScrollTop = ref(0)
const versionPopupVisible = ref(false)

const greeting = computed(() => {
  const hour = new Date().getHours()
  if (hour < 6) return '凌晨好'
  if (hour < 9) return '早上好'
  if (hour < 12) return '上午好'
  if (hour < 14) return '中午好'
  if (hour < 17) return '下午好'
  if (hour < 19) return '傍晚好'
  return '晚上好'
})

const currentDate = computed(() => {
  const now = new Date()
  const month = now.getMonth() + 1
  const day = now.getDate()
  const weekDays = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']
  return `${month}月${day}日 ${weekDays[now.getDay()]}`
})

// 后端图标可能携带 icon- 前缀，统一转成 iconfont 的类名后缀
function toIconName(icon) {
  return icon ? String(icon).replace(/^icon-/, '') : ''
}

function handleTouchStart(e) {
  touchStartX.value = e.changedTouches[0].clientX;
}

function handleTouchEnd(e) {
  touchEndX.value = e.changedTouches[0].clientX;
  judgeSwipeDirection();
}

function judgeSwipeDirection() {
  const diffX = touchEndX.value - touchStartX.value;
  if (diffX < -swipeThreshold.value && pageNum.value < totalPage.value) {
    pageNum.value++;
    getVersionList();
  } else if (diffX > swipeThreshold.value && pageNum.value > 1) {
    pageNum.value--;
    getVersionList();
  }
}

function handlePopupTouch(e) {
  e.stopPropagation();
}

// 弹窗打开时锁定页面滚动，避免滚动穿透；关闭后恢复原滚动位置
function handleVersionPopupChange(e) {
  if (e.show) {
    lockedScrollTop.value = pageScrollTop.value
    pageLocked.value = true
  } else {
    const scrollTop = lockedScrollTop.value
    pageLocked.value = false
    currentVersion.value = {}
    nextTick(() => {
      uni.pageScrollTo({ scrollTop, duration: 0 })
    })
  }
}

watch(versionPopupVisible, (show) => {
  handleVersionPopupChange({ show })
})

function formatNumber(value) {
  if (value >= 10000) {
    return (value / 10000).toFixed(1) + 'w'
  }
  if (value >= 1000) {
    return (value / 1000).toFixed(1) + 'k'
  }
  return String(value)
}

async function getQuickActions() {
  const res = await getMenuClickRank();
  if (res.code === 200 && res.data) {
    quickActions.value = res.data.map((item, idx) => ({
      name: item.menuName,
      icon: item.icon,
      bgColor: item.iconBgColor || defaultBgColor,
      path: item.component,
      menuId: item.menuId
    }));
  }
}

async function getVersionList() {
  if (loading.value) return
  loading.value = true
  try {
    const appBaseInfo = uni.getAppBaseInfo();
    const queryParams = {
      pageNum: pageNum.value,
      pageSize: pageSize.value,
      appId: appBaseInfo.appId
    }
    const response = await getAppVersionControlPage(queryParams)
    if (response.code === 200) {
      versionList.value = response.data || [];
      total.value = response.total || 0;
      totalPage.value = Math.ceil(total.value / pageSize.value);
    }
  } catch (error) {
    versionList.value = [];
  } finally {
    loading.value = false;
    uni.stopPullDownRefresh();
  }
}

async function showVersionDetail(version) {
  currentVersion.value = version;
  versionPopupVisible.value = true;
}

function formatTime(timeStr) {
  if (!timeStr) return '';
  const date = new Date(timeStr);
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');
  const hour = String(date.getHours()).padStart(2, '0');
  const minute = String(date.getMinutes()).padStart(2, '0');
  return `${year}-${month}-${day} ${hour}:${minute}`;
}

function formatUpdateLog(log) {
  if (!log) return ['暂无更新日志'];
  return log.split('\n').filter(line => line.trim());
}

function closeVersionPopup() {
  versionPopupVisible.value = false;
  currentVersion.value = {};
}

function handleToUpgrade() {
  // #ifdef APP-PLUS
  const appBaseInfo = uni.getAppBaseInfo();
  const requestObject = {
    appId: appBaseInfo.appId,
    version: appBaseInfo.appWgtVersion
  };
  try{
    getLastAppVersion(requestObject).then(response => {
      toast.close();
      if (response && response.data) {
        updateInfo.value = response.data;
        showUpdatePopup.value = true;
      }
    });
  }catch(error){
    toast.close();
  }
  // #endif
}

async function getAllLogCounts() {
  try {
    const [operLogRes, msgStatsRes, jobLogRes,mqttRes] = await Promise.all([
      getOperLogCount(),
      getMsgStatsOverview(),
      getJobLogCount(),
      queryMqttTotalCount()
    ]);
    const messageSendCount = Number(msgStatsRes.data?.totalCount) || 0;
    overviewData.value = [
      { label: '操作日志', value: operLogRes.data || 0 },
      { label: 'IOT上报', value: mqttRes.data || 0 },
      { label: '消息发送', value: messageSendCount },
      { label: '任务调度', value: jobLogRes.data || 0 }
    ];
  } catch (error) {
    console.error('获取统计数据失败：', error);
  }
}

function refreshData(){
  try {
    pageNum.value = 1;
    getVersionList();
    getUser();
    getAllLogCounts();
    handleToUpgrade();
    getQuickActions();
    uni.stopPullDownRefresh();
    toast.success("刷新成功");
  }catch (error) {
    uni.stopPullDownRefresh();
    toast.error("刷新失败");
  }
}

function handleToInfo() {
  tab.navigateTo('/pages/mine/info/index');
}

async function getUser() {
  await getUserProfile().then(response => {
    if (response && response.data) {
      user.value = response.data;
      if (user.value.avatar) {
        uni.getImageInfo({
          src: user.value.avatar,
          success: () => {
            avatarSrc.value = user.value.avatar;
          },
          fail: () => {
            avatarSrc.value = defaultAvatar;
          }
        });
      } else {
        avatarSrc.value = defaultAvatar;
      }
    }
  }).catch(error => {
    console.error('获取用户信息失败：', error);
  });
}

async function handleQuickAction(item) {
  if (!item.path) {
    return;
  }
  try {
    await reportMenuClick(item);
  } catch (error) {
    console.error('菜单埋点上报失败:', error);
  }
  let url = item.path;
  if (item.name) {
    const separator = url.includes('?') ? '&' : '?';
    url += `${separator}pageTitle=${encodeURIComponent(item.name)}`;
  }
  uni.navigateTo({
    url: url
  });
}

onLoad(() => {
  getAllLogCounts()
  getVersionList()
  handleToUpgrade()
})

onShow(async () => {
  const windowInfo = uni.getWindowInfo()
  statusBarHeight.value = windowInfo.statusBarHeight
  await getUser()
  getQuickActions()
})

onPullDownRefresh(() => {
  refreshData();
})

onPageScroll((e) => {
  pageScrollTop.value = e.scrollTop
})
</script>

<style lang="scss" scoped>
.index-container {
  min-height: 100vh;
  background: linear-gradient(180deg, #eef2f7 0%, #f5f7fa 300rpx);
  padding-bottom: 40rpx;

  /* 弹窗打开时锁定页面滚动，防止滚动穿透 */
  &.page-locked {
    position: fixed;
    left: 0;
    right: 0;
    overflow: hidden;
  }

  :deep(.home-icon) {
    font-family: 'iconfont' !important;
  }

  .header {
    position: relative;
    padding: 0 40rpx 80rpx;
    background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
    overflow: hidden;

    .header-bg {
      position: absolute;
      top: 0;
      left: 0;
      right: 0;
      bottom: 0;
      pointer-events: none;

      .blob {
        position: absolute;
        border-radius: 50%;
        opacity: 0.15;
      }

      .blob-1 {
        width: 300rpx;
        height: 300rpx;
        background: #fff;
        top: -100rpx;
        right: -80rpx;
      }

      .blob-2 {
        width: 200rpx;
        height: 200rpx;
        background: #ffd700;
        bottom: -60rpx;
        left: -40rpx;
        opacity: 0.1;
      }

      .blob-3 {
        width: 120rpx;
        height: 120rpx;
        background: #fff;
        top: 30%;
        right: 25%;
        opacity: 0.08;
      }
    }

    .header-content {
      position: relative;
      z-index: 2;
      display: flex;
      justify-content: space-between;
      align-items: center;
    }

    .welcome {
      flex: 1;

      .greeting {
        font-size: 34rpx;
        font-weight: 600;
        color: #fff;
        margin-bottom: 6rpx;
        display: block;
        letter-spacing: 1rpx;
      }

      .username {
        font-size: 30rpx;
        color: rgba(255, 255, 255, 0.95);
        display: block;
        margin-bottom: 6rpx;
        font-weight: 500;
      }

      .today-date {
        font-size: 22rpx;
        color: rgba(255, 255, 255, 0.7);
      }
    }

    .avatar-wrapper {
      position: relative;
      width: 100rpx;
      height: 100rpx;

      .avatar {
        width: 100rpx;
        height: 100rpx;
        border-radius: 50%;
        border: 4rpx solid rgba(255, 255, 255, 0.9);
        box-shadow: 0 8rpx 20rpx rgba(0, 0, 0, 0.15);
        position: relative;
        z-index: 2;
      }

      .avatar-ring {
        position: absolute;
        top: -6rpx;
        left: -6rpx;
        right: -6rpx;
        bottom: -6rpx;
        border-radius: 50%;
        border: 2rpx dashed rgba(255, 255, 255, 0.5);
        animation: rotate 20s linear infinite;
      }
    }
  }

  .overview-card {
    margin: -50rpx 40rpx 0;
    padding: 30rpx 24rpx;
    background-color: #fff;
    border-radius: 24rpx;
    display: flex;
    justify-content: space-around;
    box-shadow: 0 10rpx 40rpx rgba(102, 126, 234, 0.12);
    position: relative;
    z-index: 5;

    .overview-item {
      text-align: center;
      flex: 1;
      padding: 0 10rpx;

      .item-value {
        font-size: 36rpx;
        font-weight: 700;
        color: #2c3e50;
        margin-bottom: 8rpx;
        display: block;
        line-height: 1.2;
        white-space: nowrap;
      }

      .item-label {
        font-size: 24rpx;
        color: #909399;
        white-space: nowrap;
      }
    }
  }

  .section-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin: 40rpx 0 24rpx;

    .section-title-wrap {
      display: flex;
      align-items: center;
    }

    .title-bar {
      width: 8rpx;
      height: 28rpx;
      background: linear-gradient(180deg, #667eea 0%, #764ba2 100%);
      border-radius: 4rpx;
      margin-right: 14rpx;
    }

    .section-title {
      font-size: 32rpx;
      font-weight: 600;
      color: #2c3e50;
    }

    .section-sub {
      font-size: 24rpx;
      color: #c0c4cc;
    }
  }

  .quick-actions {
    padding: 0 40rpx;

    .action-grid {
      display: flex;
      flex-wrap: wrap;

      .action-item {
        width: 25%;
        padding: 24rpx 10rpx;
        text-align: center;
        box-sizing: border-box;

        &:active {
          transform: scale(0.92);
          transition: transform 0.2s ease;
        }

        .icon-box {
          width: 96rpx;
          height: 96rpx;
          margin: 0 auto 16rpx;
          border-radius: 28rpx;
          display: flex;
          align-items: center;
          justify-content: center;
          box-shadow: 0 8rpx 20rpx rgba(0, 0, 0, 0.1);
          transition: transform 0.3s;

          &.empty-box {
            background: linear-gradient(135deg, #e0e0e0 0%, #f5f5f5 100%);
            box-shadow: none;
          }
        }

        .action-name {
          font-size: 24rpx;
          color: #606266;
          font-weight: 500;
        }

        &.placeholder {
          opacity: 0.6;
        }
      }
    }
  }

  .version-section {
    margin-bottom: 20rpx;
    padding: 0 40rpx;

    .version-swipe-container {

      .version-swipe-content {
        width: 100%;

        .version-list {
          padding: 0;

          .version-item {
            display: flex;
            align-items: center;
            padding: 21rpx 0;
            border-bottom: 2rpx solid #f5f5f8;
            position: relative;

            &:last-child {
              border-bottom: none;
            }

            .version-dot {
              width: 20rpx;
              height: 20rpx;
              border-radius: 50%;
              background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
              margin-right: 20rpx;
              flex-shrink: 0;
              box-shadow: 0 4rpx 10rpx rgba(102, 126, 234, 0.3);
              position: relative;

              &::after {
                content: '';
                position: absolute;
                top: 50%;
                left: 50%;
                transform: translate(-50%, -50%);
                width: 6rpx;
                height: 6rpx;
                background: #fff;
                border-radius: 50%;
              }
            }

            .version-main {
              flex: 1;
              min-width: 0;

              .version-header {
                display: flex;
                align-items: center;
                justify-content: space-between;
                margin-bottom: 10rpx;

                .version-title {
                  font-size: 28rpx;
                  color: #2c3e50;
                  font-weight: 500;
                  flex: 1;
                  overflow: hidden;
                  text-overflow: ellipsis;
                  white-space: nowrap;
                  margin-right: 12rpx;
                }

                .version-badge {
                  width: 40rpx;
                  height: 40rpx;
                  border-radius: 50%;
                  background: #f0f3ff;
                  display: flex;
                  align-items: center;
                  justify-content: center;
                  flex-shrink: 0;
                }
              }

              .version-meta {
                display: flex;
                align-items: center;

                .meta-item {
                  display: flex;
                  align-items: center;
                  gap: 6rpx;

                  text {
                    font-size: 22rpx;
                    color: #909399;
                  }
                }
              }
            }
          }

          .load-more {
            padding: 20rpx 0;
            text-align: center;
          }

          .no-more {
            padding: 30rpx 0;
            display: flex;
            align-items: center;
            justify-content: center;
            gap: 20rpx;

            .divider-line {
              width: 60rpx;
              height: 2rpx;
              background: linear-gradient(90deg, transparent, #e0e0e0, transparent);
            }

            text {
              font-size: 22rpx;
              color: #c0c4cc;
            }
          }

          .no-data {
            padding: 60rpx 0;
            text-align: center;

            .no-data-icon {
              width: 160rpx;
              height: 160rpx;
              margin-bottom: 20rpx;
            }

            .no-data-text {
              font-size: 26rpx;
              color: #c0c4cc;
            }
          }

          .page-indicator {
            padding: 24rpx 0 10rpx;
            display: flex;
            align-items: center;
            justify-content: center;
            gap: 20rpx;

            .indicator-dots {
              display: flex;
              gap: 8rpx;

              .indicator-dot {
                width: 12rpx;
                height: 12rpx;
                border-radius: 6rpx;
                background: #e0e0e0;
                transition: all 0.3s ease;

                &.active {
                  width: 28rpx;
                  background: linear-gradient(90deg, #667eea, #764ba2);
                }
              }
            }

            .indicator-text {
              font-size: 22rpx;
              color: #c0c4cc;
            }
          }
        }
      }
    }
  }

  .version-detail-sheet {
    width: 100%;
    background-color: #fff;
    border-radius: 36rpx 36rpx 0 0;
    overflow: hidden;
    display: flex;
    flex-direction: column;

    .sheet-handle {
      width: 72rpx;
      height: 8rpx;
      border-radius: 8rpx;
      background: #e4e7ed;
      margin: 18rpx auto 4rpx;
      flex-shrink: 0;
    }

    .sheet-header {
      padding: 16rpx 40rpx 24rpx;
      flex-shrink: 0;
      border-bottom: 2rpx solid #f2f3f7;

      .sheet-title-row {
        display: flex;
        align-items: center;

        .sheet-icon-box {
          width: 76rpx;
          height: 76rpx;
          border-radius: 22rpx;
          background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
          box-shadow: 0 8rpx 20rpx rgba(102, 126, 234, 0.28);
          display: flex;
          align-items: center;
          justify-content: center;
          margin-right: 20rpx;
          flex-shrink: 0;
        }

        .sheet-title-wrap {
          flex: 1;
          min-width: 0;
          display: flex;
          flex-direction: column;

          .sheet-title {
            font-size: 32rpx;
            font-weight: 600;
            color: #1f2937;
            line-height: 1.4;
            overflow: hidden;
            text-overflow: ellipsis;
            display: -webkit-box;
            -webkit-line-clamp: 2;
            -webkit-box-orient: vertical;
            word-break: break-all;
          }

          .sheet-sub {
            margin-top: 6rpx;
            font-size: 24rpx;
            color: #9aa3af;
          }
        }

        .sheet-version {
          flex-shrink: 0;
          margin-left: 16rpx;
          padding: 8rpx 20rpx;
          border-radius: 999rpx;
          font-size: 24rpx;
          font-weight: 600;
          color: #667eea;
          background: rgba(102, 126, 234, 0.1);
        }
      }

      .sheet-tags {
        display: flex;
        align-items: center;
        flex-wrap: wrap;
        gap: 12rpx;
        margin-top: 20rpx;

        .tag {
          display: inline-block;
          padding: 6rpx 18rpx;
          border-radius: 8rpx;
          font-size: 22rpx;
          background: #ecf5ff;
          color: #409eff;

          &.warn {
            background: #fef0f0;
            color: #f56c6c;
          }

          &.normal {
            background: #f0f9eb;
            color: #67c23a;
          }
        }
      }
    }

    .sheet-content {
      max-height: 46vh;
      padding: 24rpx 40rpx;
      box-sizing: border-box;
      overflow-y: auto;

      .log-block {
        padding: 24rpx;
        background: #f7f8fc;
        border-radius: 20rpx;

        .log-block-header {
          display: flex;
          align-items: center;
          margin-bottom: 18rpx;

          .log-block-bar {
            width: 6rpx;
            height: 26rpx;
            border-radius: 6rpx;
            background: linear-gradient(180deg, #667eea 0%, #764ba2 100%);
            margin-right: 12rpx;
          }

          .log-block-title {
            font-size: 26rpx;
            font-weight: 600;
            color: #303133;
            flex: 1;
          }

          .log-block-count {
            font-size: 22rpx;
            color: #b0b6c3;
          }
        }

        .log-list {
          .log-line {
            display: flex;
            align-items: flex-start;
            margin-bottom: 14rpx;

            &:last-child {
              margin-bottom: 0;
            }

            .log-dot {
              width: 10rpx;
              height: 10rpx;
              border-radius: 50%;
              background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
              margin: 14rpx 14rpx 0 0;
              flex-shrink: 0;
            }

            .log-text {
              flex: 1;
              font-size: 26rpx;
              color: #4b5563;
              line-height: 1.7;
              word-break: break-all;
            }
          }
        }
      }
    }

    .sheet-footer {
      padding: 20rpx 40rpx;
      /* 底部弹窗贴屏幕底部，H5 下需避让 tabBar 区域，保证按钮可见 */
      padding-bottom: calc(20rpx + var(--window-bottom, 0px));
      background: #fff;
      flex-shrink: 0;
      border-top: 2rpx solid #f5f6fa;

      :deep(.close-btn) {
        width: 100%;
        height: 88rpx;
        line-height: 88rpx;
        padding: 0 !important;
        margin: 0;
        border: none;
        border-radius: 24rpx;
        background: linear-gradient(135deg, #7b8cf5 0%, #667eea 45%, #764ba2 100%) !important;
        color: #fff !important;
        font-size: 30rpx;
        font-weight: 600;
        letter-spacing: 4rpx;
        box-shadow: 0 12rpx 28rpx rgba(102, 126, 234, 0.32);
        transition: transform 0.15s ease, box-shadow 0.15s ease, opacity 0.15s ease;

        &:active {
          transform: scale(0.97);
          box-shadow: 0 6rpx 16rpx rgba(102, 126, 234, 0.24);
          opacity: 0.92;
        }
      }
    }
  }
}

@keyframes rotate {
  from {
    transform: rotate(0deg);
  }
  to {
    transform: rotate(360deg);
  }
}
</style>
