<template>
  <view class="trip-list-page">
    <view class="top-bar">
      <view class="search-input-wrap" @tap="showFilter = true">
        <wd-icon name="calendar-line" size="32rpx" color="#909399" />
        <text class="filter-display">{{ dateRangeText }}</text>
      </view>
      <view class="filter-btn" :class="{ active: hasFilter }" @tap="showFilter = true">
        <wd-icon name="list" size="36rpx" color="#606266" />
      </view>
      <view class="summary-btn" :class="{ loading: summaryLoading }" @tap="handleSummary">
        <wd-icon v-if="!summaryLoading" name="refresh" size="32rpx" color="#409eff" />
        <wd-loading v-else size="32rpx" color="#409eff" />
        <text class="summary-text">同步</text>
      </view>
      <view class="filter-total" v-if="total > 0">
        <text class="total-num">{{ total }}</text>
        <text class="total-label">条</text>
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
            <view class="filter-label">时间范围</view>
            <view class="chip-list">
              <view
                  v-for="opt in dateOptions"
                  :key="opt.value"
                  class="chip"
                  :class="{ active: pendingDateFilterType === opt.value }"
                  @tap="pendingDateFilterType = opt.value"
              >{{ opt.label }}</view>
            </view>
          </view>
        </scroll-view>
        <view class="drawer-footer">
          <view class="drawer-btn reset" @tap="resetQuery">重置</view>
          <view class="drawer-btn confirm" @tap="handleFilterConfirm">确定</view>
        </view>
      </view>
    </wd-popup>

    <view class="trip-content" v-if="state === 'loading'">
      <view class="skeleton-card" v-for="i in 4" :key="i">
        <view class="skeleton-line line-lg"></view>
        <view class="skeleton-line line-sm"></view>
        <view class="skeleton-line line-xs"></view>
      </view>
    </view>

    <view class="trip-content" v-else-if="groupedTrips.length > 0">
      <view v-for="group in groupedTrips" :key="group.date" class="trip-group">
        <view class="group-date">
          <view class="date-dot"></view>
          <text class="date-text">{{ group.date }}</text>
          <text class="group-weekday">{{ group.weekday }}</text>
        </view>
        <view
          v-for="item in group.trips"
          :key="item.id"
          class="trip-card"
          @tap="goToDetail(item)"
        >
          <view class="card-main">
            <view class="distance-row">
              <view class="distance-main">
                <text class="distance-value">{{ item.distanceKm }}</text>
                <text class="distance-unit">km</text>
              </view>
              <view class="consume-info">
                <view class="consume-badge">
                  <wd-icon name="lightning-circle-fill" size="24rpx" color="#fa8c16" />
                  <text class="consume-value">{{ item.consumeKwh }}</text>
                  <text class="consume-unit">kWh</text>
                </view>
              </view>
            </view>
            <view class="info-row">
              <view class="info-item">
                <wd-icon name="time-line" size="24rpx" color="#999" />
                <text class="info-text">{{ item.timeRange }}</text>
              </view>
              <view class="info-item">
                <wd-icon name="loop" size="24rpx" color="#999" />
                <text class="info-text">{{ item.durationText }}</text>
              </view>
              <view class="info-item">
                <wd-icon name="heart" size="24rpx" color="#999" />
                <text class="info-text">{{ item.avgSpeed }} km/h</text>
              </view>
            </view>
            <view class="device-row" v-if="item.deviceInfo">
              <wd-icon name="location" size="24rpx" color="#bbb" />
              <text class="device-text">{{ item.deviceInfo }}</text>
            </view>
          </view>
          <view class="card-arrow">
            <wd-icon name="right" size="32rpx" color="#ccc" />
          </view>
        </view>
      </view>

      <view class="load-more">
        <wd-loadmore
            v-if="loadMoreStatus !== 'more'"
            :state="loadmoreState"
            loading-text="加载中..."
            finished-text="— 没有更多了 —"
        />
        <view v-else class="load-more-tip">上拉加载更多</view>
      </view>
    </view>

    <wd-empty v-else custom-class="trip-empty" tip="暂无轨迹数据">
      <template #bottom>
        <text class="empty-desc">快去驾驶爱车，开启你的第一次旅程吧</text>
      </template>
    </wd-empty>

    <wd-toast />
  </view>
