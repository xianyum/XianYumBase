<template>
  <view class="cache-page">
    <!-- 首次加载骨架屏 -->
    <view v-if="loading && !loaded" class="skeleton-wrap">
      <view v-for="i in 3" :key="i" class="section-card">
        <wd-skeleton theme="paragraph" animation="gradient" />
      </view>
    </view>

    <template v-else-if="hasData">
      <!-- 概览 -->
      <view class="overview-card">
        <view class="overview-head">
          <view class="overview-title-wrap">
            <view class="overview-title">Redis 缓存服务</view>
            <view class="overview-sub">实时查看运行状态、命令调用分布与内存使用情况</view>
          </view>
          <view class="refresh-btn" :class="{ 'is-loading': loading }" @tap="handleRefresh">
            <wd-icon name="refresh" size="32rpx" color="#667eea" />
          </view>
        </view>

        <view class="kpi-grid">
          <view v-for="item in kpiItems" :key="item.label" class="kpi-item">
            <view class="kpi-icon-box">
              <wd-icon
                  class-prefix="icon"
                  :name="item.icon"
                  size="28rpx"
                  color="#667eea"
                  custom-class="kpi-icon"
              />
            </view>
            <view class="kpi-content">
              <view class="kpi-label">{{ item.label }}</view>
              <view class="kpi-value">
                <text class="kpi-value-text">{{ item.value }}</text>
                <text v-if="item.unit" class="kpi-unit">{{ item.unit }}</text>
              </view>
            </view>
          </view>
        </view>

        <view v-if="updatedAt" class="overview-foot">
          <view class="status-dot"></view>
          <text>数据更新于 {{ updatedAt }}</text>
        </view>
      </view>

      <!-- 内存使用 -->
      <view class="section-card">
        <view class="section-head">
          <view class="section-dot"></view>
          <text class="section-title">内存使用</text>
          <text class="section-extra">{{ memoryUsage.label }}</text>
        </view>

        <view class="memory-main">
          <view class="memory-value" :style="{ color: memoryColor }">
            {{ info.used_memory_human || '-' }}
          </view>
          <view class="memory-percent" :style="{ color: memoryColor, background: memoryBg }">
            {{ formatPercent(memoryUsage.percent) }}
          </view>
        </view>
        <wd-progress
            :percentage="memoryUsage.percent"
            :color="memoryColor"
            :duration="12"
            hide-text
            custom-class="memory-progress"
        />

        <view class="meta-list">
          <view v-for="item in memoryMeta" :key="item.label" class="meta-row">
            <view class="meta-label-wrap">
              <text class="meta-label">{{ item.label }}</text>
              <view v-if="item.tip" class="tip-icon" @tap="showTipKey = showTipKey === item.label ? '' : item.label">
                <wd-icon name="question-circle" size="26rpx" color="#c2c8d2" />
              </view>
            </view>
            <text class="meta-value">{{ item.value }}</text>
          </view>
        </view>
        <view v-if="showTipKey === '内存碎片率'" class="tip-panel">
          <text v-for="(line, index) in FRAGMENTATION_TIPS" :key="index" class="tip-line">{{ line }}</text>
        </view>
      </view>

      <!-- 命令统计 -->
      <view class="section-card">
        <view class="section-head">
          <view class="section-dot"></view>
          <text class="section-title">命令统计</text>
          <text class="section-extra">共 {{ formatNumber(commandTotal) }} 次调用</text>
        </view>

        <view v-if="topCommands.length" class="command-list">
          <view v-for="(item, index) in topCommands" :key="item.name" class="command-item">
            <view class="command-head">
              <text class="command-rank">{{ index + 1 }}</text>
              <text class="command-name">{{ item.name }}</text>
              <text class="command-count">{{ formatNumber(item.value) }}</text>
              <text class="command-percent">{{ item.percent }}%</text>
            </view>
            <view class="command-track">
              <view
                  class="command-bar"
                  :style="{ width: item.barWidth }"
              ></view>
            </view>
          </view>
        </view>
        <view v-else class="empty-tip">暂无命令统计数据</view>
      </view>

      <!-- 实例信息 -->
      <view class="section-card">
        <view class="section-head">
          <view class="section-dot"></view>
          <text class="section-title">实例信息</text>
        </view>
        <view class="info-grid">
          <view v-for="item in instanceInfo" :key="item.label" class="info-item">
            <text class="info-label">{{ item.label }}</text>
            <view class="info-value-wrap">
              <view
                  v-if="item.status"
                  class="info-status-dot"
                  :class="item.status === 'success' ? 'is-success' : 'is-danger'"
              ></view>
              <text class="info-value" :class="{ 'is-success': item.status === 'success', 'is-danger': item.status === 'danger' }">
                {{ item.value }}
              </text>
            </view>
          </view>
        </view>
      </view>
    </template>

    <view v-else-if="loaded" class="section-card empty-card">
      <wd-empty tip="暂无缓存监控数据">
        <template #bottom>
          <wd-button size="small" custom-class="retry-btn" @click="handleRefresh">重新加载</wd-button>
        </template>
      </wd-empty>
    </view>

    <wd-toast />
  </view>
