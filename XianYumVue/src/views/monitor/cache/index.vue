<template>
  <div class="cache-monitor" v-loading="loading" element-loading-text="正在加载缓存监控数据">
    <header class="page-header">
      <div class="page-title">
        <h2>缓存监控</h2>
        <p>实时查看 Redis 运行状态、命令调用分布与内存使用情况</p>
      </div>
      <div class="header-actions">
        <span v-if="updatedAt" class="updated-at">数据更新于 {{ updatedAt }}</span>
        <el-button :icon="Refresh" :loading="loading" size="small" circle @click="refresh" />
      </div>
    </header>

    <div class="kpi-grid">
      <div v-for="item in kpiItems" :key="item.label" class="kpi-card">
        <div class="kpi-icon" :style="{ color: item.color, backgroundColor: item.background }">
          <el-icon><component :is="item.icon" /></el-icon>
        </div>
        <div class="kpi-content">
          <div class="kpi-label">{{ item.label }}</div>
          <div class="kpi-value">
            {{ item.value }}<span v-if="item.unit" class="kpi-unit">{{ item.unit }}</span>
          </div>
        </div>
      </div>
    </div>

    <div class="chart-grid">
      <section class="panel command-panel">
        <header class="panel-header">
          <div>
            <h3>命令统计</h3>
            <p>按累计调用次数排序的命令 Top 12</p>
          </div>
          <span class="panel-extra">共 {{ formatNumber(commandTotal) }} 次调用</span>
        </header>
        <div v-if="topCommands.length" ref="commandChart" class="chart"></div>
        <div v-else class="chart-empty">暂无命令统计数据</div>
      </section>

      <section class="panel memory-panel">
        <header class="panel-header">
          <div>
            <h3>内存使用</h3>
            <p>当前内存占用与配置上限对比</p>
          </div>
        </header>
        <div ref="memoryChart" class="memory-chart"></div>
        <div class="memory-meta">
          <div v-for="item in memoryMeta" :key="item.label" class="memory-meta-item">
            <span class="label">
              {{ item.label }}
              <el-tooltip v-if="item.tip" placement="top" effect="dark" popper-class="fragmentation-tooltip">
                <template #content>
                  <div class="tip-content">
                    <p v-for="(line, index) in item.tip" :key="index">{{ line }}</p>
                  </div>
                </template>
                <el-icon class="tip-icon"><QuestionFilled /></el-icon>
              </el-tooltip>
            </span>
            <span class="value">{{ item.value }}</span>
          </div>
        </div>
      </section>
    </div>

    <section class="panel instance-panel">
      <header class="panel-header">
        <div>
          <h3>实例信息</h3>
          <p>Redis 服务基础配置与运行指标</p>
        </div>
      </header>
      <div class="info-grid">
        <div v-for="item in instanceInfo" :key="item.label" class="info-item">
          <span class="info-label">
            {{ item.label }}
            <el-tooltip v-if="item.tip" placement="top" effect="dark" popper-class="fragmentation-tooltip">
              <template #content>
                <div class="tip-content">
                  <p v-for="(line, index) in item.tip" :key="index">{{ line }}</p>
                </div>
              </template>
              <el-icon class="tip-icon"><QuestionFilled /></el-icon>
            </el-tooltip>
          </span>
          <span
            class="info-value"
            :class="{ 'is-success': item.status === 'success', 'is-danger': item.status === 'danger' }"
            :title="item.value"
          >{{ item.value }}</span>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, shallowRef, useTemplateRef } from 'vue'
import * as echarts from 'echarts'
import { Key, Odometer, Connection, Timer, Refresh, QuestionFilled } from '@element-plus/icons-vue'
import { getCache } from '@/api/monitor/cache'

defineOptions({ name: 'Cache' })

// 内存碎片率说明：无量纲比值，正常区间 1.0 ~ 1.5
const FRAGMENTATION_TIPS = [
  '计算方式：内存碎片率 = Redis 实际占用的物理内存(RSS) / 分配内存，为无量纲比值。',
  '正常范围：1.0 ~ 1.5。',
  '异常判断：明显大于 1.5 通常存在内存碎片；小于 1 说明可能发生了 swap。'
]

const commandChartRef = useTemplateRef('commandChart')
const memoryChartRef = useTemplateRef('memoryChart')

