<template>
  <div class="server-monitor" v-loading="loading" element-loading-text="正在加载服务监控数据">
    <header class="page-header">
      <div class="page-title">
        <h2>服务监控</h2>
        <p>实时查看服务器 CPU、内存、JVM 与磁盘资源使用情况</p>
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
          <div class="kpi-value" :class="{ 'is-danger': item.danger }">
            {{ item.value }}<span v-if="item.unit" class="kpi-unit">{{ item.unit }}</span>
          </div>
          <div class="kpi-sub" :title="item.sub">{{ item.sub }}</div>
        </div>
      </div>
    </div>

    <div class="chart-grid">
      <section class="panel">
        <header class="panel-header">
          <div>
            <h3>CPU 使用情况</h3>
            <p>用户、系统与空闲占比</p>
          </div>
          <span class="panel-extra">{{ cpu.cpuNum != null ? `${cpu.cpuNum} 核心` : '--' }}</span>
        </header>
        <div class="cpu-body">
          <div class="donut-wrap">
            <div ref="cpuChart" class="donut-chart"></div>
            <div class="donut-center">
              <span class="donut-value" :class="{ 'is-danger': cpuUsage != null && cpuUsage > 80 }">
                {{ cpuUsageText }}
              </span>
              <span class="donut-label">总使用率</span>
            </div>
          </div>
          <ul class="cpu-legend">
            <li v-for="item in cpuBreakdown" :key="item.label">
              <i class="legend-dot" :style="{ backgroundColor: item.color }"></i>
              <span class="legend-label">{{ item.label }}</span>
              <span class="legend-value">{{ item.value }}</span>
            </li>
          </ul>
        </div>
      </section>

      <section class="panel">
        <header class="panel-header">
          <div>
            <h3>内存使用</h3>
            <p>物理内存与 JVM 堆内存占用</p>
          </div>
        </header>
        <div class="memory-body">
          <div v-for="item in memoryBars" :key="item.name" class="memory-block">
            <div class="memory-head">
              <span class="memory-name">{{ item.name }}</span>
              <span class="memory-usage" :class="{ 'is-danger': item.usage > 80 }">{{ item.usage }}%</span>
            </div>
            <div class="memory-track">
              <span
                class="memory-fill"
                :class="{ 'is-warn': item.usage > 80 }"
                :style="{ width: `${clampUsage(item.usage)}%` }"
              ></span>
            </div>
            <div class="memory-foot">
              <span>已用 {{ item.used }}{{ item.unit }}</span>
              <span>总计 {{ item.total }}{{ item.unit }}</span>
              <span>剩余 {{ item.free }}{{ item.unit }}</span>
            </div>
          </div>
        </div>
      </section>
    </div>

    <section class="panel panel-block">
      <header class="panel-header">
        <div>
          <h3>服务器信息</h3>
          <p>主机名、操作系统与部署目录</p>
        </div>
      </header>
      <div class="info-grid">
        <div v-for="item in serverInfo" :key="item.label" class="info-item" :class="{ 'is-wide': item.wide }">
          <span class="info-label">{{ item.label }}</span>
          <span class="info-value" :title="item.value">{{ item.value }}</span>
        </div>
      </div>
    </section>

    <section class="panel panel-block">
      <header class="panel-header">
        <div>
          <h3>磁盘状态</h3>
          <p>各挂载点的容量与使用占比</p>
        </div>
        <span class="panel-extra">共 {{ sysFiles.length }} 个挂载点</span>
      </header>
      <el-table :data="sysFiles" empty-text="暂无磁盘数据" style="width: 100%">
        <el-table-column prop="dirName" label="盘符路径" min-width="140" show-overflow-tooltip />
        <el-table-column prop="sysTypeName" label="文件系统" min-width="110" align="center" show-overflow-tooltip />
        <el-table-column prop="typeName" label="盘符类型" min-width="110" align="center" show-overflow-tooltip />
        <el-table-column prop="total" label="总大小" min-width="100" align="right" />
        <el-table-column prop="free" label="可用大小" min-width="100" align="right" />
        <el-table-column prop="used" label="已用大小" min-width="100" align="right" />
        <el-table-column label="已用百分比" min-width="200">
          <template #default="{ row }">
            <div class="usage-cell">
              <div class="usage-track">
                <span
                  class="usage-fill"
                  :class="{ 'is-warn': Number(row.usage) > 80 }"
                  :style="{ width: `${clampUsage(row.usage)}%` }"
                ></span>
              </div>
              <span class="usage-text" :class="{ 'is-danger': Number(row.usage) > 80 }">{{ row.usage }}%</span>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </section>

    <section class="panel">
      <header class="panel-header">
        <div>
          <h3>Java 虚拟机</h3>
          <p>JVM 版本、启动时间与运行参数</p>
        </div>
      </header>
      <div class="info-grid">
        <div v-for="item in jvmInfo" :key="item.label" class="info-item" :class="{ 'is-span2': item.span }">
          <span class="info-label">{{ item.label }}</span>
          <span class="info-value" :title="item.value">{{ item.value }}</span>
        </div>
      </div>
      <div class="long-fields">
        <div v-for="item in jvmLongFields" :key="item.label" class="long-field">
          <span class="long-label">{{ item.label }}</span>
          <span class="long-value" :class="{ mono: item.mono }">{{ item.value }}</span>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, shallowRef, useTemplateRef } from 'vue'
