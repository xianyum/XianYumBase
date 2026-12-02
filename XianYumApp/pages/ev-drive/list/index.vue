<template>
  <view class="ev-drive-calendar-page">
    <!-- 日历卡片 -->
    <view class="calendar-card">
      <view class="calendar-head">
        <view class="month-nav" @tap="changeMonth(-1)">
          <wd-icon name="left" size="36rpx" color="#606266" />
        </view>
        <view class="month-title-wrap">
          <view class="month-title-line" @tap="openMonthPicker">
            <text class="month-title">{{ monthTitle }}</text>
          </view>
        </view>
        <view class="month-nav" :class="{ 'is-disabled': isCurrentMonth }" @tap="changeMonth(1)">
          <wd-icon name="right" size="36rpx" :color="isCurrentMonth ? '#c8c9cc' : '#606266'" />
        </view>
      </view>

      <view class="calendar-body" @touchstart="handleTouchStart" @touchend="handleTouchEnd">
        <wd-calendar-view
          v-model="selectedTs"
          type="date"
          :min-date="calendarMin"
          :max-date="calendarMax"
          :panel-height="calendarPanelHeight"
          :show-panel-title="false"
          :formatter="calendarFormatter"
          custom-class="ev-calendar"
        />
      </view>
    </view>

    <!-- 本月汇总 -->
    <view class="summary-card">
      <view class="summary-head">
        <view class="label-bar"></view>
        <text class="summary-title">本月汇总</text>
        <text class="summary-extra" v-if="monthRecordCount">{{ monthRecordCount }} 条记录</text>
      </view>
      <view class="summary-body">
        <view class="summary-item">
          <view class="value-line">
            <text class="summary-value">{{ formatNumber(summary.totalDistanceKm) }}</text>
            <text class="summary-unit">公里</text>
          </view>
          <text class="summary-label">总行驶</text>
        </view>
        <view class="summary-split"></view>
        <view class="summary-item">
          <view class="value-line">
            <text class="summary-value">{{ formatNumber(summary.totalElectricityConsumed) }}</text>
            <text class="summary-unit">度</text>
          </view>
          <text class="summary-label">总耗电</text>
        </view>
        <view class="summary-split"></view>
        <view class="summary-item">
          <view class="value-line">
            <text class="summary-value primary">{{ formatNumber(summary.electricityPerKm) }}</text>
            <text class="summary-unit">度/公里</text>
          </view>
          <text class="summary-label">平均能耗</text>
        </view>
      </view>
    </view>

    <!-- 选中日期的记录 -->
    <view class="records-section">
      <view class="section-head">
        <view class="section-date">
          <text class="date-text">{{ selectedDayLabel }}</text>
          <text class="date-week">{{ selectedWeekday }}</text>
        </view>
      </view>

      <view class="state-box" v-if="loading">
        <wd-loading size="40rpx" color="#667eea" />
        <text class="state-text">加载中...</text>
      </view>

      <view class="state-box" v-else-if="dayRecords.length === 0">
        <wd-empty custom-class="day-empty" icon-size="48px" tip="当日暂无行驶记录" />
      </view>

      <view class="record-list" v-else>
        <view class="record-card" v-for="item in dayRecords" :key="item.id">
          <view class="record-top">
            <view class="distance-block">
              <text class="distance-value">{{ formatNumber(item.distanceKm) }}</text>
              <text class="distance-unit">公里</text>
            </view>
            <view
              class="record-delete"
              v-if="checkPermi(['ev-drive-records:delete'])"
              @tap.stop="handleDelete(item)"
            >
              <wd-icon name="delete" size="32rpx" color="#c0c4cc" />
            </view>
          </view>

          <view class="record-meta">
            <view class="meta-item">
              <text class="meta-label">耗电</text>
              <text class="meta-value">{{ formatNumber(item.electricityConsumed) }} 度</text>
            </view>
            <view class="meta-item">
              <text class="meta-label">能耗</text>
              <text class="meta-value">{{ formatNumber(item.electricityPerKm) }} 度/公里</text>
            </view>
          </view>
        </view>
      </view>

      <view class="add-record-wrap" v-if="!loading && dayRecords.length === 0">
        <wd-button custom-class="add-record-btn" @click="handleAdd">记一笔</wd-button>
      </view>
    </view>

    <wd-datetime-picker
      v-model="pickerValue"
      v-model:visible="pickerVisible"
      type="year-month"
      title="选择年月"
      :min-date="pickerMinDate"
      :max-date="pickerMaxDate"
      @confirm="handleMonthPick"
    />

    <wd-toast />
    <wd-dialog />
  </view>
</template>

