<template>
  <view class="server-page">
    <!-- 首次加载骨架屏 -->
    <view v-if="loading && !loaded" class="skeleton-wrap">
      <view v-for="i in 3" :key="i" class="section-card">
        <wd-skeleton theme="paragraph" animation="gradient" />
      </view>
    </view>

    <template v-else-if="hasData">
      <!-- 服务器概览 -->
      <view class="overview-card">
        <view class="overview-head">
          <view class="overview-title-wrap">
            <view class="overview-title">{{ sys.computerName || '未知服务器' }}</view>
            <view class="overview-sub">
              {{ sys.osName || '-' }}<text v-if="sys.osArch"> · {{ sys.osArch }}</text>
            </view>
          </view>
          <view class="refresh-btn" :class="{ 'is-loading': loading }" @tap="handleRefresh">
            <wd-icon name="refresh" size="32rpx" color="#667eea" />
          </view>
        </view>

        <view class="overview-metrics">
          <view class="overview-metric ip-metric">
            <text class="metric-label">服务器 IP</text>
            <text class="metric-value mono">{{ sys.computerIp || '-' }}</text>
          </view>
          <view class="metric-divider"></view>
          <view class="overview-metric">
            <text class="metric-label">API 版本</text>
            <text class="metric-value">{{ sys.version || '-' }}</text>
          </view>
          <view class="metric-divider"></view>
          <view class="overview-metric uptime-metric">
            <text class="metric-label">持续运行</text>
            <text class="metric-value">{{ runTimeText }}</text>
          </view>
        </view>

        <view v-if="updatedAt" class="overview-foot">
          <view class="status-dot"></view>
          <text>数据更新于 {{ updatedAt }}</text>
        </view>
      </view>

      <!-- 资源使用 -->
      <view class="section-card">
        <view class="section-head">
          <view class="section-dot"></view>
          <text class="section-title">资源使用</text>
        </view>

        <view
            v-for="(item, index) in resources"
            :key="item.key"
            class="res-item"
            :class="{ 'is-last': index === resources.length - 1 }"
        >
          <view class="res-head">
            <view class="res-name">
              <view class="res-icon-box">
                <wd-icon
                    class-prefix="icon"
                    :name="item.icon"
                    size="30rpx"
                    color="#667eea"
                    custom-class="res-icon"
                />
              </view>
              <text class="res-label">{{ item.name }}</text>
            </view>
            <view class="res-value" :style="{ color: levelColor(item.percent) }">
              {{ formatPercentValue(item.percent) }}<text v-if="item.percent >= 0" class="res-unit">%</text>
            </view>
          </view>
          <wd-progress
              :percentage="item.bar"
              :color="levelColor(item.percent)"
              :duration="12"
              hide-text
              custom-class="res-progress"
          />
          <view class="res-detail">{{ item.detail }}</view>
        </view>
      </view>

      <!-- 运行环境 -->
      <view class="section-card">
        <view class="section-head">
          <view class="section-dot"></view>
          <text class="section-title">运行环境</text>
        </view>
        <view v-for="row in envRows" :key="row.label" class="kv-row">
          <text class="kv-label">{{ row.label }}</text>
          <text class="kv-value">{{ row.value }}</text>
        </view>
      </view>

      <!-- 路径与参数 -->
      <view class="section-card">
        <view class="section-head">
          <view class="section-dot"></view>
          <text class="section-title">路径与参数</text>
        </view>
        <view v-for="row in pathRows" :key="row.label" class="path-item">
          <view class="path-head">
            <text class="path-label">{{ row.label }}</text>
            <view v-if="row.value !== '-'" class="copy-btn" @tap="handleCopy(row.value)">
              <wd-icon name="copy" size="24rpx" color="#8b93a8" />
              <text class="copy-text">复制</text>
            </view>
          </view>
          <text class="path-value">{{ row.value }}</text>
        </view>
      </view>

      <!-- 磁盘状态 -->
      <view class="section-card">
        <view class="section-head">
          <view class="section-dot"></view>
          <text class="section-title">磁盘状态</text>
          <text v-if="diskRows.length" class="section-extra">{{ diskRows.length }} 块磁盘</text>
        </view>

        <view v-if="diskRows.length" class="disk-list">
          <view v-for="(disk, index) in diskRows" :key="index" class="disk-item">
            <view class="disk-head">
              <view class="disk-name">
                <view class="disk-icon-box">
                  <wd-icon
                      class-prefix="icon"
                      name="cipanzhuangtai"
                      size="28rpx"
                      color="#667eea"
                      custom-class="disk-icon"
                  />
                </view>
                <text class="disk-path">{{ disk.dirName || '-' }}</text>
              </view>
              <text
                  class="disk-percent"
                  :style="{ color: levelColor(disk.percent), background: levelBg(disk.percent) }"
              >
                {{ formatPercent(disk.percent) }}
              </text>
            </view>
            <wd-progress
                :percentage="disk.bar"
                :color="levelColor(disk.percent)"
                :duration="12"
                hide-text
                custom-class="res-progress"
            />
            <view class="disk-stats">
              <view class="disk-stat">
                <text class="disk-stat-label">总容量</text>
                <text class="disk-stat-value">{{ disk.total || '-' }}</text>
              </view>
              <view class="disk-stat-divider"></view>
              <view class="disk-stat">
                <text class="disk-stat-label">已用</text>
                <text class="disk-stat-value">{{ disk.used || '-' }}</text>
              </view>
              <view class="disk-stat-divider"></view>
              <view class="disk-stat">
                <text class="disk-stat-label">可用</text>
                <text class="disk-stat-value">{{ disk.free || '-' }}</text>
              </view>
            </view>
          </view>
        </view>
        <view v-else class="empty-tip">暂无磁盘数据</view>
      </view>
    </template>

    <view v-else-if="loaded" class="section-card empty-card">
      <wd-empty tip="暂无服务器数据">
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
import { getServer } from '@/api/monitor/server.js'
import { formatTime } from '@/utils/dateFormat'
import { useToast } from '@/uni_modules/wot-ui/components/wd-toast'