</template>

<script setup>
import { ref, computed, getCurrentInstance } from 'vue'
import { onLoad, onPullDownRefresh } from '@dcloudio/uni-app'
import { getCache } from '@/api/monitor/cache.js'
import { formatTime } from '@/utils/dateFormat'
import { useToast } from '@/uni_modules/wot-ui/components/wd-toast'

const { proxy } = getCurrentInstance()
const toast = useToast()

// 内存碎片率说明：无量纲比值，正常区间 1.0 ~ 1.5
const FRAGMENTATION_TIPS = [
  '计算方式：内存碎片率 = Redis 实际占用的物理内存(RSS) / 分配内存，为无量纲比值。',
  '正常范围：1.0 ~ 1.5。',
  '异常判断：明显大于 1.5 通常存在内存碎片；小于 1 说明可能发生了 swap。'
]

const cache = ref({})
const loading = ref(false)
const loaded = ref(false)
const updatedAt = ref('')
const showTipKey = ref('')

const info = computed(() => cache.value.info || {})
const hasData = computed(() => Object.keys(cache.value).length > 0)

/**
 * 数值转数字，空值或非法值返回 -1
 */
const toNumber = (value) => {
  if (value === null || value === undefined || value === '') return -1
  const num = Number(value)
  return Number.isFinite(num) ? num : -1
}

/**
 * 数字千分位格式化
 */
const formatNumber = (value) => {
  const num = toNumber(value)
  if (num < 0) return '--'
  const [integer, decimal] = String(num).split('.')
  const grouped = integer.replace(/\B(?=(\d{3})+(?!\d))/g, ',')
  return decimal ? `${grouped}.${decimal}` : grouped
}

/**
 * 内存容量转字节数，优先使用原始字节字段，缺失时解析人类可读值
 */
const memoryToBytes = (raw, human) => {
  const bytes = toNumber(raw)
  if (bytes > 0) return bytes
  const text = String(human || '').trim()
  const size = parseFloat(text)
  if (!Number.isFinite(size)) return 0
  const unit = text.slice(-1).toUpperCase()
  const factor = { K: 1024, M: 1024 ** 2, G: 1024 ** 3, T: 1024 ** 4 }[unit] || 1
  return size * factor
}

/**
 * 百分比保留一位小数
 */
const formatPercent = (value) => `${Number(Number(value).toFixed(1))}%`

// Redis 启动至今的秒数，优先使用 uptime_in_seconds
const uptimeSeconds = computed(() => {
  const source = info.value
  const seconds = toNumber(source.uptime_in_seconds)
  if (seconds >= 0) return seconds
  const days = toNumber(source.uptime_in_days)
  return days >= 0 ? days * 86400 : -1
})

// 概览区运行时长：按最大单位展示
const uptimeKpi = computed(() => {
  const seconds = uptimeSeconds.value
  if (seconds < 0) return { value: '--', unit: '' }
  const days = Math.floor(seconds / 86400)
  if (days > 0) return { value: days, unit: '天' }
  const hours = Math.floor(seconds / 3600)
  if (hours > 0) return { value: hours, unit: '小时' }
  const minutes = Math.floor(seconds / 60)
  if (minutes > 0) return { value: minutes, unit: '分钟' }
  return { value: Math.floor(seconds), unit: '秒' }
})

