<template>
  <view class="env-monitor-page">
    <!-- 顶部信息栏：无卡片样式，右侧为记录换水胶囊按钮 -->
    <view class="page-header">
      <view class="header-main">
        <text class="header-title">环境监测中心</text>
        <view class="header-info">
          <text class="info-item">更新于 {{ updateTime || '--' }}</text>
          <text class="info-dot" v-if="waterChangeLastTime">·</text>
          <text class="info-item" v-if="waterChangeLastTime">最近换水 {{ formatRelativeTime(waterChangeLastTime) }}</text>
        </view>
      </view>
      <view class="water-change-btn" @click="recordWaterChange">
        <wd-icon name="plus" size="22rpx" color="#667eea" />
        <text class="water-change-text">记录换水</text>
      </view>
    </view>

    <!-- 实时数据卡片：2×2 布局 -->
    <view class="data-grid">
      <view class="data-grid-item" v-for="(item, index) in realTimeData" :key="index">
        <view class="data-card">
          <view class="icon-box" :style="{ backgroundColor: item.iconBg }">
            <wd-icon :name="item.icon" size="30rpx" :color="item.iconColor" />
          </view>
          <view class="card-main">
            <view class="label-row">
              <text class="data-label">{{ item.label }}</text>
              <view class="trend-tag" :class="getTrendClass(item.trend)">
                <wd-icon :name="getTrendIcon(item.trend)" size="16rpx" />
              </view>
            </view>
            <view class="value-wrap">
              <text class="data-value">{{ item.value ?? '--' }}</text>
              <text class="data-unit">{{ item.unit }}</text>
            </view>
          </view>
        </view>
      </view>
    </view>

    <!-- 环境趋势 -->
    <view class="chart-card mt-20">
      <!-- 标题与两组切换控件合并为一行，节省纵向空间 -->
      <view class="section-header">
        <text class="section-title">环境趋势</text>
        <view class="header-controls">
          <view class="seg-control">
            <view
                class="seg-item"
                :class="{ active: chartType === '0' }"
                @click="switchChartType('0')"
            >
              温度
            </view>
            <view
                class="seg-item"
                :class="{ active: chartType === '1' }"
                @click="switchChartType('1')"
            >
              湿度&TDS
            </view>
          </view>
          <view class="seg-control">
            <view
                class="seg-item"
                :class="{ active: timeRange === '0' }"
                @click="switchTimeRange('0')"
            >
              24小时
            </view>
            <view
                class="seg-item"
                :class="{ active: timeRange === '1' }"
                @click="switchTimeRange('1')"
            >
              31天
            </view>
          </view>
        </view>
      </view>

      <!-- 第一组：室内温度 + 鱼缸水温 -->
      <view class="charts-box line-box" v-if="chartType === '0'">
        <qiun-data-charts
            type="line"
            :opts="tempLineOpts"
            :chartData="tempLineChartData"
            :ontouch="true"
            @touchstart.stop="handleChartTouch"
            ref="tempLineChartRef"
        />
      </view>

      <!-- 第二组：室内湿度 + 鱼缸TDS -->
      <view class="charts-box line-box" v-if="chartType === '1'">
        <qiun-data-charts
            type="line"
            :opts="humTdsLineOpts"
            :chartData="humTdsLineChartData"
            :ontouch="true"
            @touchstart.stop="handleChartTouch"
            ref="humTdsLineChartRef"
        />
      </view>
    </view>

    <!-- 水质概览 -->
    <view class="quality-card mt-20">
      <view class="section-header">
        <text class="section-title">水质概览</text>
      </view>
      <view class="quality-grid">
        <view class="quality-item">
          <view class="charts-box arcbar-box">
            <qiun-data-charts
                type="arcbar"
                :opts="humArcbarOpts"
                :chartData="humArcbarData"
            />
          </view>
        </view>
        <view class="quality-item">
          <view class="charts-box arcbar-box">
            <qiun-data-charts
                type="arcbar"
                :opts="tdsArcbarOpts"
                :chartData="tdsArcbarData"
            />
          </view>
        </view>
      </view>
    </view>

    <liu-drag-button
        @clickBtn="goToAiReport"
        :bottomPx="155"
        :canDocking="true"
        class="ai-drag-btn"
    >AI分析
    </liu-drag-button>

    <wd-toast />
    <wd-dialog />
  </view>