import * as echarts from 'echarts'
import { Cpu, Odometer, CoffeeCup, Coin, Refresh } from '@element-plus/icons-vue'
import { getServer } from '@/api/monitor/server'

defineOptions({ name: 'Server' })

const cpuChartRef = useTemplateRef('cpuChart')
const cpuChart = shallowRef(null)

const loading = ref(true)
const updatedAt = ref('')
const server = ref({})

const cpu = computed(() => server.value.cpu || {})
const mem = computed(() => server.value.mem || {})
const jvm = computed(() => server.value.jvm || {})
const sys = computed(() => server.value.sys || {})
const sysFiles = computed(() => server.value.sysFiles || [])

const cpuUsage = computed(() => {
  const source = cpu.value
  if (source.used == null && source.sys == null) {
    return null
  }
  return Math.round((toNumber(source.used) + toNumber(source.sys)) * 100) / 100
})

const cpuUsageText = computed(() => (cpuUsage.value == null ? '--' : `${cpuUsage.value}%`))

const memUsage = computed(() => toNullableNumber(mem.value.usage))
const jvmUsage = computed(() => toNullableNumber(jvm.value.usage))
// 交换区总量为 0 表示服务器未启用 Swap
const swapEnabled = computed(() => toNumber(mem.value.swapTotal) > 0)
const diskUsage = computed(() => {
  const list = sysFiles.value.map(item => toNumber(item.usage))
  return list.length ? Math.max(...list) : null
})

const kpiItems = computed(() => [
  {
    label: 'CPU 使用率',
    value: cpuUsage.value == null ? '--' : cpuUsage.value,
    unit: cpuUsage.value == null ? '' : '%',
    danger: cpuUsage.value != null && cpuUsage.value > 80,
    sub: `${cpu.value.cpuNum != null ? cpu.value.cpuNum : '--'} 核心 · 空闲 ${formatPercent(cpu.value.free)}`,
    icon: Cpu,
    color: '#1890ff',
    background: 'rgba(24, 144, 255, 0.1)'
  },
  {
    label: '内存使用率',
    value: memUsage.value == null ? '--' : memUsage.value,
    unit: memUsage.value == null ? '' : '%',
    danger: memUsage.value != null && memUsage.value > 80,
    sub: `${mem.value.used ?? '--'}G / ${mem.value.total ?? '--'}G`,
    icon: Odometer,
    color: '#13c2c2',
    background: 'rgba(19, 194, 194, 0.1)'
  },
  {
    label: 'JVM 使用率',
    value: jvmUsage.value == null ? '--' : jvmUsage.value,
    unit: jvmUsage.value == null ? '' : '%',
    danger: jvmUsage.value != null && jvmUsage.value > 80,
    sub: `${jvm.value.used ?? '--'}M / ${jvm.value.total ?? '--'}M`,
    icon: CoffeeCup,
    color: '#722ed1',
    background: 'rgba(114, 46, 209, 0.08)'
  },
  {
    label: '磁盘使用率',
    value: diskUsage.value == null ? '--' : roundNumber(diskUsage.value),
    unit: diskUsage.value == null ? '' : '%',
    danger: diskUsage.value != null && diskUsage.value > 80,
    sub: sysFiles.value.length ? `共 ${sysFiles.value.length} 个挂载点` : '暂无磁盘数据',
    icon: Coin,
    color: '#fa8c16',
    background: 'rgba(250, 140, 22, 0.1)'
  }
])