// 实例信息中的完整运行时长
const uptimeText = computed(() => {
  const seconds = uptimeSeconds.value
  if (seconds < 0) return '--'
  const days = Math.floor(seconds / 86400)
  const hours = Math.floor((seconds % 86400) / 3600)
  const minutes = Math.floor((seconds % 3600) / 60)
  if (days > 0) return `${days} 天 ${hours} 小时`
  if (hours > 0) return `${hours} 小时 ${minutes} 分`
  if (minutes > 0) return `${minutes} 分`
  return `${Math.floor(seconds)} 秒`
})

// 顶部四个核心指标
const kpiItems = computed(() => [
  {
    label: 'Key 数量',
    value: cache.value.dbSize != null && toNumber(cache.value.dbSize) >= 0 ? formatNumber(cache.value.dbSize) : '--',
    unit: '',
    icon: 'api-key'
  },
  {
    label: '使用内存',
    value: info.value.used_memory_human || '--',
    unit: '',
    icon: 'neicun-copy'
  },
  {
    label: '已连接客户端',
    value: info.value.connected_clients != null && toNumber(info.value.connected_clients) >= 0
      ? formatNumber(info.value.connected_clients)
      : '--',
    unit: '',
    icon: 'zaixianyonghu'
  },
  {
    label: '运行时长',
    value: uptimeKpi.value.value,
    unit: uptimeKpi.value.unit,
    icon: 'cpu'
  }
])

// 按调用次数降序排序后的命令统计
const sortedCommands = computed(() =>
  (Array.isArray(cache.value.commandStats) ? cache.value.commandStats : [])
    .map((item) => ({
      name: String(item.name || ''),
      value: Math.max(toNumber(item.value), 0)
    }))
    .filter((item) => item.name)
    .sort((a, b) => b.value - a.value)
)

// 仅展示调用次数 Top 12 的命令
const topCommands = computed(() => {
  const total = sortedCommands.value.reduce((sum, item) => sum + item.value, 0)
  const max = sortedCommands.value.length ? sortedCommands.value[0].value : 0
  return sortedCommands.value.slice(0, 12).map((item) => {
    const percent = total > 0 ? (item.value / total) * 100 : 0
    const ratio = max > 0 ? (item.value / max) * 100 : 0
    return {
      ...item,
      percent: percent.toFixed(2),
      barWidth: `${Math.max(ratio, 2)}%`
    }
  })
})

const commandTotal = computed(() => sortedCommands.value.reduce((sum, item) => sum + item.value, 0))

// 内存使用率：优先按上限计算，未设置上限时按历史峰值计算
const memoryUsage = computed(() => {
  const source = info.value
  const used = memoryToBytes(source.used_memory, source.used_memory_human)
  const max = memoryToBytes(source.maxmemory, source.maxmemory_human)
  const peak = memoryToBytes(source.used_memory_peak, source.used_memory_peak_human)
  if (max > 0 && used >= 0) {
    const percent = Math.min(100, Math.max(0, (used / max) * 100))
    return { percent, label: `上限 ${source.maxmemory_human || '-'}` }
  }
  if (peak > 0 && used >= 0) {
    const percent = Math.min(100, Math.max(0, (used / peak) * 100))
    return { percent, label: `峰值 ${source.used_memory_peak_human || '-'}` }
  }
  return { percent: 0, label: '已用内存' }
})

// 内存使用率配色：75% 以上预警，90% 以上告警
const memoryColor = computed(() => {
  const percent = memoryUsage.value.percent
  if (percent >= 90) return '#f56c6c'
  if (percent >= 75) return '#e6a23c'
  return '#667eea'
})

const memoryBg = computed(() => {
  const percent = memoryUsage.value.percent
  if (percent >= 90) return 'rgba(245, 108, 108, 0.12)'
  if (percent >= 75) return 'rgba(230, 162, 60, 0.14)'
  return 'rgba(102, 126, 234, 0.1)'
})

// 内存面板底部元信息
const memoryMeta = computed(() => {
  const source = info.value
  return [
    {
      label: '内存上限',
      value: toNumber(source.maxmemory) > 0 ? source.maxmemory_human : '未设置'
    },
    { label: '历史峰值', value: source.used_memory_peak_human || '--' },
    { label: '内存碎片率', value: source.mem_fragmentation_ratio || '--', tip: true }
  ]
})