const loading = ref(true)
const updatedAt = ref('')
const cache = ref({})
const commandChart = shallowRef(null)
const memoryChart = shallowRef(null)

const info = computed(() => cache.value.info || {})

/** Redis 启动至今的秒数，优先使用 uptime_in_seconds */
const uptimeSeconds = computed(() => {
  const source = info.value
  const seconds = Number(source.uptime_in_seconds)
  if (source.uptime_in_seconds != null && Number.isFinite(seconds)) {
    return seconds
  }
  const days = Number(source.uptime_in_days)
  return Number.isFinite(days) ? days * 86400 : -1
})

const uptimeKpi = computed(() => {
  const seconds = uptimeSeconds.value
  if (seconds < 0) {
    return { value: '--', unit: '' }
  }
  const days = Math.floor(seconds / 86400)
  if (days > 0) {
    return { value: days, unit: '天' }
  }
  const hours = Math.floor(seconds / 3600)
  if (hours > 0) {
    return { value: hours, unit: '小时' }
  }
  const minutes = Math.floor(seconds / 60)
  if (minutes > 0) {
    return { value: minutes, unit: '分钟' }
  }
  return { value: Math.floor(seconds), unit: '秒' }
})

const uptimeText = computed(() => {
  const seconds = uptimeSeconds.value
  if (seconds < 0) {
    return '--'
  }
  const days = Math.floor(seconds / 86400)
  const hours = Math.floor((seconds % 86400) / 3600)
  const minutes = Math.floor((seconds % 3600) / 60)
  if (days > 0) {
    return `${days} 天 ${hours} 小时`
  }
  if (hours > 0) {
    return `${hours} 小时 ${minutes} 分`
  }
  if (minutes > 0) {
    return `${minutes} 分`
  }
  return `${Math.floor(seconds)} 秒`
})

const kpiItems = computed(() => [
  {
    label: 'Key 数量',
    value: cache.value.dbSize != null ? formatNumber(cache.value.dbSize) : '--',
    icon: Key,
    color: '#1890ff',
    background: 'rgba(24, 144, 255, 0.1)'
  },
  {
    label: '使用内存',
    value: info.value.used_memory_human || '--',
    icon: Odometer,
    color: '#13c2c2',
    background: 'rgba(19, 194, 194, 0.1)'
  },
  {
    label: '已连接客户端',
    value: info.value.connected_clients != null ? formatNumber(info.value.connected_clients) : '--',
    icon: Connection,
    color: '#722ed1',
    background: 'rgba(114, 46, 209, 0.08)'
  },
  {
    label: '运行时长',
    value: uptimeKpi.value.value,
    unit: uptimeKpi.value.unit,
    icon: Timer,
    color: '#fa8c16',
    background: 'rgba(250, 140, 22, 0.1)'
  }
])

const sortedCommands = computed(() =>
  (cache.value.commandStats || [])
    .map(item => ({ name: String(item.name || ''), value: Number(item.value) || 0 }))
    .filter(item => item.name)
    .sort((a, b) => b.value - a.value)
)

const topCommands = computed(() => sortedCommands.value.slice(0, 12))

const commandTotal = computed(() => sortedCommands.value.reduce((sum, item) => sum + item.value, 0))

const memoryUsage = computed(() => {
  const source = info.value
  const used = memoryToBytes(source.used_memory, source.used_memory_human)
  const max = memoryToBytes(source.maxmemory, source.maxmemory_human)
  const peak = memoryToBytes(source.used_memory_peak, source.used_memory_peak_human)
  if (max > 0 && used > 0) {
    const percent = clampPercent((used / max) * 100)
    return { percent, label: `内存上限 ${source.maxmemory_human} · ${percent.toFixed(1)}%` }
  }
  if (peak > 0 && used > 0) {
    const percent = clampPercent((used / peak) * 100)
    return { percent, label: `历史峰值 ${source.used_memory_peak_human} · ${percent.toFixed(1)}%` }
  }
  return { percent: 0, label: '已用内存' }
})

const memoryMeta = computed(() => {
  const source = info.value
  return [
    {
      label: '内存上限',
      value: Number(source.maxmemory) > 0 ? source.maxmemory_human : '未设置'
    },
    { label: '历史峰值', value: source.used_memory_peak_human || '--' },
    { label: '内存碎片率', value: source.mem_fragmentation_ratio || '--', tip: FRAGMENTATION_TIPS }
  ]
})

