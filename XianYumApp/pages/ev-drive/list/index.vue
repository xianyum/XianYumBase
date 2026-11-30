<template>
  <view class="energy-consume-container">
    <view class="top-bar">
      <view class="search-input-wrap" @tap="showFilter = true">
        <wd-icon name="calendar-line" size="32rpx" color="#909399" />
        <text class="filter-display">{{ dateRangeText || '驾驶日期筛选' }}</text>
      </view>
      <view class="add-btn" @tap="handleAdd">
        <wd-icon name="plus" size="36rpx" color="#67c23a" />
      </view>
      <view class="filter-btn" :class="{ active: hasFilter }" @tap="showFilter = true">
        <wd-icon name="list" size="36rpx" color="#606266" />
      </view>
    </view>

    <wd-popup
        v-model="showFilter"
        position="bottom"
        round
        :z-index="2000"
        custom-style="max-height: 75vh; display: flex; flex-direction: column; overflow: hidden;"
    >
      <view class="drawer-content">
        <view class="drawer-header">
          <text class="drawer-title">筛选条件</text>
          <wd-icon name="close" size="40rpx" color="#909399" @click="showFilter = false" />
        </view>
        <scroll-view scroll-y class="drawer-body">
          <view class="filter-group">
            <view class="filter-label">驾驶日期</view>
            <view class="chip-list">
              <view
                  class="chip"
                  :class="{ active: pendingQuickDateType === 'month' }"
                  @tap="pendingQuickDateType = 'month'"
              >当月</view>
              <view
                  class="chip"
                  :class="{ active: pendingQuickDateType === 'lastMonth' }"
                  @tap="pendingQuickDateType = 'lastMonth'"
              >上个月</view>
              <view
                  class="chip"
                  :class="{ active: pendingQuickDateType === 'year' }"
                  @tap="pendingQuickDateType = 'year'"
              >近一年</view>
            </view>
          </view>
        </scroll-view>
        <view class="drawer-footer">
          <view class="drawer-btn reset" @tap="resetQuery">重置</view>
          <view class="drawer-btn confirm" @tap="handleFilterConfirm">确定</view>
        </view>
      </view>
    </wd-popup>

    <view class="energy-consume-list" v-if="energyConsumeList.length > 0">
      <view class="summary-card">
        <view class="summary-row">
          <view class="summary-label">
            <view class="label-bar"></view>
            <text>本周期合计</text>
          </view>
        </view>
        <view class="summary-stats">
          <view class="stat-cell">
            <view class="stat-top">
              <text class="stat-value">{{ summaryInfo.totalDistanceKm }}</text>
              <text class="stat-unit">公里</text>
            </view>
            <text class="stat-label">总行驶</text>
          </view>
          <view class="stat-cell">
            <view class="stat-top">
              <text class="stat-value">{{ summaryInfo.totalElectricityConsumed }}</text>
              <text class="stat-unit">度</text>
            </view>
            <text class="stat-label">总耗电</text>
          </view>
          <view class="stat-cell">
            <view class="stat-top">
              <text class="stat-value">{{ summaryInfo.electricityPerKm }}</text>
              <text class="stat-unit">度/km</text>
            </view>
            <text class="stat-label">能耗</text>
          </view>
        </view>
      </view>

      <view v-for="(item, index) in energyConsumeList" :key="item.id || index" class="record-item">
        <view class="record-head">
          <view class="head-date">
            <text class="date-text">{{ formatDateDisplay(item.driveDate) }}</text>
            <text class="weekday">{{ getWeekday(item.driveDate) }}</text>
          </view>
          <view class="record-delete" v-if="checkPermi(['ev-drive-records:delete'])" @tap.stop="handleDelete(item)">
            <wd-icon name="delete" size="28rpx" color="#c0c4cc" />
          </view>
        </view>

        <view class="record-line">
          <text class="line-label">行驶里程</text>
          <view class="line-value">
            <text class="value-main">{{ item.distanceKm }}</text>
            <text class="value-unit">公里</text>
          </view>
        </view>

        <view class="record-line">
          <text class="line-label">总耗电</text>
          <view class="line-value energy">
            <text class="value-sub">{{ item.electricityPerKm }} 度/km</text>
            <text class="value-main energy-text">{{ item.electricityConsumed }}</text>
            <text class="value-unit">度</text>
          </view>
        </view>
      </view>

      <wd-loadmore
          v-if="loadMoreStatus !== 'more'"
          :state="loadmoreState"
          loading-text="正在加载..."
          finished-text="没有更多数据了"
      />
      <view v-else class="load-more-tip">上拉显示更多</view>
    </view>

    <wd-empty v-else custom-class="page-empty" tip="暂无数据" />

    <wd-toast />
    <wd-dialog />
  </view>