const { proxy } = getCurrentInstance()
const toast = useToast()

const server = ref({})
const loading = ref(false)
const loaded = ref(false)
const updatedAt = ref('')

const cpu = computed(() => server.value.cpu || {})
const mem = computed(() => server.value.mem || {})
const jvm = computed(() => server.value.jvm || {})
const sys = computed(() => server.value.sys || {})
const disks = computed(() => (Array.isArray(server.value.sysFiles) ? server.value.sysFiles : []))
const hasData = computed(() => Object.keys(server.value).length > 0)

// 接口数值可能为字符串，统一转数字并兜底（非法值返回 -1）
const toNumber = (value) => {
  if (value === null || value === undefined || value === '') return -1
  const num = Number(value)
  return Number.isFinite(num) ? num : -1
}

const clampPercent = (value) => {
  const num = toNumber(value)
  if (num < 0) return 0
  return Math.min(num, 100)
}

// 使用率统一格式化：percent 用于展示（无值返回 -1），bar 用于进度条（0~100）
const usageMetric = (value) => {
  const num = toNumber(value)
  const percent = num < 0 ? -1 : Math.min(num, 100)
  return { percent, bar: percent < 0 ? 0 : percent }
}

const formatPercentValue = (value) => {
  const num = toNumber(value)
  if (num < 0) return '-'
  return String(Number(num.toFixed(1)))
}

const formatPercent = (value) => {
  const text = formatPercentValue(value)
  return text === '-' ? '-' : `${text}%`
}

const formatNumber = (value, digits = 1) => {
  const num = toNumber(value)
  if (num < 0) return '-'
  return String(Number(num.toFixed(digits)))
}

// 使用率配色：低于 70% 正常，70% 以上预警，85% 以上告警
const levelColor = (percent) => {
  if (percent < 0) return '#c2c8d4'
  if (percent >= 85) return '#f56c6c'
  if (percent >= 70) return '#e6a23c'
  return '#67c23a'
}