const instanceInfo = computed(() => {
  const source = info.value
  const cpu = parseFloat(source.used_cpu_user_children)
  return [
    { label: 'Redis 版本', value: source.redis_version || '--' },
    {
      label: '运行模式',
      value: source.redis_mode === 'standalone' ? '单机' : source.redis_mode ? '集群' : '--'
    },
    { label: '端口', value: source.tcp_port || '--' },
    {
      label: '客户端数',
      value: source.connected_clients != null ? formatNumber(source.connected_clients) : '--'
    },
    { label: '运行时间', value: uptimeText.value },
    { label: '使用 CPU', value: Number.isFinite(cpu) ? cpu.toFixed(2) : '--' },
    {
      label: 'AOF 持久化',
      value: source.aof_enabled == null ? '--' : source.aof_enabled === '0' ? '未开启' : '已开启',
      status: source.aof_enabled == null ? '' : source.aof_enabled === '0' ? 'danger' : 'success'
    },
    {
      label: 'RDB 最近保存',
      value: source.rdb_last_bgsave_status
        ? source.rdb_last_bgsave_status === 'ok' ? '成功' : source.rdb_last_bgsave_status
        : '--',
      status: source.rdb_last_bgsave_status
        ? source.rdb_last_bgsave_status === 'ok' ? 'success' : 'danger'
        : ''
    },
    {
      label: '网络入口',
      value: source.instantaneous_input_kbps != null ? `${source.instantaneous_input_kbps} kps` : '--'
    },
    {
      label: '网络出口',
      value: source.instantaneous_output_kbps != null ? `${source.instantaneous_output_kbps} kps` : '--'
    },
    {
      label: '内存配置',
      value: Number(source.maxmemory) > 0 ? source.maxmemory_human : '未限制'
    },
    { label: '内存碎片率', value: source.mem_fragmentation_ratio || '--', tip: FRAGMENTATION_TIPS }
  ]
})

function refresh() {
  loading.value = true
  getCache()
    .then(response => {
      cache.value = response.data || {}
      updatedAt.value = currentTime()
      return nextTick()
    })
    .then(() => {
      renderCharts()
    })
    .catch(() => {})
    .finally(() => {
      loading.value = false
    })
}

function renderCharts() {
  renderCommandChart()
  renderMemoryChart()
}

function renderCommandChart() {
  if (!commandChartRef.value) {
    return
  }
  commandChart.value?.dispose()
  commandChart.value = echarts.init(commandChartRef.value)
  const list = topCommands.value
  const maxValue = Math.max(...list.map(item => item.value), 1)
  commandChart.value.setOption({
    grid: { left: 8, right: 56, top: 10, bottom: 8, containLabel: true },
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'shadow' },
      backgroundColor: '#fff',
      borderColor: '#edf0f5',
      textStyle: { color: '#3d4a5c', fontSize: 12 },
      extraCssText: 'box-shadow: 0 4px 12px rgba(31, 35, 41, 0.08); border-radius: 6px;',
      formatter: params => {
        const item = params[0]
        const percent = commandTotal.value ? ((item.value / commandTotal.value) * 100).toFixed(2) : '0.00'
        return `<div style="font-weight:600;margin-bottom:4px">${item.name}</div>`
          + `调用次数：${formatNumber(item.value)} 次<br/>占比：${percent}%`
      }
    },
    xAxis: {
      type: 'value',
      max: maxValue * 1.12,
      axisLine: { show: false },
      axisTick: { show: false },
      axisLabel: { color: '#9aa3af', fontSize: 11, formatter: value => formatCompact(value) },
      splitLine: { lineStyle: { color: '#f2f5fa' } }
    },
    yAxis: {
      type: 'category',
      inverse: true,
      data: list.map(item => item.name),
      axisLine: { show: false },
      axisTick: { show: false },
      axisLabel: { color: '#5a6b85', fontSize: 12, fontFamily: 'Menlo, Consolas, monospace' }
    },
    series: [
      {
        type: 'bar',
        barWidth: 14,
        showBackground: true,
        backgroundStyle: { color: '#f4f7fb', borderRadius: 7 },
        itemStyle: {
          borderRadius: 7,
          color: new echarts.graphic.LinearGradient(0, 0, 1, 0, [
            { offset: 0, color: '#8ec8ff' },
            { offset: 1, color: '#1890ff' }
          ])
        },
        label: {
          show: true,
          position: 'right',
          color: '#8a919f',
          fontSize: 11,
          formatter: params => formatNumber(params.value)
        },
        data: list.map(item => item.value)
      }
    ]
  })
}