</template>

<script setup>
import { ref, reactive, computed, watch, getCurrentInstance } from 'vue'
import { onLoad, onPullDownRefresh, onReachBottom } from '@dcloudio/uni-app'
import { getTripPage, tripSummary } from '@/api/ev-drive/list'
import { useToast } from '@/uni_modules/wot-ui/components/wd-toast'

const DEFAULT_DATE_FILTER_TYPE = 'all'

const DATE_FILTER_OPTIONS = [
  { value: 'all', label: '全部' },
  { value: 'yesterday', label: '昨天' },
  { value: 'lastWeek', label: '上一周' },
  { value: 'lastMonth', label: '上一月' }
]

const WEEKDAYS = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']

const { proxy } = getCurrentInstance()
const toast = useToast()

const state = ref('loading')
const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  params: {
    beginTime: undefined,
    endTime: undefined
  }
})
const dateFilterType = ref(DEFAULT_DATE_FILTER_TYPE)
const pendingDateFilterType = ref(DEFAULT_DATE_FILTER_TYPE)
const dateRangeText = ref('全部')
const tripList = ref([])
const loading = ref(false)
const hasMore = ref(true)
const total = ref(0)
const loadMoreStatus = ref('more')
const dateOptions = ref(DATE_FILTER_OPTIONS)
const showFilter = ref(false)
const summaryLoading = ref(false)

const loadmoreState = computed(() => {
  if (loadMoreStatus.value === 'noMore') return 'finished'
  if (loadMoreStatus.value === 'loading') return 'loading'
  return ''
})

const groupedTrips = computed(() => {
  const map = new Map()
  for (const item of tripList.value) {
    const date = formatDate(item.tripStartTime)
    if (!map.has(date)) {
      map.set(date, [])
    }
    map.get(date).push(processItem(item))
  }
  const groups = []
  map.forEach((trips, date) => {
    groups.push({
      date,
      weekday: getWeekday(trips[0].startTime || date),
      trips
    })
  })
  return groups
})

const hasFilter = computed(() => dateFilterType.value !== DEFAULT_DATE_FILTER_TYPE)

watch(showFilter, (val) => {
  if (val) {
    pendingDateFilterType.value = dateFilterType.value
  }
})

const pad = (n) => String(n).padStart(2, '0')

const formatDate = (dateStr) => {
  if (!dateStr) return ''
  const d = new Date(dateStr)
  return `${d.getFullYear()}.${pad(d.getMonth() + 1)}.${pad(d.getDate())}`
}

const formatTimeOnly = (dateStr) => {
  if (!dateStr) return ''
  const d = new Date(dateStr)
  return `${pad(d.getHours())}:${pad(d.getMinutes())}`
}

const formatDuration = (ms) => {
  if (ms <= 0) return '00:00:00'
  const h = Math.floor(ms / 3600000)
  const m = Math.floor((ms % 3600000) / 60000)
  const s = Math.floor((ms % 60000) / 1000)
  return `${pad(h)}:${pad(m)}:${pad(s)}`
}

const durationMs = (start, end) => {
  if (!start || !end) return 0
  return new Date(end.replace('T', ' ')).getTime() - new Date(start.replace('T', ' ')).getTime()
}

const getWeekday = (dateStr) => {
  if (!dateStr) return ''
  return WEEKDAYS[new Date(dateStr).getDay()]
}

const stripProvince = (address) => {
  return address ? address.replace(/^[\u4e00-\u9fa5]+?省/, '') : ''
}

const formatDateTime = (date, isStart) => {
  const y = date.getFullYear()
  const m = pad(date.getMonth() + 1)
  const d = pad(date.getDate())
  return isStart ? `${y}-${m}-${d} 00:00:00` : `${y}-${m}-${d} 23:59:59`
}