</template>

<script setup>
import { ref, nextTick, getCurrentInstance } from 'vue'
import { onLoad, onReady, onUnload } from '@dcloudio/uni-app'
import { formatTime } from '@/utils/dateFormat'
import { queryLatestData, getReportLineData, doAiAnalysis, recordWaterChange as recordWaterChangeApi } from '@/api/iot/fish'
import { useToast } from '@/uni_modules/wot-ui/components/wd-toast'
import { useDialog } from '@/uni_modules/wot-ui/components/wd-dialog'

const { proxy } = getCurrentInstance()
const toast = useToast()
const dialog = useDialog()

// 实时数据卡片的静态配置（标题、单位、图标与配色），数据值由接口填充
const realTimeMeta = [
  { label: '室内温度', unit: '℃', icon: 'sun', iconColor: '#f59e0b', iconBg: '#fef5e6' },
  { label: '室内湿度', unit: '%RH', icon: 'cloud', iconColor: '#409eff', iconBg: '#ecf5ff' },
  { label: '鱼缸水温', unit: '℃', icon: 'Fire', iconColor: '#f56c6c', iconBg: '#fef0f0' },
  { label: 'TDS值', unit: 'ppm', icon: 'experiment', iconColor: '#22c55e', iconBg: '#eef9f1' }
]

const realTimeData = ref(realTimeMeta.map(meta => ({ ...meta, value: '--', trend: '' })))
const chartType = ref('0')
const timeRange = ref('0')
const backendLineData = ref({
  xaxisDataList: [],
  indoorTempList: [],
  fishTankTempList: [],
  indoorHumidityList: [],
  fishTankTdsList: []
})
const tempLineChartData = ref({})
const tempLineChartRef = ref(null)
const tempLineOpts = ref({
  color: ["#f59e0b", "#f56c6c"],
  padding: [15, 0, 0, 0],
  enableScroll: true,
  legend: {
    orient: "horizontal",
    bottom: 0,
    left: 0,
    right: 0,
    itemGap: 8,
    textStyle: {
      fontSize: 11,
      color: "#909399"
    }
  },
  xAxis: {
    disableGrid: true,
    scrollShow: true,
    itemCount: 7,
    scrollAlign: 'right',
    scrollable: true,
    bounce: false
  },
  yAxis: {
    gridType: "dash",
    dashLength: 2,
    data: [{ min: 0, max: 0 }]
  },
  extra: {
    line: { type: "straight", width: 2, activeType: "hollow" },
    scroll: { type: 'horizontal', threshold: 10 }
  }
})
const humTdsLineChartData = ref({})
const humTdsLineChartRef = ref(null)
const humTdsLineOpts = ref({
  color: ["#409eff", "#22c55e"],
  padding: [15, 0, 0, 0],
  enableScroll: true,
  legend: {
    orient: "horizontal",
    bottom: 0,
    left: 0,
    right: 0,
    itemGap: 8,
    textStyle: {
      fontSize: 11,
      color: "#909399"
    }
  },
  xAxis: {
    disableGrid: true,
    scrollShow: true,
    itemCount: 7,
    scrollAlign: 'right',
    scrollable: true,
    bounce: false
  },
  yAxis: {
    gridType: "dash",
    dashLength: 2,
    data: [{ min: 0, max: 0 }]
  },
  extra: {
    line: { type: "straight", width: 2, activeType: "hollow" },
    scroll: { type: 'horizontal', threshold: 10 }
  }
})
const humArcbarData = ref({})
const tdsArcbarData = ref({})
// TDS 五档水质等级配色配置
const tdsColorConfig = [
  { min: 0, max: 50, mainColor: "#22c55e", gradientColor: "#6ee7a0", desc: "优质" },
  { min: 51, max: 100, mainColor: "#3b82f6", gradientColor: "#7aa9ff", desc: "良好" },
  { min: 101, max: 200, mainColor: "#f59e0b", gradientColor: "#fcd34d", desc: "一般" },
  { min: 201, max: 300, mainColor: "#f97316", gradientColor: "#fdba74", desc: "较差" },
  { min: 301, max: Infinity, mainColor: "#ef4444", gradientColor: "#fca5a5", desc: "极差" }
]
const humArcbarOpts = ref({
  color: ["#2fb8a0"],
  title: { name: "0%", fontSize: 28, color: "#2fb8a0" },
  subtitle: { name: "室内湿度", fontSize: 13, color: "#909399" },
  extra: {
    arcbar: {
      width: 12,
      backgroundColor: "#eef1f5",
      startAngle: 0.75,
      endAngle: 0.25,
      gap: 2,
      linearType: "custom",
      linearColor: [[0, "#2fb8a0"], [1, "#6fd6c0"]]
    }
  }
})
const tdsArcbarOpts = ref({
  color: ["#22c55e"],
  title: { name: "0ppm", fontSize: 28, color: "#22c55e" },
  subtitle: { name: "--", fontSize: 13, color: "#909399" },
  extra: {
    arcbar: {
      width: 12,
      backgroundColor: "#eef1f5",
      startAngle: 0.75,
      endAngle: 0.25,
      gap: 2,
      linearType: "custom",
      linearColor: [[0, "#22c55e"], [1, "#6ee7a0"]]
    }
  }
})
const waterChangeLastTime = ref("")
const updateTime = ref("")
let timer = null