</template>

<script setup>
import { ref, reactive, computed, watch, getCurrentInstance } from 'vue'
import { onLoad, onPullDownRefresh, onReachBottom } from '@dcloudio/uni-app'
import tab from '@/plugins/tab'
import { formatTime } from '@/utils/dateFormat'
import { getEvDriveRecordsPage, delEvDriveRecords } from '@/api/ev-drive/list'
import { checkPermi } from '@/utils/permission'
import { useToast } from '@/uni_modules/wot-ui/components/wd-toast'
import { useDialog } from '@/uni_modules/wot-ui/components/wd-dialog'

const DEFAULT_QUICK_DATE_TYPE = 'month'

const { proxy } = getCurrentInstance()
const toast = useToast()
const dialog = useDialog()

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  params: {
    beginTime: undefined,
    endTime: undefined
  }
})
const dateRangeText = ref('')
const quickDateType = ref(DEFAULT_QUICK_DATE_TYPE)
const pendingQuickDateType = ref(DEFAULT_QUICK_DATE_TYPE)
const energyConsumeList = ref([])
const loading = ref(false)
const hasMore = ref(true)
const total = ref(0)
const loadMoreStatus = ref('more')
const summaryInfo = ref({
  totalDistanceKm: 0,
  totalElectricityConsumed: 0,
  electricityPerKm: 0
})
const showFilter = ref(false)

const hasFilter = computed(() => quickDateType.value !== DEFAULT_QUICK_DATE_TYPE)
const loadmoreState = computed(() => {
  if (loadMoreStatus.value === 'noMore') return 'finished'
  if (loadMoreStatus.value === 'loading') return 'loading'
  return ''
})


watch(showFilter, (val) => {
  if (val) {
    pendingQuickDateType.value = quickDateType.value
  }
})

const WEEKDAYS = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']

const formatDateDisplay = (date) => formatTime(date, '{m}月{d}日')
const getWeekday = (date) => {
  if (!date) return ''
  return WEEKDAYS[new Date(String(date).replace(/-/g, '/')).getDay()]
}

const handleAdd = () => {
  tab.navigateTo('/pages/ev-drive/list/add')
}

const formatDateTime = (date, isStart) => {
  const fmt = isStart ? '{y}-{m}-{d} 00:00:00' : '{y}-{m}-{d} 23:59:59'
  return formatTime(date, fmt)
}