const processItem = (item) => {
  const startOdo = item.startOdometer || 0
  const endOdo = item.endOdometer || 0
  const distance = (endOdo - startOdo).toFixed(1)
  const dMs = durationMs(item.tripStartTime, item.tripEndTime)
  const avgSpeed = dMs > 0
    ? Math.round(parseFloat(distance) / (dMs / 3600000))
    : 0

  return {
    ...item,
    distanceKm: distance,
    consumeKwh: (item.tripConsumeKwh != null ? item.tripConsumeKwh : item.consumeKwh) || 0,
    timeRange: `${formatTimeOnly(item.tripStartTime)}-${formatTimeOnly(item.tripEndTime)}`,
    durationText: formatDuration(dMs),
    avgSpeed,
    deviceInfo: stripProvince(item.endAddress)
  }
}

const resolveDateRange = (type) => {
  const now = new Date()
  const setDayStart = (d) => { d.setHours(0, 0, 0, 0); return d }
  const setDayEnd = (d) => { d.setHours(23, 59, 59, 999); return d }

  switch (type) {
    case 'yesterday': {
      const y = new Date(now)
      y.setDate(y.getDate() - 1)
      return {
        begin: formatDateTime(setDayStart(new Date(y)), true),
        end: formatDateTime(setDayEnd(new Date(y)), false),
        text: '昨天'
      }
    }
    case 'lastWeek': {
      const dow = now.getDay()
      const offsetToMonday = dow === 0 ? -6 : 1 - dow
      const lastMonday = new Date(now)
      lastMonday.setDate(lastMonday.getDate() + offsetToMonday - 7)
      const lastSunday = new Date(lastMonday)
      lastSunday.setDate(lastSunday.getDate() + 6)
      return {
        begin: formatDateTime(setDayStart(new Date(lastMonday)), true),
        end: formatDateTime(setDayEnd(new Date(lastSunday)), false),
        text: '上一周'
      }
    }
    case 'lastMonth': {
      const lmStart = new Date(now.getFullYear(), now.getMonth() - 1, 1)
      const lmEnd = new Date(now.getFullYear(), now.getMonth(), 0)
      return {
        begin: formatDateTime(setDayStart(lmStart), true),
        end: formatDateTime(setDayEnd(lmEnd), false),
        text: '上一月'
      }
    }
    default:
      return { begin: undefined, end: undefined, text: '全部' }
  }
}

const resolveAndApplyDateRange = (type) => {
  dateFilterType.value = type
  const { begin, end, text } = resolveDateRange(type)
  queryParams.params.beginTime = begin
  queryParams.params.endTime = end
  dateRangeText.value = text
}

const handleFilterConfirm = () => {
  showFilter.value = false
  if (pendingDateFilterType.value !== dateFilterType.value) {
    resolveAndApplyDateRange(pendingDateFilterType.value)
    refresh()
  }
}

const resetQuery = () => {
  pendingDateFilterType.value = DEFAULT_DATE_FILTER_TYPE
  resolveAndApplyDateRange(DEFAULT_DATE_FILTER_TYPE)
  showFilter.value = false
  refresh()
}

const getTripList = async (type) => {
  if (loading.value) return
  loading.value = true
  if (type === 'init') state.value = 'loading'
  try {
    const response = await getTripPage(queryParams)
    if (response.code === 200) {
      const listData = response.data || []
      tripList.value = (type === 'more')
        ? [...tripList.value, ...listData]
        : listData
      total.value = response.total || 0
      hasMore.value = tripList.value.length < total.value
      loadMoreStatus.value = hasMore.value ? 'more' : 'noMore'
    } else {
      loadMoreStatus.value = 'more'
    }
  } catch (error) {
    loadMoreStatus.value = 'more'
    toast.info('获取轨迹数据失败')
  } finally {
    loading.value = false
    state.value = 'loaded'
    if (type === 'refresh') uni.stopPullDownRefresh()
  }
}