const levelBg = (percent) => {
  if (percent < 0) return 'rgba(194, 200, 212, 0.16)'
  if (percent >= 85) return 'rgba(245, 108, 108, 0.12)'
  if (percent >= 70) return 'rgba(230, 162, 60, 0.14)'
  return 'rgba(103, 194, 58, 0.12)'
}

// CPU 空闲率反推总占用，缺失时用用户 + 系统使用率兜底
const cpuUsage = computed(() => {
  const free = toNumber(cpu.value.free)
  if (free >= 0) return clampPercent(100 - free)
  return clampPercent(toNumber(cpu.value.used) + toNumber(cpu.value.sys))
})

// 交换区总量为 0 表示服务器未启用 Swap
const swapEnabled = computed(() => toNumber(mem.value.swapTotal) > 0)

const resources = computed(() => [
  {
    key: 'cpu',
    icon: 'cpu',
    name: 'CPU',
    percent: cpuUsage.value,
    bar: cpuUsage.value,
    detail: [
      cpu.value.cpuNum ? `${cpu.value.cpuNum} 核心` : '',
      `用户 ${formatPercent(cpu.value.used)}`,
      `系统 ${formatPercent(cpu.value.sys)}`,
      `空闲 ${formatPercent(cpu.value.free)}`
    ].filter(Boolean).join(' · ')
  },
  {
    key: 'mem',
    icon: 'neicun-copy',
    name: '物理内存',
    ...usageMetric(mem.value.usage),
    detail: `已用 ${formatNumber(mem.value.used)} / 共 ${formatNumber(mem.value.total)} GB · 剩余 ${formatNumber(mem.value.free)} GB`
  },
  {
    key: 'swap',
    icon: 'neicun-copy',
    name: 'Swap 交换区',
    ...usageMetric(mem.value.swapUsage),
    detail: `已用 ${formatNumber(mem.value.swapUsed)} / 共 ${formatNumber(mem.value.swapTotal)} GB · 剩余 ${formatNumber(mem.value.swapFree)} GB`
  },
  {
    key: 'jvm',
    icon: 'jvm',
    name: 'JVM 内存',
    ...usageMetric(jvm.value.usage),
    detail: `已用 ${formatNumber(jvm.value.used, 0)} / 共 ${formatNumber(jvm.value.total, 0)} MB · 剩余 ${formatNumber(jvm.value.free, 0)} MB`
  }
].filter(item => item.key !== 'swap' || swapEnabled.value))

// 运行时长去掉多余单位，保证概览里单行展示
const runTimeText = computed(() => {
  const value = jvm.value.runTime
  if (!value) return '-'
  return String(value)
    .replace(/^0天/, '')
    .replace(/^0小时/, '')
    .replace(/分钟$/, '分') || '0分'
})

const envRows = computed(() => [
  { label: 'Java 名称', value: jvm.value.name || '-' },
  { label: 'Java 版本', value: jvm.value.version || '-' },
  { label: '最大内存', value: jvm.value.max ? `${formatNumber(jvm.value.max, 0)} MB` : '-' },
  { label: '启动时间', value: jvm.value.startTime || '-' }
])

const pathRows = computed(() => [
  { label: '安装路径', value: jvm.value.home || '-' },
  { label: '项目路径', value: sys.value.userDir || '-' },
  { label: '启动参数', value: jvm.value.inputArgs || '-' }
])

const diskRows = computed(() =>
  disks.value.map((item) => ({
    ...item,
    ...usageMetric(item.usage)
  }))
)

const loadData = async (showSuccess = false) => {
  if (loading.value) return
  loading.value = true
  try {
    const res = await getServer()
    server.value = res.data || {}
    updatedAt.value = formatTime(Date.now(), '{h}:{i}:{s}')
    if (showSuccess) toast.success('刷新成功')
  } catch (error) {
    // 请求异常已由拦截器提示
  } finally {
    loading.value = false
    loaded.value = true
  }
}

const handleRefresh = () => {
  loadData(true)
}