const applyQuickDate = (type) => {
  quickDateType.value = type
  const now = new Date()
  let beginTime, endTime, beginText, endText

  switch (type) {
    case 'month': {
      const monthFirst = new Date(now.getFullYear(), now.getMonth(), 1)
      const monthLast = new Date(now.getFullYear(), now.getMonth() + 1, 0)
      beginTime = formatDateTime(monthFirst, true)
      endTime = formatDateTime(monthLast, false)
      beginText = formatTime(monthFirst, '{y}-{m}-{d}')
      endText = formatTime(monthLast, '{y}-{m}-{d}')
      break
    }
    case 'lastMonth': {
      const lastMonthFirst = new Date(now.getFullYear(), now.getMonth() - 1, 1)
      const lastMonthLast = new Date(now.getFullYear(), now.getMonth(), 0)
      beginTime = formatDateTime(lastMonthFirst, true)
      endTime = formatDateTime(lastMonthLast, false)
      beginText = formatTime(lastMonthFirst, '{y}-{m}-{d}')
      endText = formatTime(lastMonthLast, '{y}-{m}-{d}')
      break
    }
    case 'year': {
      const lastYear = new Date(now.getTime() - 365 * 24 * 60 * 60 * 1000)
      beginTime = formatDateTime(lastYear, true)
      endTime = formatDateTime(now, false)
      beginText = formatTime(lastYear, '{y}-{m}-{d}')
      endText = formatTime(now, '{y}-{m}-{d}')
      break
    }
  }
  queryParams.params.beginTime = beginTime
  queryParams.params.endTime = endTime
  dateRangeText.value = `${beginText} 至 ${endText}`
}

const handleFilterConfirm = () => {
  showFilter.value = false
  if (pendingQuickDateType.value !== quickDateType.value) {
    applyQuickDate(pendingQuickDateType.value)
    handleQuery()
  }
}

const getEnergyConsumeList = async (type = 'more') => {
  if (loading.value) return
  loading.value = true
  try {
    const response = await getEvDriveRecordsPage(queryParams)
    if (response.code === 200) {
      const list = response.data
      const totalNum = response.total

      summaryInfo.value = {
        totalDistanceKm: response.otherInfo?.totalDistanceKm || 0,
        totalElectricityConsumed: response.otherInfo?.totalElectricityConsumed || 0,
        electricityPerKm: response.otherInfo?.electricityPerKm || 0
      }

      if (type === 'refresh' || queryParams.pageNum === 1) {
        energyConsumeList.value = list
      } else {
        energyConsumeList.value = [...energyConsumeList.value, ...list]
      }
      total.value = totalNum
      hasMore.value = energyConsumeList.value.length < totalNum
      loadMoreStatus.value = hasMore.value ? 'more' : 'noMore'
    }
  } catch (error) {
    loadMoreStatus.value = 'more'
    toast.info('获取能耗数据错误')
  } finally {
    loading.value = false
    if (type === 'refresh') {
      uni.stopPullDownRefresh()
    }
  }
}

const handleDelete = (row) => {
  const ids = [row.id]
  dialog.confirm({ msg: '确定要删除这条能耗记录吗？' }).then(function () {
    return delEvDriveRecords(ids)
  }).then(() => {
    toast.success('删除成功')
    getEnergyConsumeList('refresh')
  }).catch(() => {
  })
}

const handleQuery = () => {
  queryParams.pageNum = 1
  energyConsumeList.value = []
  hasMore.value = true
  loadMoreStatus.value = 'more'
  summaryInfo.value = { totalDistanceKm: 0, totalElectricityConsumed: 0, electricityPerKm: 0 }
  getEnergyConsumeList('refresh')
}

const resetQuery = () => {
  pendingQuickDateType.value = DEFAULT_QUICK_DATE_TYPE
  applyQuickDate(DEFAULT_QUICK_DATE_TYPE)
  showFilter.value = false
  handleQuery()
}

onLoad((options) => {
  proxy.$setPageTitle(options.pageTitle)
  applyQuickDate(DEFAULT_QUICK_DATE_TYPE)
  handleQuery()
})

onPullDownRefresh(() => {
  queryParams.pageNum = 1
  energyConsumeList.value = []
  hasMore.value = true
  summaryInfo.value = { totalDistanceKm: 0, totalElectricityConsumed: 0, electricityPerKm: 0 }
  getEnergyConsumeList('refresh')
})

onReachBottom(() => {
  if (hasMore.value && !loading.value) {
    queryParams.pageNum++
    getEnergyConsumeList('more')
  }
})
</script>