const refresh = () => {
  queryParams.pageNum = 1
  tripList.value = []
  hasMore.value = true
  loadMoreStatus.value = 'more'
  getTripList('refresh')
}

const goToDetail = (item) => {
  uni.navigateTo({
    url: `/pages/ev-drive/trip/detail?id=${item.id}`
  })
}

const handleSummary = async () => {
  if (summaryLoading.value) return
  summaryLoading.value = true
  try {
    const response = await tripSummary()
    if (response.code === 200) {
      toast.success('执行成功')
      refresh()
    } else {
      toast.info(response.msg || '执行失败')
    }
  } catch (error) {
    toast.info('网络异常，请稍后重试')
  } finally {
    summaryLoading.value = false
  }
}

onLoad((options) => {
  proxy.$setPageTitle(options.pageTitle || '全部轨迹')
  resolveAndApplyDateRange(DEFAULT_DATE_FILTER_TYPE)
  getTripList('init')
})

onPullDownRefresh(() => {
  refresh()
})

onReachBottom(() => {
  if (hasMore.value && !loading.value) {
    queryParams.pageNum++
    getTripList('more')
  }
})
</script>

<style lang="scss" scoped>
$primary: #409eff;
$primary-light: #ecf5ff;
$warning: #fa8c16;
$text-primary: #222;
$text-secondary: #666;
$text-tertiary: #999;
$text-placeholder: #b2b2b2;
$bg-page: #f5f6fa;
$bg-card: #ffffff;
$shadow-card: 0 4rpx 16rpx rgba(0, 0, 0, 0.05);
$color-border: #ebeef5;

.trip-list-page {
  min-height: 100vh;
  background-color: $bg-page;
  padding-bottom: 120rpx;
}

.top-bar {
  position: sticky;
  top: 0;
  z-index: 100;
  display: flex;
  align-items: center;
  gap: 20rpx;
  padding: 20rpx 24rpx;
  padding-top: calc(20rpx + env(safe-area-inset-top));
  background-color: $bg-card;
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
      color: $text-primary;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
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
      background-color: rgba($primary, 0.1);

      &::after {
        content: '';
        position: absolute;
        top: 12rpx;
        right: 12rpx;
        width: 14rpx;
        height: 14rpx;
        background-color: $primary;
        border-radius: 50%;
      }
    }

    &:active {
      opacity: 0.7;
    }
  }

  .summary-btn {
    display: flex;
    align-items: center;
    gap: 4rpx;
    height: 72rpx;
    padding: 0 20rpx;
    background-color: rgba($primary, 0.1);
    border-radius: 36rpx;
    flex-shrink: 0;

    &.loading {
      opacity: 0.6;
      pointer-events: none;
    }

    &:active {
      opacity: 0.7;
    }

    .summary-text {
      font-size: 24rpx;
      color: $primary;
      font-weight: 500;
    }
  }

  .filter-total {
    display: flex;
    align-items: baseline;
    gap: 6rpx;
    flex-shrink: 0;

    .total-num {
      font-size: 32rpx;
      font-weight: 700;
      color: $primary;
    }

    .total-label {
      font-size: 24rpx;
      color: $text-tertiary;
    }
  }
}

.drawer-content {
  display: flex;
  flex-direction: column;
  background-color: $bg-card;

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
      color: $text-primary;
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
        color: $text-secondary;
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
          color: $text-secondary;
          transition: all 0.2s;

          &.active {
            background-color: rgba($primary, 0.1);
            color: $primary;
            border: 1rpx solid $primary;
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
        color: $text-secondary;

        &:active {
          background-color: #e9e9eb;
        }
      }

      &.confirm {
        background-color: $primary;
        color: #fff;

        &:active {
          background-color: darken($primary, 5%);
        }
      }
    }
  }
}

.trip-content {
  padding: 8rpx 24rpx 0;
}