function renderMemoryChart() {
  if (!memoryChartRef.value) {
    return
  }
  memoryChart.value?.dispose()
  memoryChart.value = echarts.init(memoryChartRef.value)
  const percent = memoryUsage.value.percent
  const palette = percent >= 90
    ? ['#ffb3a7', '#f5222d']
    : percent >= 75
      ? ['#ffd591', '#fa8c16']
      : ['#69c0ff', '#1890ff']
  memoryChart.value.setOption({
    series: [
      {
        type: 'gauge',
        startAngle: 210,
        endAngle: -30,
        radius: '92%',
        center: ['50%', '56%'],
        min: 0,
        max: 100,
        progress: {
          show: true,
          width: 14,
          roundCap: true,
          itemStyle: {
            color: new echarts.graphic.LinearGradient(0, 0, 1, 0, [
              { offset: 0, color: palette[0] },
              { offset: 1, color: palette[1] }
            ])
          }
        },
        axisLine: { roundCap: true, lineStyle: { width: 14, color: [[1, '#eef2f8']] } },
        pointer: { show: false },
        axisTick: { show: false },
        splitLine: { show: false },
        axisLabel: { show: false },
        anchor: { show: false },
        title: { offsetCenter: [0, '42%'], fontSize: 12, color: '#8a919f' },
        detail: {
          offsetCenter: [0, '2%'],
          fontSize: 26,
          fontWeight: 600,
          color: '#1f2329',
          formatter: () => info.value.used_memory_human || '--'
        },
        data: [{ value: percent, name: memoryUsage.value.label }]
      }
    ]
  })
}

function resizeCharts() {
  commandChart.value?.resize()
  memoryChart.value?.resize()
}

function memoryToBytes(raw, human) {
  const bytes = Number(raw)
  if (Number.isFinite(bytes) && bytes > 0) {
    return bytes
  }
  const text = String(human || '').trim()
  const size = parseFloat(text)
  if (!Number.isFinite(size)) {
    return 0
  }
  const unit = text.slice(-1).toUpperCase()
  const factor = { K: 1024, M: 1024 ** 2, G: 1024 ** 3, T: 1024 ** 4 }[unit] || 1
  return size * factor
}

function clampPercent(value) {
  return Math.min(100, Math.max(0, Number(value) || 0))
}

function formatNumber(value) {
  const num = Number(value)
  return Number.isFinite(num) ? num.toLocaleString('zh-CN') : '--'
}

function formatCompact(value) {
  const num = Number(value) || 0
  if (num >= 1e8) {
    return `${(num / 1e8).toFixed(1).replace(/\.0$/, '')}亿`
  }
  if (num >= 1e4) {
    return `${(num / 1e4).toFixed(1).replace(/\.0$/, '')}万`
  }
  return String(num)
}

function currentTime() {
  const now = new Date()
  const pad = value => String(value).padStart(2, '0')
  return `${pad(now.getHours())}:${pad(now.getMinutes())}:${pad(now.getSeconds())}`
}

onMounted(() => {
  window.addEventListener('resize', resizeCharts)
  refresh()
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', resizeCharts)
  commandChart.value?.dispose()
  memoryChart.value?.dispose()
})
</script>

<style lang="scss" scoped>
.cache-monitor {
  min-height: calc(100vh - 84px);
  padding: 20px;
  background-color: #f5f7fa;
  box-sizing: border-box;
}

.page-header {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  margin-bottom: 16px;

  h2 {
    margin: 0;
    font-size: 20px;
    line-height: 28px;
    font-weight: 600;
    color: #1f2329;
  }

  p {
    margin: 4px 0 0;
    font-size: 12px;
    color: #8a919f;
  }
}

.header-actions {
  display: flex;
  align-items: center;

  .updated-at {
    margin-right: 12px;
    font-size: 12px;
    color: #9aa3af;
  }
}

.kpi-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
  margin-bottom: 16px;
}

.kpi-card {
  display: flex;
  align-items: center;
  padding: 18px 20px;
  background: #fff;
  border: 1px solid #edf0f5;
  border-radius: 8px;
  transition: box-shadow 0.2s, transform 0.2s;

  &:hover {
    box-shadow: 0 4px 12px rgba(31, 35, 41, 0.05);
    transform: translateY(-1px);
  }
}