<style lang="scss" scoped>
$color-main: #409eff;
$color-success: #67c23a;
$color-gray: #909399;
$color-text: #303133;
$color-text-light: #606266;
$color-border: #ebeef5;
$color-bg: #f5f5f5;
$color-card: #fff;

.energy-consume-container {
  background-color: $color-bg;
  min-height: 100vh;

  .top-bar {
    position: sticky;
    top: 0;
    z-index: 100;
    display: flex;
    align-items: center;
    gap: 20rpx;
    padding: 20rpx 24rpx;
    background-color: $color-card;
    box-shadow: 0 2rpx 12rpx rgba(0, 0, 0, 0.05);

    .search-input-wrap {
      flex: 1;
      display: flex;
      align-items: center;
      gap: 12rpx;
      height: 72rpx;
      padding: 0 24rpx;
      background-color: #f5f7fa;
      border-radius: 36rpx;

      .filter-display {
        flex: 1;
        font-size: 28rpx;
        color: $color-text;
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
      }
    }

    .add-btn {
      width: 72rpx;
      height: 72rpx;
      display: flex;
      align-items: center;
      justify-content: center;
      background-color: rgba($color-success, 0.1);
      border-radius: 50%;
      flex-shrink: 0;

      &:active {
        opacity: 0.7;
      }
    }

    .filter-btn {
      width: 72rpx;
      height: 72rpx;
      display: flex;
      align-items: center;
      justify-content: center;
      background-color: #f5f7fa;
      border-radius: 50%;
      flex-shrink: 0;
      position: relative;

      &.active {
        background-color: rgba($color-main, 0.1);

        &::after {
          content: '';
          position: absolute;
          top: 12rpx;
          right: 12rpx;
          width: 14rpx;
          height: 14rpx;
          background-color: $color-main;
          border-radius: 50%;
        }
      }

      &:active {
        opacity: 0.7;
      }
    }
  }

  .drawer-content {
    display: flex;
    flex-direction: column;
    background-color: $color-card;

    .drawer-header {
      display: flex;
      align-items: center;
      justify-content: space-between;
      padding: 32rpx;
      border-bottom: 1rpx solid $color-border;
      flex-shrink: 0;

      .drawer-title {
        font-size: 32rpx;
        font-weight: 600;
        color: $color-text;
      }
    }

    .drawer-body {
      max-height: 55vh;
      padding: 24rpx 32rpx;

      .filter-group {
        margin-bottom: 32rpx;

        &:last-child {
          margin-bottom: 0;
        }

        .filter-label {
          font-size: 28rpx;
          color: $color-text-light;
          margin-bottom: 20rpx;
        }

        .chip-list {
          display: flex;
          flex-wrap: wrap;
          gap: 16rpx;

          .chip {
            padding: 14rpx 32rpx;
            background-color: #f5f7fa;
            border-radius: 8rpx;
            font-size: 26rpx;
            color: $color-text-light;
            transition: all 0.2s;

            &.active {
              background-color: rgba($color-main, 0.1);
              color: $color-main;
              border: 1rpx solid $color-main;
            }

            &:active {
              opacity: 0.7;
            }
          }
        }
      }
    }

    .drawer-footer {
      display: flex;
      gap: 24rpx;
      padding: 24rpx 32rpx;
      padding-bottom: calc(24rpx + env(safe-area-inset-bottom));
      border-top: 1rpx solid $color-border;
      flex-shrink: 0;

      .drawer-btn {
        flex: 1;
        height: 84rpx;
        line-height: 84rpx;
        text-align: center;
        border-radius: 12rpx;
        font-size: 30rpx;

        &.reset {
          background-color: #f5f7fa;
          color: $color-text-light;

          &:active {
            background-color: #e9e9eb;
          }
        }

        &.confirm {
          background-color: $color-main;
          color: #fff;

          &:active {
            background-color: darken($color-main, 5%);
          }
        }
      }
    }
  }

  .energy-consume-list {
    padding: 20rpx;

    .load-more-tip {
      text-align: center;
      font-size: 24rpx;
      color: $color-gray;
      padding: 24rpx 0;
    }

    .summary-card {
      margin-bottom: 20rpx;
      padding: 24rpx 28rpx;
      background-color: $color-card;
      border-radius: 16rpx;
      box-shadow: 0 2rpx 12rpx rgba(0,0,0,0.05);

      .summary-row {
        margin-bottom: 20rpx;
      }

      .summary-label {
        display: flex;
        align-items: center;
        gap: 12rpx;

        .label-bar {
          width: 6rpx;
          height: 24rpx;
          background-color: $color-main;
          border-radius: 3rpx;
        }

        text {
          font-size: 26rpx;
          color: $color-text-light;
          font-weight: 500;
        }
      }

      .summary-stats {
        display: flex;
        gap: 16rpx;

        .stat-cell {
          flex: 1;
          padding: 20rpx 16rpx;
          background-color: #f5f7fa;
          border-radius: 12rpx;
          display: flex;
          flex-direction: column;

          .stat-top {
            display: flex;
            align-items: baseline;
            gap: 4rpx;
            line-height: 1.2;
          }

          .stat-value {
            font-size: 40rpx;
            font-weight: 700;
            color: $color-text;
          }

          .stat-unit {
            font-size: 22rpx;
            color: $color-gray;
          }

          .stat-label {
            font-size: 22rpx;
            color: $color-gray;
            margin-top: 8rpx;
          }
        }
      }
    }

    .record-item {
      padding: 26rpx 28rpx;
      background-color: $color-card;
      border-radius: 20rpx;
      box-shadow: 0 4rpx 16rpx rgba(0, 0, 0, 0.05);
      margin-bottom: 20rpx;
      transition: transform 0.2s ease, opacity 0.2s ease;

      &:last-child { margin-bottom: 0; }

      &:active {
        transform: scale(0.985);
        opacity: 0.94;
      }

      .record-head {
        display: flex;
        align-items: center;
        justify-content: space-between;
        margin-bottom: 16rpx;
      }

      .head-date {
        display: flex;
        align-items: baseline;
        gap: 10rpx;

        .date-text {
          font-size: 28rpx;
          font-weight: 600;
          color: $color-text;
        }

        .weekday {
          font-size: 22rpx;
          color: $color-gray;
        }
      }

      .record-delete {
        width: 48rpx;
        height: 48rpx;
        display: flex;
        align-items: center;
        justify-content: center;
        border-radius: 50%;

        &:active { background-color: #f5f7fa; }
      }

      .record-line {
        display: flex;
        align-items: baseline;
        justify-content: space-between;
        gap: 16rpx;
        padding: 6rpx 0;

        .line-label {
          font-size: 26rpx;
          color: $color-gray;
          flex-shrink: 0;
        }

        .line-value {
          display: flex;
          align-items: baseline;
          gap: 4rpx;

          .value-main {
            font-size: 32rpx;
            font-weight: 700;
            color: $color-text;
            line-height: 1.2;
          }

          .value-unit {
            font-size: 22rpx;
            color: $color-gray;
          }

          .value-sub {
            margin-right: 12rpx;
            font-size: 22rpx;
            color: #b0b6c3;
          }

          .energy-text {
            color: #f59f0a;
          }
        }
      }
    }
  }

  :deep(.page-empty) {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    padding: 120rpx 0;
    background-color: $color-card;
    border-radius: 16rpx;
    margin: 24rpx;

    .wd-empty__icon {
      font-size: 100rpx;
      color: #999;
      width: auto;
      height: auto;
    }

    .wd-empty__text {
      margin-top: 24rpx;
      font-size: 28rpx;
      color: $color-gray;
      letter-spacing: 1rpx;
    }
  }
}
</style>