.trip-group {
  margin-top: 28rpx;

  .group-date {
    font-size: 26rpx;
    color: $text-tertiary;
    padding: 16rpx 8rpx;
    font-weight: 500;
    display: flex;
    align-items: center;
    gap: 12rpx;

    .date-dot {
      width: 12rpx;
      height: 12rpx;
      border-radius: 50%;
      background: linear-gradient(135deg, $primary, #5a77d7);
    }

    .date-text {
      font-size: 28rpx;
      color: $text-primary;
      font-weight: 600;
    }

    .group-weekday {
      font-size: 24rpx;
      color: $text-placeholder;
      font-weight: 400;
    }
  }
}

.trip-card {
  display: flex;
  align-items: stretch;
  background-color: $bg-card;
  border-radius: 20rpx;
  padding: 32rpx;
  margin-bottom: 20rpx;
  box-shadow: $shadow-card;
  transition: all 0.2s ease;

  &:active {
    transform: scale(0.98);
    opacity: 0.9;
  }

  .card-main {
    flex: 1;
    min-width: 0;
    overflow: hidden;
  }

  .distance-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 20rpx;

    .distance-main {
      display: flex;
      align-items: baseline;
    }

    .distance-value {
      font-size: 60rpx;
      font-weight: 700;
      color: $text-primary;
      line-height: 1;
      letter-spacing: -1rpx;
    }

    .distance-unit {
      font-size: 26rpx;
      color: $text-secondary;
      margin-left: 8rpx;
      font-weight: 400;
    }

    .consume-badge {
      display: flex;
      align-items: baseline;
      gap: 4rpx;
      padding: 8rpx 16rpx;
      background: linear-gradient(135deg, rgba(250, 140, 22, 0.1), rgba(250, 140, 22, 0.04));
      border-radius: 24rpx;

      .consume-value {
        font-size: 28rpx;
        font-weight: 600;
        color: $warning;
      }

      .consume-unit {
        font-size: 20rpx;
        color: $warning;
        opacity: 0.8;
      }
    }
  }

  .info-row {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 14rpx 22rpx;
    margin-bottom: 14rpx;

    .info-item {
      display: flex;
      align-items: center;
      gap: 6rpx;
      flex-shrink: 0;

      .info-text {
        font-size: 24rpx;
        color: $text-secondary;
      }
    }
  }

  .device-row {
    display: flex;
    align-items: center;
    gap: 6rpx;
    min-width: 0;

    .device-text {
      font-size: 24rpx;
      color: $text-tertiary;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
      min-width: 0;
    }
  }

  .card-arrow {
    flex-shrink: 0;
    display: flex;
    align-items: center;
    margin-left: 8rpx;
  }
}

.skeleton-card {
  background-color: $bg-card;
  border-radius: 20rpx;
  padding: 32rpx;
  margin-bottom: 20rpx;
  box-shadow: $shadow-card;

  .skeleton-line {
    background: linear-gradient(90deg, #f0f0f0 25%, #e8e8e8 50%, #f0f0f0 75%);
    background-size: 200% 100%;
    animation: skeletonShimmer 1.4s ease infinite;
    border-radius: 8rpx;
    margin-bottom: 16rpx;
  }

  .line-lg {
    height: 48rpx;
    width: 60%;
  }

  .line-sm {
    height: 24rpx;
    width: 80%;
  }

  .line-xs {
    height: 20rpx;
    width: 40%;
  }
}

@keyframes skeletonShimmer {
  0% { background-position: 200% 0; }
  100% { background-position: -200% 0; }
}

.load-more {
  padding: 40rpx 0;

  .load-more-tip {
    text-align: center;
    font-size: 24rpx;
    color: $text-tertiary;
  }
}

:deep(.trip-empty) {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 160rpx 60rpx;

  .wd-empty__icon {
    font-size: 120rpx;
    color: #c7d2e5;
    width: auto;
    height: auto;
    margin-bottom: 32rpx;
  }

  .wd-empty__text {
    font-size: 32rpx;
    color: $text-primary;
    font-weight: 600;
    margin-bottom: 12rpx;
  }

  .empty-desc {
    font-size: 26rpx;
    color: $text-tertiary;
  }
}
</style>