onReady(() => {
  fetchEnvData();
  getLineData();
  timer = setInterval(() => {
    fetchEnvData();
    getLineData();
  }, 20000);
})

onUnload(() => {
  if (timer) {
    clearInterval(timer);
    timer = null;
  }
})

onLoad((options) => {
  proxy.$setPageTitle(options.pageTitle)
})

/**
 * 将时间戳格式化为「刚刚 / x分钟前 / x小时前 / x天前」的相对时间描述
 */
function formatRelativeTime(timestamp) {
  if (!timestamp) return '';

  const now = new Date();
  const targetTime = new Date(timestamp);
  const diffMs = now - targetTime;
  const diffMins = Math.floor(diffMs / (1000 * 60));
  const diffHours = Math.floor(diffMs / (1000 * 60 * 60));
  const diffDays = Math.floor(diffMs / (1000 * 60 * 60 * 24));

  if (diffMins < 1) {
    return '刚刚';
  } else if (diffMins < 60) {
    return `${diffMins}分钟前`;
  } else if (diffHours < 24) {
    return `${diffHours}小时前`;
  } else {
    return `${diffDays}天前`;
  }
}

/**
 * 获取趋势方向对应的图标名称
 */
function getTrendIcon(trend) {
  if (trend === 'up') return 'arrow-up';
  if (trend === 'down') return 'arrow-down';
  return 'minus';
}

/**
 * 获取趋势标签对应的样式类名
 */
function getTrendClass(trend) {
  if (trend === 'up') return 'trend-up';
  if (trend === 'down') return 'trend-down';
  return 'trend-stable';
}

/**
 * 点击「记录换水」按钮，二次确认后调用接口记录并刷新数据
 */
async function recordWaterChange() {
  dialog.confirm({ msg: '确认记录换水吗？' }).then(async () => {
    const response = await recordWaterChangeApi();
    if (response.code === 200) {
      toast.success('记录换水成功');
      fetchEnvData();
    }
  }).catch(() => {})
}

/**
 * 拦截图表区域触摸事件，避免与页面滚动冲突
 */
function handleChartTouch() {
  return false;
}

/**
 * 切换折线图展示的数据分组（温度 / 湿度&TDS）
 */
function switchChartType(type) {
  chartType.value = type;
  nextTick(() => {
    scrollToLatestData();
  });
}

/**
 * 切换折线图的时间范围（近24小时 / 近31天）并重新拉取趋势数据
 */
function switchTimeRange(range) {
  timeRange.value = range;
  getLineData();
}

/**
 * 将后端返回的 X 轴时间标签格式化为精简展示文本
 */