.kpi-icon {
  flex: 0 0 auto;
  width: 46px;
  height: 46px;
  margin-right: 14px;
  border-radius: 10px;
  display: grid;
  place-items: center;

  .el-icon {
    font-size: 22px;
  }
}

.kpi-content {
  flex: 1;
  min-width: 0;
}

.kpi-label {
  font-size: 13px;
  line-height: 18px;
  color: #8a919f;
}

.kpi-value {
  display: flex;
  align-items: baseline;
  gap: 4px;
  margin-top: 4px;
  font-size: 26px;
  line-height: 32px;
  font-weight: 600;
  color: #1f2329;
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;

  .kpi-unit {
    font-size: 12px;
    font-weight: 400;
    color: #8a919f;
  }
}

.chart-grid {
  display: grid;
  grid-template-columns: minmax(0, 2fr) minmax(0, 1fr);
  gap: 16px;
  margin-bottom: 16px;
}

.panel {
  background: #fff;
  border: 1px solid #edf0f5;
  border-radius: 8px;
  padding: 18px 20px 20px;
  box-sizing: border-box;
}

.panel-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;

  h3 {
    margin: 0;
    font-size: 15px;
    line-height: 22px;
    font-weight: 600;
    color: #1f2329;
  }

  p {
    margin: 2px 0 0;
    font-size: 12px;
    color: #8a919f;
  }
}

.panel-extra {
  flex: 0 0 auto;
  font-size: 12px;
  color: #9aa3af;
  line-height: 22px;
}

.chart {
  width: 100%;
  height: 360px;
}

.chart-empty {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 360px;
  font-size: 12px;
  color: #b0b7c3;
}

.memory-chart {
  width: 100%;
  height: 250px;
}

.memory-meta {
  margin-top: 4px;
  border-top: 1px solid #f0f2f5;
  padding-top: 4px;
}

.memory-meta-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 9px 0;
  font-size: 13px;

  & + .memory-meta-item {
    border-top: 1px dashed #f0f2f5;
  }

  .label {
    display: inline-flex;
    align-items: center;
    gap: 2px;
    color: #8a919f;
  }

  .value {
    color: #3d4a5c;
    font-weight: 500;
    font-variant-numeric: tabular-nums;
  }
}

.info-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
  gap: 1px;
  background: #fff;
  border: 1px solid #f0f2f5;
  border-radius: 6px;
  overflow: hidden;
}

.info-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 13px 16px;
  background: #fff;
  /* 以 1px 外阴影绘制分隔线，空单元格保持白色，避免露出容器底色 */
  box-shadow: 0 0 0 1px #f0f2f5;
}

.info-label {
  flex: 0 0 auto;
  display: inline-flex;
  align-items: center;
  gap: 2px;
  font-size: 13px;
  color: #8a919f;
  white-space: nowrap;
}

.tip-icon {
  font-size: 13px;
  color: #c2c8d2;
  cursor: help;
  outline: none;
}

.tip-content {
  max-width: 300px;
  line-height: 1.7;

  p {
    margin: 0;
  }

  p + p {
    margin-top: 4px;
  }
}

// 覆盖全局 .el-popper.is-dark 的单段截断样式，让多行说明完整换行展示
:global(.el-popper.is-dark.fragmentation-tooltip) {
  display: block;
  overflow: visible;
  max-width: 320px;
  padding: 10px 12px !important;
  -webkit-line-clamp: unset;
}

.info-value {
  min-width: 0;
  font-size: 13px;
  font-weight: 500;
  color: #1f2329;
  text-align: right;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;

  &.is-success::before,
  &.is-danger::before {
    content: '';
    display: inline-block;
    width: 6px;
    height: 6px;
    margin-right: 6px;
    border-radius: 50%;
    vertical-align: 1px;
    background: #52c41a;
  }

  &.is-danger::before {
    background: #f5222d;
  }
}

@media (max-width: 1200px) {
  .kpi-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .chart-grid {
    grid-template-columns: minmax(0, 1fr);
  }
}

@media (max-width: 640px) {
  .cache-monitor {
    padding: 12px;
  }

  .kpi-grid {
    grid-template-columns: minmax(0, 1fr);
  }

  .chart,
  .chart-empty {
    height: 300px;
  }
}
</style>