// Redis 运行模式文案
const redisModeText = computed(() => {
  const mode = String(info.value.redis_mode || '')
  if (!mode) return '--'
  return mode === 'standalone' ? '单机' : '集群'
})

// AOF 持久化状态，兼容字符串与数字
const aofStatus = computed(() => {
  const raw = info.value.aof_enabled
  if (raw === null || raw === undefined || raw === '') return { value: '--', status: '' }
  const disabled = Number(raw) === 0
  return disabled
    ? { value: '未开启', status: 'danger' }
    : { value: '已开启', status: 'success' }
})

// RDB 最近保存状态
const rdbStatus = computed(() => {
  const raw = String(info.value.rdb_last_bgsave_status || '')
  if (!raw) return { value: '--', status: '' }
  return raw === 'ok'
    ? { value: '成功', status: 'success' }
    : { value: raw, status: 'danger' }
})

// 实例基础信息与运行指标
const instanceInfo = computed(() => {
  const source = info.value
  const cpu = parseFloat(source.used_cpu_user_children)
  const maxmemory = toNumber(source.maxmemory)
  return [
    { label: 'Redis 版本', value: source.redis_version || '--' },
    { label: '运行模式', value: redisModeText.value },
    { label: '端口', value: source.tcp_port || '--' },
    { label: '客户端数', value: source.connected_clients != null ? formatNumber(source.connected_clients) : '--' },
    { label: '运行时间', value: uptimeText.value },
    { label: '使用 CPU', value: Number.isFinite(cpu) ? cpu.toFixed(2) : '--' },
    { label: 'AOF 持久化', value: aofStatus.value.value, status: aofStatus.value.status },
    { label: 'RDB 最近保存', value: rdbStatus.value.value, status: rdbStatus.value.status },
    {
      label: '网络入口',
      value: source.instantaneous_input_kbps != null ? `${source.instantaneous_input_kbps} kps` : '--'
    },
    {
      label: '网络出口',
      value: source.instantaneous_output_kbps != null ? `${source.instantaneous_output_kbps} kps` : '--'
    },
    { label: '内存配置', value: maxmemory > 0 ? source.maxmemory_human || '--' : '未限制' },
    { label: '内存碎片率', value: source.mem_fragmentation_ratio || '--' }
  ]
})

/**
 * 加载缓存监控数据
 * @param {boolean} showSuccess 是否展示刷新成功提示
 */
const loadData = async (showSuccess = false) => {
  if (loading.value) return
  loading.value = true
  try {
    const res = await getCache()
    cache.value = res.data || {}
    updatedAt.value = formatTime(Date.now(), '{h}:{i}:{s}')
    if (showSuccess) toast.success('刷新成功')
  } catch (error) {
    // 请求异常已由拦截器提示
  } finally {
    loading.value = false
    loaded.value = true
  }
}

/**
 * 手动刷新
 */
const handleRefresh = () => {
  loadData(true)
}

onLoad((options) => {
  proxy.$setPageTitle(options.pageTitle || '缓存监控')
  loadData()
})

onPullDownRefresh(() => {
  loadData().finally(() => uni.stopPullDownRefresh())
})
</script>

<style lang="scss" scoped>
$page-bg: #f5f7fa;
$card-bg: #ffffff;
$card-radius: 28rpx;
$card-border: 1rpx solid #edeff5;
$card-shadow: 0 6rpx 24rpx rgba(31, 41, 55, 0.04);
$text-main: #1f2430;
$text-sub: #5f6672;
$text-muted: #9aa2b1;
$line: #f1f3f8;
$brand-light: rgba(102, 126, 234, 0.08);

.cache-page {
  min-height: 100vh;
  padding: 24rpx;
  padding-bottom: calc(40rpx + env(safe-area-inset-bottom));
  box-sizing: border-box;
  background: $page-bg;

  :deep(.kpi-icon) {
    font-family: 'iconfont' !important;
  }
}

.section-card,
.overview-card {
  padding: 26rpx 28rpx;
  background: $card-bg;
  border-radius: $card-radius;
  border: $card-border;
  box-shadow: $card-shadow;
  box-sizing: border-box;
}

.overview-card {
  margin-bottom: 20rpx;
  background: linear-gradient(150deg, rgba(102, 126, 234, 0.06) 0%, rgba(255, 255, 255, 0) 52%), $card-bg;
}