const handleCopy = (value) => {
  if (!value) return
  // #ifdef H5
  // H5 端自行写入剪贴板，避免 uni.setClipboardData 的默认提示与自定义提示重复
  const showCopied = () => toast.success({ msg: '已复制', zIndex: 3000 })
  const fallbackCopy = () => {
    const textarea = document.createElement('textarea')
    textarea.value = value
    textarea.style.position = 'fixed'
    textarea.style.opacity = '0'
    document.body.appendChild(textarea)
    textarea.select()
    try {
      document.execCommand('copy')
      showCopied()
    } catch (e) {
      toast.error({ msg: '复制失败', zIndex: 3000 })
    }
    document.body.removeChild(textarea)
  }
  if (navigator.clipboard && window.isSecureContext) {
    navigator.clipboard.writeText(value).then(showCopied).catch(fallbackCopy)
  } else {
    fallbackCopy()
  }
  // #endif
  // #ifndef H5
  // 非 H5 端由系统自带提示反馈，无需额外 toast
  uni.setClipboardData({ data: value })
  // #endif
}

onLoad((options) => {
  proxy.$setPageTitle(options.pageTitle || '服务监控')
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
$brand-light: rgba(102, 126, 234, 0.08);
$line: #f1f3f8;

.server-page {
  min-height: 100vh;
  padding: 24rpx;
  padding-bottom: calc(40rpx + env(safe-area-inset-bottom));
  box-sizing: border-box;
  background: $page-bg;

  :deep(.res-icon),
  :deep(.disk-icon) {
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
  font-size: 34rpx;
  font-weight: 600;
  color: $text-main;
  line-height: 1.35;
  word-break: break-all;
}

.overview-sub {
  margin-top: 8rpx;
  font-size: 23rpx;
  color: $text-muted;
  line-height: 1.4;
  word-break: break-all;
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

.overview-metrics {
  display: flex;
  align-items: stretch;
  margin-top: 26rpx;
  padding-top: 24rpx;
  border-top: 1rpx solid $line;
}

.overview-metric {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

/* 服务器 IP 按内容撑开，避免被运行时长挤压截断 */
.ip-metric {
  flex: 0 0 auto;
}

/* 运行时长按内容撑开，优先保证完整单行，极端超长时才省略 */
.uptime-metric {
  flex: 0 1 auto;
  min-width: 0;
}

.metric-divider {
  width: 1rpx;
  background: $line;
  margin: 2rpx 20rpx;
}

.metric-label {
  font-size: 21rpx;
  color: $text-muted;
  letter-spacing: 0.5rpx;
}

.metric-value {
  margin-top: 10rpx;
  font-size: 26rpx;
  font-weight: 500;
  color: $text-main;
  line-height: 1.35;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.mono {
  font-family: 'SFMono-Regular', Consolas, 'Liberation Mono', monospace;
}

.overview-foot {
  display: flex;
  align-items: center;
  margin-top: 22rpx;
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

/* 资源使用 */
.res-item {
  padding: 22rpx 0 20rpx;
  border-bottom: 1rpx solid $line;

  &.is-last {
    padding-bottom: 6rpx;
    border-bottom: none;
  }
}

.res-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16rpx;
}

.res-name {
  display: flex;
  align-items: center;
  flex: 1;
  min-width: 0;
}

.res-icon-box {
  width: 52rpx;
  height: 52rpx;
  margin-right: 14rpx;
  border-radius: 16rpx;
  background: $brand-light;
  display: flex;
  align-items: center;
  justify-content: center;
}

.res-label {
  font-size: 26rpx;
  font-weight: 500;
  color: $text-sub;
}

.res-value {
  font-size: 38rpx;
  font-weight: 600;
  line-height: 1;
  font-variant-numeric: tabular-nums;
}

.res-unit {
  margin-left: 4rpx;
  font-size: 22rpx;
  font-weight: 500;
}

.res-progress {
  --wot-progress-height: 12rpx;
  --wot-progress-bar-height: 12rpx;
  --wot-progress-bg: #f0f2f8;
}

.res-detail {
  margin-top: 12rpx;
  font-size: 22rpx;
  color: $text-muted;
  line-height: 1.45;
  word-break: break-all;
}

/* 磁盘 */
.disk-list {
  padding-top: 20rpx;

  .disk-item + .disk-item {
    margin-top: 16rpx;
  }
}

.disk-item {
  padding: 22rpx 24rpx 24rpx;
  border-radius: 20rpx;
  background: #fafbfe;
  border: 1rpx solid #f1f3f9;
}

.disk-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16rpx;
}

.disk-name {
  display: flex;
  align-items: center;
  flex: 1;
  min-width: 0;
}

.disk-icon-box {
  flex-shrink: 0;
  width: 44rpx;
  height: 44rpx;
  margin-right: 12rpx;
  border-radius: 12rpx;
  background: $brand-light;
  display: flex;
  align-items: center;
  justify-content: center;
}

.disk-path {
  flex: 1;
  min-width: 0;
  font-size: 25rpx;
  font-weight: 600;
  color: $text-main;
  line-height: 1.35;
  word-break: break-all;
}

.disk-percent {
  flex-shrink: 0;
  margin-left: 16rpx;
  padding: 3rpx 14rpx;
  border-radius: 999rpx;
  font-size: 22rpx;
  font-weight: 600;
  font-variant-numeric: tabular-nums;
  line-height: 1.5;
}

.disk-stats {
  display: flex;
  align-items: center;
  margin-top: 18rpx;
}

.disk-stat {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.disk-stat-label {
  font-size: 21rpx;
  color: $text-muted;
  line-height: 1.3;
}

.disk-stat-value {
  margin-top: 6rpx;
  font-size: 24rpx;
  font-weight: 500;
  color: $text-sub;
  line-height: 1.3;
  font-variant-numeric: tabular-nums;
  word-break: break-all;
}

.disk-stat-divider {
  flex-shrink: 0;
  width: 1rpx;
  height: 28rpx;
  margin: 0 18rpx;
  background: $line;
}

.empty-tip {
  padding: 30rpx 0 10rpx;
  text-align: center;
  font-size: 24rpx;
  color: #c2c8d4;
}

/* 运行环境 */
.kv-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  padding: 20rpx 0;
  border-bottom: 1rpx solid $line;

  &:last-child {
    padding-bottom: 4rpx;
    border-bottom: none;
  }
}

.kv-label {
  flex-shrink: 0;
  margin-right: 24rpx;
  font-size: 26rpx;
  color: $text-muted;
}

.kv-value {
  flex: 1;
  min-width: 0;
  text-align: right;
  font-size: 26rpx;
  color: $text-main;
  line-height: 1.5;
  word-break: break-all;
}

/* 路径与参数 */
.path-item {
  padding: 20rpx 0;
  border-bottom: 1rpx solid $line;

  &:last-child {
    padding-bottom: 4rpx;
    border-bottom: none;
  }
}

.path-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12rpx;
}

.path-label {
  font-size: 24rpx;
  color: $text-muted;
}

.copy-btn {
  display: flex;
  align-items: center;
  padding: 4rpx 14rpx;
  border-radius: 999rpx;
  background: #f5f6fa;

  &:active {
    opacity: 0.6;
  }
}

.copy-text {
  margin-left: 6rpx;
  font-size: 21rpx;
  color: #8b93a8;
}

.path-value {
  display: block;
  padding: 16rpx 18rpx;
  border-radius: 14rpx;
  background: #f7f8fc;
  font-family: 'SFMono-Regular', Consolas, 'Liberation Mono', monospace;
  font-size: 23rpx;
  line-height: 1.65;
  color: #4b5563;
  word-break: break-all;
}

/* 骨架屏 */
.skeleton-wrap {
  .section-card {
    & + .section-card {
      margin-top: 20rpx;
    }
  }
}

.empty-card {
  padding-top: 50rpx;

  .retry-btn {
    margin-top: 24rpx;
  }
}
</style>