<script setup>
import { ref, computed, getCurrentInstance } from 'vue'
import { onLoad, onPullDownRefresh } from '@dcloudio/uni-app'
import tab from '@/plugins/tab'
import { formatTime } from '@/utils/dateFormat'
import { getEvDriveRecordsPage, delEvDriveRecords } from '@/api/ev-drive/list'
import { checkPermi } from '@/utils/permission'
import { useToast } from '@/uni_modules/wot-ui/components/wd-toast'
import { useDialog } from '@/uni_modules/wot-ui/components/wd-dialog'

const MONTH_PAGE_SIZE = 100
const MAX_PAGE_COUNT = 5
const WEEKDAYS = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']

const { proxy } = getCurrentInstance()
const toast = useToast()
const dialog = useDialog()

const currentMonth = ref(new Date(new Date().getFullYear(), new Date().getMonth(), 1))
const selectedTs = ref(Date.now())
const records = ref([])
const summary = ref({ totalDistanceKm: 0, totalElectricityConsumed: 0, electricityPerKm: 0 })
const loading = ref(false)
const pickerVisible = ref(false)
const pickerValue = ref(currentMonth.value.getTime())
const pickerMinDate = new Date(2000, 0, 1).getTime()
const pickerMaxDate = Date.now()

const toDayTimestamp = (dateLike) => {
  const date = new Date(String(dateLike).slice(0, 10).replace(/-/g, '/'))
  return isNaN(date.getTime()) ? 0 : date.getTime()
}

const isSameMonth = (date, target) =>
  date.getFullYear() === target.getFullYear() && date.getMonth() === target.getMonth()

const monthTitle = computed(
  () => `${currentMonth.value.getFullYear()}年${currentMonth.value.getMonth() + 1}月`
)

const isCurrentMonth = computed(() => isSameMonth(currentMonth.value, new Date()))

const calendarMin = computed(() => currentMonth.value.getTime())

const calendarMax = computed(() => {
  const month = currentMonth.value
  const lastDay = new Date(month.getFullYear(), month.getMonth() + 1, 0)
  return lastDay.getTime() + 24 * 60 * 60 * 1000 - 1
})

const calendarPanelHeight = computed(() => {
  const month = currentMonth.value
  const offset = new Date(month.getFullYear(), month.getMonth(), 1).getDay()
  const daysInMonth = new Date(month.getFullYear(), month.getMonth() + 1, 0).getDate()
  const rows = Math.ceil((offset + daysInMonth) / 7)
  return rows * 60 + (rows - 1) * 4
})

const recordsByDay = computed(() => {
  const map = {}
  records.value.forEach((item) => {
    const key = formatTime(item.driveDate, '{y}-{m}-{d}')
    if (!key) return
    if (!map[key]) map[key] = { distance: 0, count: 0 }
    map[key].distance += Number(item.distanceKm) || 0
    map[key].count += 1
  })
  return map
})

const formatDistance = (value) => {
  const num = Number(value) || 0
  return `${(num >= 100 ? num.toFixed(0) : num.toFixed(1)).replace(/\.0$/, '')}km`
}

// 统一保留两位小数，避免汇总值与明细值的小数位不一致
const formatNumber = (value) => {
  const num = Number(value)
  return isFinite(num) ? num.toFixed(2) : '0.00'
}

// 按当日里程分档，用于日历里 km 的阶梯颜色
const distanceLevel = (distance) => {
  if (distance > 100) return 'level-max'
  if (distance > 50) return 'level-high'
  if (distance > 20) return 'level-mid'
  return 'level-low'
}

const calendarFormatter = computed(() => {
  const map = recordsByDay.value
  const endOfToday = new Date()
  endOfToday.setHours(23, 59, 59, 999)
  const endOfTodayTs = endOfToday.getTime()

  return (day) => {
    const key = formatTime(day.date, '{y}-{m}-{d}')
    const info = map[key]
    // 今天之后的日期禁止选择
    if (day.date > endOfTodayTs) {
      day.disabled = true
    }
    day.customClass = info ? `has-record ${distanceLevel(info.distance)}` : ''
    day.bottomInfo = info ? formatDistance(info.distance) : ''
    return day
  }
})

const selectedDayKey = computed(() => formatTime(selectedTs.value, '{y}-{m}-{d}'))
const selectedDayLabel = computed(() => formatTime(selectedTs.value, '{m}月{d}日'))
const selectedWeekday = computed(() => {
  const date = new Date(selectedTs.value)
  return isNaN(date.getTime()) ? '' : WEEKDAYS[date.getDay()]
})