.section-card + .section-card {
  margin-top: 20rpx;
}

/* 概览 */
.overview-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
}

.overview-title-wrap {
  flex: 1;
  min-width: 0;
  padding-right: 20rpx;
}

.overview-title {
  font-size: 32rpx;
  font-weight: 600;
  color: $text-main;
  line-height: 1.35;
}

.overview-sub {
  margin-top: 8rpx;
  font-size: 22rpx;
  color: $text-muted;
  line-height: 1.45;
}

.refresh-btn {
  flex-shrink: 0;
  width: 64rpx;
  height: 64rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  background: #ffffff;
  border: 1rpx solid #e8ebf4;
  box-shadow: 0 4rpx 12rpx rgba(31, 41, 55, 0.05);
  transition: transform 0.2s ease;

  &:active {
    transform: scale(0.94);
  }

  &.is-loading :deep(.wd-icon) {
    animation: spin 1s linear infinite;
  }
}

@keyframes spin {
  from {
    transform: rotate(0deg);
  }
  to {
    transform: rotate(360deg);
  }
}

.kpi-grid {
  display: flex;
  flex-wrap: wrap;
  margin: 22rpx 0 0;
  padding: 16rpx 0 0;
  border-top: 1rpx solid $line;
}

.kpi-item {
  width: 50%;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14rpx 0;
  box-sizing: border-box;

  &:nth-child(3),
  &:nth-child(4) {
    border-top: 1rpx solid $line;
  }

  &:nth-child(odd) {
    padding-right: 18rpx;
  }

  &:nth-child(even) {
    padding-left: 18rpx;
    border-left: 1rpx solid $line;
  }
}

.kpi-content {
  flex: 1;
  min-width: 0;
}

.kpi-icon-box {
  flex-shrink: 0;
  width: 44rpx;
  height: 44rpx;
  margin-right: 12rpx;
  border-radius: 14rpx;
  background: $brand-light;
  display: flex;
  align-items: center;
  justify-content: center;
}

.kpi-label {
  font-size: 21rpx;
  color: $text-muted;
  line-height: 1.3;
}

.kpi-value {
  margin-top: 4rpx;
  display: flex;
  align-items: baseline;
  min-width: 0;
}