const cpuBreakdown = computed(() => [
  { label: '用户使用率', value: formatPercent(cpu.value.used), color: '#1890ff' },
  { label: '系统使用率', value: formatPercent(cpu.value.sys), color: '#722ed1' },
  { label: '当前空闲率', value: formatPercent(cpu.value.free), color: '#dfe6f0' },
  {
    label: '核心数',
    value: cpu.value.cpuNum != null ? `${cpu.value.cpuNum} 核` : '--',
    color: '#c2c8d2'
  }
])

const cpuDonutData = computed(() => {
  const used = toNumber(cpu.value.used)
  const system = toNumber(cpu.value.sys)
  const free = toNumber(cpu.value.free)
  if (used + system + free <= 0) {
    return [{ name: '暂无数据', value: 1, itemStyle: { color: '#eef2f8' } }]
  }
  return [
    { name: '用户', value: used, itemStyle: { color: '#1890ff' } },
    { name: '系统', value: system, itemStyle: { color: '#722ed1' } },
    { name: '空闲', value: free, itemStyle: { color: '#dfe6f0' } }
  ]
})

const memoryBars = computed(() => [
  {
    key: 'mem',
    name: '物理内存',
    usage: memUsage.value ?? 0,
    used: mem.value.used ?? '--',
    total: mem.value.total ?? '--',
    free: mem.value.free ?? '--',
    unit: 'G'
  },
  {
    key: 'swap',
    name: 'Swap 交换区',
    usage: toNullableNumber(mem.value.swapUsage) ?? 0,
    used: mem.value.swapUsed ?? '--',
    total: mem.value.swapTotal ?? '--',
    free: mem.value.swapFree ?? '--',
    unit: 'G'
  },
  {
    key: 'jvm',
    name: 'JVM 内存',
    usage: jvmUsage.value ?? 0,
    used: jvm.value.used ?? '--',
    total: jvm.value.total ?? '--',
    free: jvm.value.free ?? '--',
    unit: 'M'
  }
].filter(item => item.key !== 'swap' || swapEnabled.value))

const serverInfo = computed(() => {
  const source = sys.value
  return [
    { label: 'API 版本', value: source.version || '--' },
    { label: '服务器名称', value: source.computerName || '--' },
    { label: '操作系统', value: source.osName || '--' },
    { label: '系统架构', value: source.osArch || '--' },
    { label: '服务器 IP', value: source.computerIp || '--' },
    { label: '项目路径', value: source.userDir || '--', wide: true }
  ]
})

const jvmInfo = computed(() => {
  const source = jvm.value
  return [
    { label: 'Java 名称', value: source.name || '--', span: true },
    { label: 'Java 版本', value: source.version || '--' },
    { label: '启动时间', value: source.startTime || '--' },
    { label: '运行时长', value: source.runTime || '--' }
  ]
})

const jvmLongFields = computed(() => [
  { label: '安装路径', value: jvm.value.home || '--', mono: true },
  { label: '运行参数', value: jvm.value.inputArgs || '--', mono: true }
])