const dayRecords = computed(() =>
  records.value.filter((item) => formatTime(item.driveDate, '{y}-{m}-{d}') === selectedDayKey.value)
)

const monthRecordCount = computed(() => records.value.length)

const monthQueryParams = computed(() => {
  const month = currentMonth.value
  const lastDay = new Date(month.getFullYear(), month.getMonth() + 1, 0)
  return {
    beginTime: formatTime(month, '{y}-{m}-{d} 00:00:00'),
    endTime: formatTime(lastDay, '{y}-{m}-{d} 23:59:59')
  }
})

// 选中一个月的默认日期：当月取今天，历史月份取最后一条有记录的日期
const selectDefaultDay = () => {
  const now = new Date()
  if (isSameMonth(currentMonth.value, now)) {
    selectedTs.value = new Date(now.getFullYear(), now.getMonth(), now.getDate()).getTime()
    return
  }
  const keys = Object.keys(recordsByDay.value).sort()
  const lastKey = keys[keys.length - 1]
  selectedTs.value = lastKey ? toDayTimestamp(lastKey) : calendarMin.value
}

let fetchSeq = 0

const fetchMonthRecords = async ({ resetSelection = false } = {}) => {
  const seq = ++fetchSeq
  loading.value = true
  const { beginTime, endTime } = monthQueryParams.value
  try {
    const list = []
    let otherInfo = null
    let pageNum = 1
    while (pageNum <= MAX_PAGE_COUNT) {
      const response = await getEvDriveRecordsPage({
        pageNum,
        pageSize: MONTH_PAGE_SIZE,
        params: { beginTime, endTime }
      })
      if (seq !== fetchSeq) return
      if (response.code !== 200) break
      if (pageNum === 1) otherInfo = response.otherInfo
      const pageList = response.data || []
      list.push(...pageList)
      const total = Number(response.total || 0)
      if (list.length >= total || pageList.length < MONTH_PAGE_SIZE) break
      pageNum++
    }

    records.value = list
    summary.value = {
      totalDistanceKm: otherInfo?.totalDistanceKm || 0,
      totalElectricityConsumed: otherInfo?.totalElectricityConsumed || 0,
      electricityPerKm: otherInfo?.electricityPerKm || 0
    }
    if (resetSelection) selectDefaultDay()
  } catch (error) {
    if (seq === fetchSeq) toast.info('获取行驶记录失败')
  } finally {
    if (seq === fetchSeq) {
      loading.value = false
      uni.stopPullDownRefresh()
    }
  }
}

const openMonthPicker = () => {
  pickerValue.value = currentMonth.value.getTime()
  pickerVisible.value = true
}

// 左右滑动切换月份
let touchStartX = 0
let touchStartY = 0

const handleTouchStart = (event) => {
  const touch = event.touches?.[0] || event.changedTouches?.[0]
  if (!touch) return
  touchStartX = touch.clientX
  touchStartY = touch.clientY
}

const handleTouchEnd = (event) => {
  const touch = event.changedTouches?.[0]
  if (!touch) return
  const deltaX = touch.clientX - touchStartX
  const deltaY = touch.clientY - touchStartY
  // 仅响应水平方向的滑动，避免与日历纵向滚动冲突
  if (Math.abs(deltaX) < 60 || Math.abs(deltaX) < Math.abs(deltaY) * 1.5) return
  changeMonth(deltaX < 0 ? 1 : -1)
}

const switchMonth = (nextMonth) => {
  currentMonth.value = nextMonth
  records.value = []
  summary.value = { totalDistanceKm: 0, totalElectricityConsumed: 0, electricityPerKm: 0 }
  selectedTs.value = nextMonth.getTime()
  fetchMonthRecords({ resetSelection: true })
}

const handleMonthPick = ({ value }) => {
  const date = new Date(value)
  if (isNaN(date.getTime())) return
  const now = new Date()
  const currentMonthStart = new Date(now.getFullYear(), now.getMonth(), 1).getTime()
  // 不允许切换到未来的月份
  const nextMonth = new Date(Math.min(new Date(date.getFullYear(), date.getMonth(), 1).getTime(), currentMonthStart))
  if (isSameMonth(nextMonth, currentMonth.value)) return
  switchMonth(nextMonth)
}

const changeMonth = (delta) => {
  if (delta > 0 && isCurrentMonth.value) return
  const base = currentMonth.value
  switchMonth(new Date(base.getFullYear(), base.getMonth() + delta, 1))
}

const handleAdd = () => {
  // 携带当前选中的日期，新增页默认并固定使用该日期
  tab.navigateTo(`/pages/ev-drive/list/add?driveDate=${selectedDayKey.value}`)
}