function formatXAxisLabel(label, range) {
  if (!label) return '';
  if (range === '0') {
    const hourMatch = label.match(/\s(\d{1,2})$/);
    if (hourMatch && hourMatch[1]) {
      return `${hourMatch[1]}时`;
    }
    const timeParts = label.split(/\s|:/);
    if (timeParts.length >= 2) {
      return `${timeParts[1]}时`;
    }
  } else if (range === '1') {
    const dateMatch = label.match(/(\d{4})-(\d{2})-(\d{2})/);
    if (dateMatch && dateMatch[2] && dateMatch[3]) {
      return `${dateMatch[2]}/${dateMatch[3]}`;
    }
  }
  return label;
}

/**
 * 根据多组数据计算 Y 轴的最大最小值范围（含 5% 边距）
 */
function calculateYAxisRange(dataLists) {
  const allData = dataLists.flat().filter(item => {
    return item !== null && item !== undefined && !isNaN(Number(item));
  });
  if (allData.length === 0) {
    return { min: 0, max: 100 };
  }
  const minVal = Math.min(...allData);
  const maxVal = Math.max(...allData);
  const range = maxVal - minVal;
  const padding = range * 0.05;
  let finalMin = minVal;
  let finalMax = maxVal;
  if (range > 0) {
    finalMin = minVal - padding;
    finalMax = maxVal + padding;
  } else {
    finalMin = minVal - 1;
    finalMax = maxVal + 1;
  }
  return {
    min: Number(finalMin.toFixed(1)),
    max: Number(finalMax.toFixed(1))
  };
}

/**
 * 查询最新环境监测数据，更新实时数据卡片、换水信息与水质环形图
 */
async function fetchEnvData() {
  try {
    const response = await queryLatestData();
    if (response.code === 200 && response.data) {
      const data = response.data;
      realTimeData.value = [
        { ...realTimeMeta[0], value: data.indoorTemp, trend: data.indoorTempTrend },
        { ...realTimeMeta[1], value: data.indoorHumidity, trend: data.indoorHumidityTrend },
        { ...realTimeMeta[2], value: data.fishTankTemp, trend: data.fishTankTempTrend },
        { ...realTimeMeta[3], value: data.fishTankTds, trend: data.fishTankTdsTrend }
      ];
      waterChangeLastTime.value = data.waterChangeLastTime
      const createTime = new Date(data.createTime);
      updateTime.value = formatTime(createTime);
      updateArcbarData();
    }
  } catch (error) {
    console.error('获取环境监测数据失败：', error);
  }
}

/**
 * 根据实时数据更新湿度与 TDS 两个环形图的配置与数据
 */
function updateArcbarData() {
  const humValue = realTimeData.value[1].value;
  humArcbarOpts.value.title.name = `${humValue}%`;
  humArcbarData.value = {
    series: [{ name: "室内湿度", color: "#2fb8a0", data: humValue / 100 }]
  };

  const tdsValue = realTimeData.value[3].value;
  const tdsConfig = getTdsConfigByValue(tdsValue);
  tdsArcbarOpts.value.title.name = `${tdsValue}ppm`;
  tdsArcbarOpts.value.title.color = tdsConfig.mainColor;
  tdsArcbarOpts.value.color = [tdsConfig.mainColor];
  tdsArcbarOpts.value.subtitle.name = `${tdsConfig.desc}`;
  tdsArcbarOpts.value.subtitle.color = tdsConfig.mainColor;
  tdsArcbarOpts.value.extra.arcbar.linearColor = [[0, tdsConfig.mainColor], [1, tdsConfig.gradientColor]];
  const tdsRatio = Math.min(tdsValue / 300, 1);
  tdsArcbarData.value = {
    series: [{ name: "TDS值", color: tdsConfig.mainColor, data: tdsRatio }]
  };
}

/**
 * 根据 TDS 数值匹配对应的水质等级配置
 */
function getTdsConfigByValue(value) {
  for (const config of tdsColorConfig) {
    if (value >= config.min && value <= config.max) {
      return config;
    }
  }
  return tdsColorConfig[tdsColorConfig.length - 1];
}

/**
 * 拉取环境趋势折线图数据，并同步更新两组图表数据与 Y 轴范围
 */