.kpi-value-text {
  font-size: 31rpx;
  font-weight: 600;
  color: $text-main;
  line-height: 1.25;
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.kpi-unit {
  margin-left: 6rpx;
  font-size: 21rpx;
  color: $text-muted;
  flex-shrink: 0;
}

.overview-foot {
  display: flex;
  align-items: center;
  margin-top: 4rpx;
  padding-top: 20rpx;
  border-top: 1rpx solid $line;
  font-size: 21rpx;
  color: $text-muted;
}

.status-dot {
  width: 10rpx;
  height: 10rpx;
  margin-right: 10rpx;
  border-radius: 50%;
  background: #52c41a;
  box-shadow: 0 0 0 4rpx rgba(82, 196, 26, 0.12);
}

/* 区块标题 */
.section-head {
  display: flex;
  align-items: center;
  margin-bottom: 6rpx;
  padding-bottom: 18rpx;
  border-bottom: 1rpx solid $line;
}

.section-dot {
  width: 8rpx;
  height: 8rpx;
  margin-right: 12rpx;
  border-radius: 50%;
  background: linear-gradient(135deg, #667eea, #764ba2);
}

.section-title {
  font-size: 27rpx;
  font-weight: 600;
  color: $text-main;
}

.section-extra {
  margin-left: auto;
  font-size: 22rpx;
  color: $text-muted;
}

/* 内存使用 */
.memory-main {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 24rpx;
}

.memory-value {
  font-size: 40rpx;
  font-weight: 600;
  line-height: 1.2;
  font-variant-numeric: tabular-nums;
}

.memory-percent {
  flex-shrink: 0;
  margin-left: 16rpx;
  padding: 3rpx 14rpx;
  border-radius: 999rpx;
  font-size: 22rpx;
  font-weight: 600;
  font-variant-numeric: tabular-nums;
  line-height: 1.5;
}

.memory-progress {
  margin-top: 18rpx;
  --wot-progress-height: 12rpx;
  --wot-progress-bar-height: 12rpx;
  --wot-progress-bg: #f0f2f8;
}

.meta-list {
  margin-top: 22rpx;
  padding-top: 4rpx;
  border-top: 1rpx solid $line;
}

.meta-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16rpx 0;

  & + .meta-row {
    border-top: 1rpx dashed $line;
  }
}

.meta-label-wrap {
  display: flex;
  align-items: center;
}

.meta-label {
  font-size: 24rpx;
  color: $text-muted;
}

.tip-icon {
  margin-left: 8rpx;
  padding: 4rpx;
  display: flex;
  align-items: center;
}

.meta-value {
  font-size: 25rpx;
  font-weight: 500;
  color: $text-sub;
  font-variant-numeric: tabular-nums;
}

.tip-panel {
  margin-top: 4rpx;
  padding: 16rpx 18rpx;
  border-radius: 16rpx;
  background: #f7f8fc;
  border: 1rpx solid #f1f3f9;
  display: flex;
  flex-direction: column;
}

.tip-line {
  font-size: 21rpx;
  color: $text-muted;
  line-height: 1.65;
}

.tip-line + .tip-line {
  margin-top: 4rpx;
}

/* 命令统计 */
.command-list {
  padding-top: 18rpx;
}

.command-item + .command-item {
  margin-top: 20rpx;
}

.command-head {
  display: flex;
  align-items: center;
  margin-bottom: 10rpx;
}

.command-rank {
  flex-shrink: 0;
  width: 34rpx;
  font-size: 21rpx;
  color: #c2c8d4;
  font-variant-numeric: tabular-nums;
}

.command-name {
  flex: 1;
  min-width: 0;
  font-family: 'SFMono-Regular', Menlo, Consolas, 'Liberation Mono', monospace;
  font-size: 24rpx;
  font-weight: 500;
  color: $text-main;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.command-count {
  flex-shrink: 0;
  margin-left: 16rpx;
  font-size: 24rpx;
  font-weight: 600;
  color: $text-sub;
  font-variant-numeric: tabular-nums;
}

.command-percent {
  flex-shrink: 0;
  width: 110rpx;
  text-align: right;
  font-size: 22rpx;
  color: $text-muted;
  font-variant-numeric: tabular-nums;
}

.command-track {
  height: 12rpx;
  border-radius: 999rpx;
  background: #f4f7fb;
  overflow: hidden;
}

.command-bar {
  height: 100%;
  border-radius: 999rpx;
  background: linear-gradient(90deg, #8ec8ff 0%, #667eea 100%);
}

.empty-tip {
  padding: 40rpx 0 20rpx;
  text-align: center;
  font-size: 24rpx;
  color: #c2c8d4;
}

/* 实例信息 */
.info-grid {
  display: flex;
  flex-wrap: wrap;
  padding-top: 8rpx;
}

.info-item {
  width: 50%;
  padding: 18rpx 0;
  box-sizing: border-box;
  border-bottom: 1rpx solid $line;
  display: flex;
  flex-direction: column;
  min-width: 0;

  &:nth-child(odd) {
    padding-right: 16rpx;
  }

  &:nth-child(even) {
    padding-left: 16rpx;
    border-left: 1rpx solid $line;
  }

  &:nth-last-child(1),
  &:nth-last-child(2) {
    border-bottom: none;
    padding-bottom: 4rpx;
  }
}

.info-label {
  font-size: 21rpx;
  color: $text-muted;
  line-height: 1.3;
}

.info-value-wrap {
  display: flex;
  align-items: center;
  margin-top: 8rpx;
  min-width: 0;
}

.info-status-dot {
  flex-shrink: 0;
  width: 10rpx;
  height: 10rpx;
  margin-right: 8rpx;
  border-radius: 50%;

  &.is-success {
    background: #52c41a;
  }

  &.is-danger {
    background: #f5222d;
  }
}

.info-value {
  flex: 1;
  min-width: 0;
  font-size: 25rpx;
  font-weight: 500;
  color: $text-main;
  line-height: 1.4;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

/* 骨架屏与空态 */
.skeleton-wrap {
  .section-card + .section-card {
    margin-top: 20rpx;
  }
}

.empty-card {
  padding-top: 50rpx;

  .retry-btn {
    margin-top: 24rpx;
  }
}
</style>