const handleDelete = (row) => {
  dialog
    .confirm({ msg: '确定要删除这条行驶记录吗？' })
    .then(() => delEvDriveRecords([row.id]))
    .then(() => {
      toast.success('删除成功')
      fetchMonthRecords()
    })
    .catch(() => {})
}

// 供新增页返回时调用，刷新后自动选中新记录对应的日期
const handleQuery = async () => {
  const beforeIds = new Set(records.value.map((item) => item.id))
  await fetchMonthRecords()
  const added = records.value.find((item) => !beforeIds.has(item.id))
  if (added) {
    const ts = toDayTimestamp(added.driveDate)
    if (ts) selectedTs.value = ts
  }
}

onLoad((options) => {
  proxy.$setPageTitle(options.pageTitle)
  fetchMonthRecords({ resetSelection: true })
})

onPullDownRefresh(() => {
  if (loading.value) {
    uni.stopPullDownRefresh()
    return
  }
  fetchMonthRecords()
})

defineExpose({ handleQuery })
</script>

<style lang="scss" scoped>
.ev-drive-calendar-page {
  min-height: 100vh;
  padding: 16rpx 24rpx 24rpx;
  box-sizing: border-box;
  background-color: var(--wot-filled-bottom, #f5f6f8);
}

.calendar-card,
.summary-card {
  background-color: #fff;
  border-radius: 24rpx;
  box-shadow: 0 4rpx 20rpx rgba(31, 35, 41, 0.05);
}

.calendar-card {
  padding: 8rpx 16rpx 12rpx;
  margin-bottom: 16rpx;
}

.calendar-head {
  display: flex;
  align-items: center;
  padding: 0 12rpx 8rpx;

  .month-nav {
    width: 64rpx;
    height: 64rpx;
    display: flex;
    align-items: center;
    justify-content: center;
    border-radius: 50%;
    flex-shrink: 0;

    &:active {
      background-color: rgba(0, 0, 0, 0.04);
    }

    &.is-disabled {
      pointer-events: none;
    }
  }

  .month-title-wrap {
    flex: 1;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;

    .month-title-line {
      display: flex;
      align-items: center;
      gap: 6rpx;
      padding: 4rpx 16rpx;
      border-radius: 24rpx;

      &:active {
        background-color: rgba(0, 0, 0, 0.04);
      }
    }

    .month-title {
      font-size: 32rpx;
      font-weight: 600;
      color: var(--wot-text-main, #1f2329);
      line-height: 40rpx;
    }
  }
}

:deep(.ev-calendar) {
  .wd-month-panel__weeks {
    padding: 8rpx 8rpx;
  }

  .wd-month__days {
    padding: 0 8rpx;
  }

  .wd-month__day.has-record .wd-month__day-text {
    font-weight: 700;
    color: var(--wot-primary-6, #667eea);
  }

  .wd-month__day.has-record .wd-month__day-bottom {
    bottom: 0;
    margin: 0 6px;
    font-size: 20rpx;
    font-weight: 600;
    line-height: 24rpx;
    border-radius: 8rpx;
  }

  // 里程阶梯色：低（绿）/ 中（蓝）/ 高（橙）/ 超高（红）
  .wd-month__day.has-record.level-low .wd-month__day-bottom {
    color: #00b42a;
    background-color: rgba(0, 180, 42, 0.12);
  }

  .wd-month__day.has-record.level-mid .wd-month__day-bottom {
    color: #1677ff;
    background-color: rgba(22, 119, 255, 0.12);
  }

  .wd-month__day.has-record.level-high .wd-month__day-bottom {
    color: #ff6b00;
    background-color: rgba(255, 107, 0, 0.12);
  }

  .wd-month__day.has-record.level-max .wd-month__day-bottom {
    color: #f53f3f;
    background-color: rgba(245, 63, 63, 0.14);
  }

  .wd-month__day.is-selected .wd-month__day-container {
    background: transparent !important;

    &::before {
      content: '';
      position: absolute;
      top: 15px;
      left: 50%;
      width: 30px;
      height: 30px;
      margin-left: -15px;
      border-radius: 50%;
      background-color: var(--wot-primary-6, #667eea);
      z-index: 0;
    }
  }

  .wd-month__day.is-selected .wd-month__day-text {
    position: relative;
    z-index: 1;
    color: #fff;
  }
}

.summary-card {
  padding: 20rpx 24rpx;
  margin-bottom: 16rpx;

  .summary-head {
    display: flex;
    align-items: center;
    gap: 12rpx;

    .label-bar {
      width: 6rpx;
      height: 24rpx;
      border-radius: 3rpx;
      background-color: var(--wot-primary-6, #667eea);
    }

    .summary-title {
      font-size: 26rpx;
      font-weight: 500;
      color: var(--wot-text-secondary, #4e5969);
    }

    .summary-extra {
      margin-left: auto;
      font-size: 22rpx;
      color: var(--wot-text-auxiliary, #8f959e);
    }
  }

  .summary-body {
    display: flex;
    align-items: center;
    margin-top: 14rpx;

    .summary-item {
      flex: 1;
      display: flex;
      flex-direction: column;
      align-items: center;

      .value-line {
        display: flex;
        align-items: baseline;
        gap: 4rpx;
        line-height: 1.2;
      }

      .summary-value {
        font-size: 40rpx;
        font-weight: 700;
        color: var(--wot-text-main, #1f2329);

        &.primary {
          color: var(--wot-primary-6, #667eea);
        }
      }

      .summary-unit {
        font-size: 22rpx;
        color: var(--wot-text-auxiliary, #8f959e);
      }

      .summary-label {
        margin-top: 8rpx;
        font-size: 22rpx;
        color: var(--wot-text-auxiliary, #8f959e);
      }
    }

    .summary-split {
      width: 1rpx;
      height: 52rpx;
      background-color: var(--wot-divider-light, rgba(0, 0, 0, 0.06));
    }
  }
}

.records-section {
  .section-head {
    display: flex;
    align-items: center;
    padding: 0 8rpx 10rpx;

    .section-date {
      display: flex;
      align-items: baseline;
      gap: 12rpx;

      .date-text {
        font-size: 30rpx;
        font-weight: 600;
        color: var(--wot-text-main, #1f2329);
      }

      .date-week {
        font-size: 24rpx;
        color: var(--wot-text-auxiliary, #8f959e);
      }
    }
  }

  .state-box {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    padding: 24rpx 40rpx 28rpx;
    background-color: #fff;
    border-radius: 24rpx;

    .state-text {
      margin-top: 16rpx;
      font-size: 24rpx;
      color: var(--wot-text-auxiliary, #8f959e);
    }
  }

  :deep(.day-empty) {
    padding: 16rpx 0 8rpx;
  }

  .add-record-wrap {
    display: flex;
    justify-content: center;
    margin-top: 16rpx;
    margin-bottom: calc(4rpx + env(safe-area-inset-bottom));

    :deep(.add-record-btn) {
      height: 72rpx;
      padding: 0 56rpx;
      border: none;
      border-radius: 36rpx;
      background: linear-gradient(135deg, #667eea, #764ba2) !important;
      box-shadow: 0 8rpx 18rpx rgba(102, 126, 234, 0.28);

      &::after {
        border: none;
      }

      &:active {
        opacity: 0.85;
      }

      .wd-button__text {
        font-size: 26rpx;
        font-weight: 500;
        color: #ffffff;
        letter-spacing: 1rpx;
      }
    }
  }

  .record-card {
    position: relative;
    padding: 26rpx 28rpx;
    margin-bottom: 20rpx;
    background-color: #fff;
    border-radius: 24rpx;
    box-shadow: 0 4rpx 16rpx rgba(31, 35, 41, 0.05);
    transition: transform 0.2s ease, opacity 0.2s ease;

    &:last-child {
      margin-bottom: 0;
    }

    &:active {
      transform: scale(0.985);
      opacity: 0.94;
    }
  }

  .record-top {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;

    .distance-block {
      display: flex;
      align-items: baseline;
      gap: 6rpx;

      .distance-value {
        font-size: 52rpx;
        font-weight: 700;
        line-height: 1.1;
        color: var(--wot-text-main, #1f2329);
      }

      .distance-unit {
        font-size: 24rpx;
        color: var(--wot-text-auxiliary, #8f959e);
      }
    }

    .record-delete {
      width: 56rpx;
      height: 56rpx;
      display: flex;
      align-items: center;
      justify-content: center;
      border-radius: 50%;

      &:active {
        background-color: #f5f6f8;
      }
    }
  }

  .record-meta {
    display: flex;
    gap: 20rpx;
    margin-top: 16rpx;

    .meta-item {
      flex: 1;
      padding: 14rpx 20rpx;
      border-radius: 16rpx;
      background-color: var(--wot-filled-bottom, #f7f8fa);
      display: flex;
      align-items: baseline;
      justify-content: space-between;

      .meta-label {
        font-size: 24rpx;
        color: var(--wot-text-auxiliary, #8f959e);
      }

      .meta-value {
        font-size: 26rpx;
        font-weight: 600;
        color: var(--wot-text-main, #1f2329);
      }
    }
  }
}
</style>