async function getLineData() {
  try {
    const response = await getReportLineData({ dateType: timeRange.value });
    if (response.code === 200 && response.data) {
      backendLineData.value = response.data;
      const formattedCategories = backendLineData.value.xaxisDataList.map(label => {
        return formatXAxisLabel(label, timeRange.value);
      });

      tempLineChartData.value = {
        categories: formattedCategories,
        series: [
          { name: "室内温度", data: backendLineData.value.indoorTempList },
          { name: "鱼缸水温", data: backendLineData.value.fishTankTempList }
        ]
      };

      humTdsLineChartData.value = {
        categories: formattedCategories,
        series: [
          { name: "室内湿度", data: backendLineData.value.indoorHumidityList },
          { name: "鱼缸TDS", data: backendLineData.value.fishTankTdsList }
        ]
      };

      const tempRange = calculateYAxisRange([
        backendLineData.value.indoorTempList,
        backendLineData.value.fishTankTempList
      ]);
      tempLineOpts.value.yAxis.data[0].min = tempRange.min;
      tempLineOpts.value.yAxis.data[0].max = tempRange.max;

      const humTdsRange = calculateYAxisRange([
        backendLineData.value.indoorHumidityList,
        backendLineData.value.fishTankTdsList
      ]);
      humTdsLineOpts.value.yAxis.data[0].min = humTdsRange.min;
      humTdsLineOpts.value.yAxis.data[0].max = humTdsRange.max;

      scrollToLatestData();
    }
  } catch (error) {
    console.error('获取趋势数据失败：', error);
  }
}

/**
 * 将当前展示的折线图滚动到最新数据位置
 */
function scrollToLatestData() {
  nextTick(() => {
    const categoryLength = backendLineData.value.xaxisDataList.length;
    if (chartType.value === '0' && tempLineChartRef.value && tempLineChartRef.value.scrollTo) {
      tempLineChartRef.value.scrollTo({
        x: categoryLength - 8,
        y: 0,
        animate: false
      });
    } else if (chartType.value === '1' && humTdsLineChartRef.value && humTdsLineChartRef.value.scrollTo) {
      humTdsLineChartRef.value.scrollTo({
        x: categoryLength - 8,
        y: 0,
        animate: false
      });
    }
  });
}

/**
 * 调用 AI 分析接口，有结果时跳转到 Markdown 报告页
 */
async function goToAiReport() {
  try {
    const response = await doAiAnalysis();
    const content = response.msg || "";
    if (!content) {
      toast.show('AI分析中，请稍后重试');
      return;
    }
    const title = "智能鱼缸AI分析报告";
    uni.navigateTo({
      url: `/pages/common/markdown/markdown-view?markdownTitle=${encodeURIComponent(title)}&markdownContent=${encodeURIComponent(content)}`
    });
  } catch (e) {
    // 请求层已提示失败原因（AI 报告异步生成，稍后再点即可）
  }
}
</script>

<style scoped lang="scss">
.env-monitor-page {
  min-height: 100vh;
  background-color: #f5f6fa;
  padding: 24rpx 24rpx 200rpx;
  box-sizing: border-box;
}

.mt-20 {
  margin-top: 20rpx;
}

/* 顶部信息栏 */
.page-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  padding: 0 4rpx 20rpx;
  box-sizing: border-box;

  .header-main {
    flex: 1;
    min-width: 0;
  }

  .header-title {
    font-size: 40rpx;
    font-weight: 600;
    color: #1f2329;
    line-height: 1.3;
  }

  .header-info {
    margin-top: 12rpx;
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    row-gap: 6rpx;
  }

  .info-item {
    font-size: 22rpx;
    color: #909399;
    line-height: 1.4;
  }

  .info-dot {
    margin: 0 12rpx;
    font-size: 22rpx;
    color: #c0c4cc;
    line-height: 1.4;
  }
}

/* 记录换水胶囊按钮 */
.water-change-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6rpx;
  height: 60rpx;
  padding: 0 24rpx;
  margin-left: 20rpx;
  border-radius: 30rpx;
  background-color: #f4f5fe;
  border: 1rpx solid #e6e9fc;
  box-sizing: border-box;
  flex-shrink: 0;

  .water-change-text {
    font-size: 24rpx;
    font-weight: 500;
    color: #667eea;
    line-height: 1;
  }
}