function refresh() {
  loading.value = true
  getServer()
    .then(response => {
      server.value = response.data || {}
      updatedAt.value = currentTime()
      return nextTick()
    })
    .then(() => {
      renderCpuChart()
    })
    .catch(() => {})
    .finally(() => {
      loading.value = false
    })
}

function renderCpuChart() {
  if (!cpuChartRef.value) {
    return
  }
  cpuChart.value?.dispose()
  cpuChart.value = echarts.init(cpuChartRef.value)
  cpuChart.value.setOption({
    tooltip: {
      trigger: 'item',
      backgroundColor: '#fff',
      borderColor: '#edf0f5',
      textStyle: { color: '#3d4a5c', fontSize: 12 },
      extraCssText: 'box-shadow: 0 4px 12px rgba(31, 35, 41, 0.08); border-radius: 6px;',
      formatter: params => `${params.name}：${params.value}%`
    },
    series: [
      {
        type: 'pie',
        radius: ['64%', '84%'],
        center: ['50%', '50%'],
        avoidLabelOverlap: false,
        silent: false,
        label: { show: false },
        labelLine: { show: false },
        itemStyle: { borderColor: '#fff', borderWidth: 2, borderRadius: 4 },
        emphasis: { scale: true, scaleSize: 4 },
        data: cpuDonutData.value
      }
    ]
  })
}

function resizeChart() {
  cpuChart.value?.resize()
}

function toNumber(value) {
  const num = Number(value)
  return Number.isFinite(num) ? num : 0
}

function toNullableNumber(value) {
  const num = Number(value)
  return value == null || value === '' || !Number.isFinite(num) ? null : num
}

function roundNumber(value) {
  const num = Number(value)
  return Number.isFinite(num) ? Math.round(num * 100) / 100 : '--'
}

function formatPercent(value) {
  const num = Number(value)
  return Number.isFinite(num) ? `${Math.round(num * 100) / 100}%` : '--'
}

function clampUsage(value) {
  return Math.min(100, Math.max(0, Number(value) || 0))
}

function currentTime() {
  const now = new Date()
  const pad = value => String(value).padStart(2, '0')
  return `${pad(now.getHours())}:${pad(now.getMinutes())}:${pad(now.getSeconds())}`
}

onMounted(() => {
  window.addEventListener('resize', resizeChart)
  refresh()
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', resizeChart)
  cpuChart.value?.dispose()
})
</script>

<style lang="scss" scoped>
.server-monitor {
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
  margin-top: 4px;
  font-size: 26px;
  line-height: 32px;
  font-weight: 600;
  color: #1f2329;
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;

  &.is-danger {
    color: #f5222d;
  }

  .kpi-unit {
    margin-left: 2px;
    font-size: 12px;
    font-weight: 400;
    color: #8a919f;
  }
}

.kpi-sub {
  margin-top: 2px;
  font-size: 11px;
  line-height: 16px;
  color: #9aa3af;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.chart-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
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

.panel-block {
  margin-bottom: 16px;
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

.cpu-body {
  display: flex;
  align-items: center;
  gap: 24px;
  padding: 2px 0 4px;
}

.donut-wrap {
  position: relative;
  flex: 0 0 220px;
  width: 220px;
  height: 220px;
}

.donut-chart {
  width: 100%;
  height: 100%;
}

.donut-center {
  position: absolute;
  inset: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  pointer-events: none;
}

.donut-value {
  font-size: 28px;
  line-height: 1;
  font-weight: 600;
  color: #1f2329;
  font-variant-numeric: tabular-nums;

  &.is-danger {
    color: #f5222d;
  }
}

.donut-label {
  margin-top: 8px;
  font-size: 12px;
  color: #8a919f;
}

.cpu-legend {
  flex: 1;
  min-width: 0;
  margin: 0;
  padding: 0;
  list-style: none;

  li {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 10px 0;
    font-size: 13px;

    & + li {
      border-top: 1px dashed #f0f2f5;
    }
  }
}

.legend-dot {
  flex: 0 0 auto;
  width: 8px;
  height: 8px;
  border-radius: 2px;
}

.legend-label {
  color: #8a919f;
}

.legend-value {
  margin-left: auto;
  color: #1f2329;
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}

.memory-body {
  display: flex;
  flex-direction: column;
  justify-content: center;
  min-height: 220px;
}

.memory-block {
  padding: 6px 0;

  & + .memory-block {
    margin-top: 18px;
    padding-top: 18px;
    border-top: 1px dashed #f0f2f5;
  }
}

.memory-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
}

.memory-name {
  font-size: 13px;
  font-weight: 500;
  color: #5a6b85;
}

.memory-usage {
  font-size: 20px;
  font-weight: 600;
  color: #1f2329;
  font-variant-numeric: tabular-nums;

  &.is-danger {
    color: #f5222d;
  }
}

.memory-track {
  height: 8px;
  margin: 10px 0 8px;
  background: #f0f4fa;
  border-radius: 4px;
  overflow: hidden;
}

.memory-fill {
  display: block;
  height: 100%;
  border-radius: 4px;
  background: linear-gradient(90deg, #8ec8ff, #1890ff);
  transition: width 0.4s ease;

  &.is-warn {
    background: linear-gradient(90deg, #ffd591, #fa541c);
  }
}

.memory-foot {
  display: flex;
  justify-content: space-between;
  gap: 8px;
  font-size: 11px;
  color: #9aa3af;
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

  /* Java 名称等较长内容占两列 */
  &.is-span2 {
    grid-column: span 2;
  }

  /* 项目路径等整行长内容与网格其它项保持同一视觉样式 */
  &.is-wide {
    grid-column: 1 / -1;
  }

  &.is-wide .info-value {
    flex: 1;
    text-align: left;
    word-break: break-all;
  }
}

.info-label {
  flex: 0 0 auto;
  font-size: 13px;
  color: #8a919f;
  white-space: nowrap;
}

.info-value {
  flex: 0 1 auto;
  min-width: 0;
  font-size: 13px;
  font-weight: 500;
  color: #1f2329;
  text-align: right;
  line-height: 18px;
  word-break: break-word;
  white-space: normal;

  &.mono {
    font-family: Menlo, Consolas, monospace;
    font-size: 12px;
    font-weight: 400;
  }
}

.long-fields {
  margin-top: 14px;
  padding-top: 4px;
  border-top: 1px solid #f0f2f5;
}

.long-field {
  display: flex;
  gap: 12px;
  /* 与信息网格保持一致：容器 1px 边框 + 16px 单元格内边距 */
  padding: 10px 17px;
  font-size: 13px;
  line-height: 20px;

  & + .long-field {
    border-top: 1px dashed #f0f2f5;
  }
}

.long-label {
  flex: 0 0 72px;
  color: #8a919f;
}

.long-value {
  flex: 1;
  min-width: 0;
  color: #3d4a5c;
  word-break: break-all;

  &.mono {
    font-family: Menlo, Consolas, monospace;
    font-size: 12px;
  }
}

.usage-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}

.usage-track {
  flex: 1;
  height: 6px;
  background: #f0f4fa;
  border-radius: 3px;
  overflow: hidden;
}

.usage-fill {
  display: block;
  height: 100%;
  border-radius: 3px;
  background: linear-gradient(90deg, #8ec8ff, #1890ff);

  &.is-warn {
    background: linear-gradient(90deg, #ffb199, #f5222d);
  }
}

.usage-text {
  flex: 0 0 48px;
  font-size: 12px;
  color: #5a6b85;
  text-align: right;
  font-variant-numeric: tabular-nums;

  &.is-danger {
    color: #f5222d;
    font-weight: 600;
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
  .server-monitor {
    padding: 12px;
  }

  .kpi-grid {
    grid-template-columns: minmax(0, 1fr);
  }

  .cpu-body {
    flex-direction: column;
    gap: 12px;
  }

  .cpu-legend {
    width: 100%;
  }

  .info-item.is-span2 {
    grid-column: span 1;
  }
}
</style>