/* 实时数据 2×2 卡片 */
.data-grid {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
}

.data-grid-item {
  width: calc((100% - 16rpx) / 2);
  margin-bottom: 16rpx;
  box-sizing: border-box;
}

.data-card {
  background-color: #fff;
  border-radius: 20rpx;
  padding: 20rpx;
  border: 1rpx solid #f0f1f5;
  box-shadow: 0 4rpx 16rpx rgba(31, 35, 41, 0.03);
  box-sizing: border-box;
  display: flex;
  align-items: center;
  gap: 16rpx;

  .icon-box {
    width: 56rpx;
    height: 56rpx;
    border-radius: 16rpx;
    display: flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
  }

  .card-main {
    flex: 1;
    min-width: 0;
  }

  .label-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8rpx;
  }

  .trend-tag {
    width: 32rpx;
    height: 32rpx;
    border-radius: 50%;
    display: flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
  }

  .data-label {
    flex: 1;
    min-width: 0;
    font-size: 22rpx;
    color: #8a9099;
    line-height: 1.2;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .value-wrap {
    margin-top: 8rpx;
    display: flex;
    align-items: baseline;
    gap: 6rpx;
  }

  .data-value {
    font-size: 36rpx;
    font-weight: 600;
    color: #1f2329;
    line-height: 1.1;
  }

  .data-unit {
    font-size: 20rpx;
    color: #909399;
    line-height: 1;
  }
}

.trend-up {
  background-color: #fef0f0;
  color: #f56c6c;
}

.trend-down {
  background-color: #ecf5ff;
  color: #409eff;
}

.trend-stable {
  background-color: #f5f6fa;
  color: #909399;
}

/* 内容卡片通用样式 */
.chart-card,
.quality-card {
  background-color: #fff;
  border-radius: 20rpx;
  padding: 20rpx;
  border: 1rpx solid #f0f1f5;
  box-shadow: 0 4rpx 16rpx rgba(31, 35, 41, 0.03);
  box-sizing: border-box;
}

.section-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16rpx;
}

.section-title {
  font-size: 28rpx;
  font-weight: 600;
  color: #1f2329;
  line-height: 1.3;
  flex-shrink: 0;
}

/* 标题右侧的两组切换控件 */
.header-controls {
  display: flex;
  align-items: center;
  gap: 12rpx;
  min-width: 0;
}

/* 分段控件：浅灰容器 + 纯白选中滑块 + 淡主色细边 */
.seg-control {
  display: flex;
  align-items: center;
  background-color: #f5f6fa;
  border-radius: 999rpx;
  padding: 4rpx;
  box-sizing: border-box;
  flex-shrink: 0;
}

.seg-item {
  height: 48rpx;
  padding: 0 16rpx;
  font-size: 22rpx;
  color: #8a9099;
  line-height: 48rpx;
  border-radius: 999rpx;
  border: 1rpx solid transparent;
  box-sizing: border-box;
  white-space: nowrap;
  transition: all 0.2s ease;

  &.active {
    color: #667eea;
    font-weight: 500;
    background-color: #fff;
    border-color: #e6e9fc;
    box-shadow: 0 2rpx 8rpx rgba(102, 126, 234, 0.12);
  }
}

.charts-box {
  width: 100%;
  user-select: none;
  -webkit-user-select: none;
  box-sizing: border-box;
}

.line-box {
  height: 240px;
}

/* 水质概览 */
.quality-grid {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.quality-item {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.arcbar-box {
  width: 100%;
  height: 160px;
}

/* 只当前页面生效的AI悬浮按钮样式 */
::v-deep .ai-drag-btn .movable-view {
  width: 100rpx !important;
  height: 100rpx !important;
  background: linear-gradient(360deg, #667eea 0%, #764ba2 100%) !important;
  box-shadow: 0px 4rpx 12rpx 0px rgba(102, 126, 234, 0.35) !important;
  border-radius: 50rpx !important;
  color: #FFFFFF !important;
  font-size: 26rpx !important;
  display: flex !important;
  align-items: center !important;
  justify-content: center !important;
}
</style>
