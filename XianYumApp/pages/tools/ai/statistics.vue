<template>
  <view class="ai-container">
    <!-- AI 使用情况卡片 -->
    <view class="usage-card">
      <view class="card-title">AI 令牌使用统计</view>

      <!-- 模型下拉选择 -->
      <view class="model-select-wrap">
        <view class="select-label">当前使用模型</view>
        <view class="select-box" @click="modelPickerVisible = true">
          {{ currentModel }}
          <text class="arrow">▼</text>
        </view>
      </view>
      <wd-picker
          v-model:visible="modelPickerVisible"
          :columns="modelColumns"
          title="选择模型"
          @confirm="changeModel"
      />

      <view class="charts-box">
        <view class="loading-wrap" v-if="!isLoaded">
          <wd-loading color="#1890FF" text="加载中..." />
        </view>
        <qiun-data-charts
            v-else
            type="arcbar"
            :opts="opts"
            :chartData="chartData"
        />
      </view>

      <!-- 用量统计行 -->
      <view class="usage-row">
        <view class="usage-item">
          <text class="label">总额度</text>
          <text class="value">${{ (currModelUsage.totalGranted / 500000).toFixed(2) }}</text>
        </view>
        <view class="usage-item">
          <text class="label">已使用</text>
          <text class="value text-used">${{ (currModelUsage.totalUsed / 500000).toFixed(2) }}</text>
        </view>
        <view class="usage-item">
          <text class="label">剩余</text>
          <text class="value text-available">${{ (currModelUsage.totalAvailable / 500000).toFixed(2) }}</text>
        </view>
      </view>
    </view>

    <!-- AI 使用日志 -->
    <view class="log-section">
      <view class="section-title">AI 使用日志</view>

      <view class="log-item" v-for="item in logList" :key="item.id">
        <view class="log-header">
          <view class="header-left">
            <text class="model-tag">
              {{ item.modelName }}
            </text>
            <text class="stream-tag" v-if="item.isStream">流式</text>
            <text class="stream-tag non-stream" v-else>非流</text>
          </view>
          <text class="time">{{ formatTime(item.createdAt) }}</text>
        </view>

        <!-- 内容 -->
        <view class="log-content" v-if="item.content">
          <text class="content-text">{{ item.content }}</text>
        </view>

        <view class="log-row">
          <text>输入：{{ item.promptTokens }} ｜ 输出：{{ item.completionTokens }} ｜ 耗时：{{ item.useTime }}s</text>
        </view>

        <view class="log-row real-model" v-if="getUpstreamModel(item.other).upstream_model_name">
          实际模型：{{ getUpstreamModel(item.other).upstream_model_name }}
        </view>

        <view class="log-row cost-text">
          花费：${{ (item.quota / 500000).toFixed(6) }}
        </view>

      </view>

      <wd-empty v-if="logList.length === 0" custom-class="empty" icon="" tip="暂无使用日志" />
    </view>

    <wd-toast />
    <wd-dialog />
  </view>
</template>

<script setup>
import { ref, computed, getCurrentInstance } from 'vue'
import { onLoad, onPullDownRefresh } from '@dcloudio/uni-app'
import {getAiModels, getAiTokenUsage, getAiTokenLog, setAiCurrentModel,getAiCurrentModel} from '@/api/tools/ai/aiStatistics.js'
import { formatTime } from '@/utils/dateFormat.js'
import { useToast } from '@/uni_modules/wot-ui/components/wd-toast'
import { useDialog } from '@/uni_modules/wot-ui/components/wd-dialog'

const { proxy } = getCurrentInstance()
const toast = useToast()
const dialog = useDialog()

const modelList = ref([])
const currentModel = ref('auto-model')
const currModelUsage = ref({})
const chartData = ref({})
const isLoaded = ref(false)
const logList = ref([])
const modelPickerVisible = ref(false)
const opts = ref({
  color: ["#18ff52","#91CB74","#FAC858","#EE6666","#73C0DE","#3CA272","#FC8452","#9A60B4","#ea7ccc"],
  padding: undefined,
  title: { name: "0%", fontSize: 35, color: "#1890FF" },
  subtitle: { name: "使用率", fontSize: 25, color: "#666666" },
  extra: {
    arcbar: { type: "default", width: 12, backgroundColor: "#E9E9E9", startAngle: 0.75, endAngle: 0.25, gap: 2 }
  }
})

const modelColumns = computed(() => modelList.value.map(item => ({ label: item, value: item })))

onLoad((options) => {
  proxy.$setPageTitle(options.pageTitle)
  initData();
})

onPullDownRefresh(() => {
  initData();
  toast.success("刷新成功");
})

async function initData() {
  try {
    // 加载模型列表
    const modelRes = await getAiModels();
    if (modelRes.code === 200 && modelRes.data) {
      modelList.value = modelRes.data.map(item => item.id);
      const currentModelName = await getAiCurrentModel();
      currentModel.value = currentModelName.msg;
    }
    // 加载用量
    await loadTokenUsage();
    // 加载日志
    await loadTokenLog();
  } finally {
    // 无论成功失败，都关闭下拉刷新
    uni.stopPullDownRefresh();
  }
}

async function loadTokenUsage() {
  const res = await getAiTokenUsage();
  if (res.code === 200) {
    currModelUsage.value = res.data;
    updateArcChart();
    isLoaded.value = true;
  }
}

async function loadTokenLog() {
  const res = await getAiTokenLog();
  if (res.code === 200) logList.value = res.data;
}

function changeModel({ value }) {
  // 获取选中的新模型
  const newModel = value[0];
  // 如果和当前模型一样，不处理
  if (newModel === currentModel.value) return;
  dialog.confirm({ msg: `是否从模型：${currentModel.value}变更为：${newModel}` }).then(async () => {
    const res = await setAiCurrentModel(newModel);
    if (res.code === 200) {
      toast.success('切换成功');
      currentModel.value = newModel;
    }
  }).catch(() => {});
}

function updateArcChart() {
  const used = currModelUsage.value.totalUsed || 0;
  const total = currModelUsage.value.totalGranted || 0;
  const percent = total ? Math.min(used / total, 1) : 0;
  opts.value.title.name = `${Math.round(percent * 100)}%`;
  chartData.value = { series: [{ name: "使用率", color: "#1890FF", data: percent }] };
}

function getUpstreamModel(otherStr) {
  try { return JSON.parse(otherStr || '{}') } catch (e) { return {} }
}
</script>

<style lang="scss" scoped>
/* 整体容器 */
.ai-container {
  padding: 20rpx;
  background-color: #f5f7fa;
  min-height: 100vh;
}

/* 统计卡片 */
.usage-card {
  background: #fff;
  border-radius: 20rpx;
  padding: 30rpx;
  margin-bottom: 24rpx;
  box-shadow: 0 2rpx 12rpx rgba(0, 0, 0, 0.05);
}
.card-title {
  font-size: 32rpx;
  font-weight: bold;
  color: #333;
  margin-bottom: 24rpx;
}
.model-select-wrap {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 30rpx;
}
.select-label {
  font-size: 28rpx;
  color: #333;
}
.select-box {
  background: #f5f7fa;
  padding: 12rpx 20rpx;
  border-radius: 30rpx;
  font-size: 26rpx;
  color: #666;
  display: flex;
  align-items: center;
  gap: 8rpx;
}
.arrow {
  font-size: 22rpx;
  color: #999;
}
.charts-box {
  width: 100%;
  height: 200px;
  margin: 0 auto;
  position: relative;
}
.loading-wrap {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  background: #fff;
}

:deep(.loading-wrap .wd-loading__text) {
  font-size: 26rpx;
  color: #999;
  margin-top: 16rpx;
}

.usage-row {
  display: flex;
  justify-content: space-around;
  margin: 30rpx 10rpx 10rpx;
  gap: 20rpx;
}
.usage-item {
  flex: 1;
  text-align: center;
  padding: 15rpx 10rpx;
  background: #f8f9fa;
  border-radius: 12rpx;
}
.label {
  display: block;
  font-size: 26rpx;
  color: #666;
  margin-bottom: 12rpx;
}
.value {
  font-size: 38rpx;
  font-weight: bold;
  color: #333;
}
.text-used { color: #fa9f47; }
.text-available { color: #4cd964; }

/* 日志区域 */
.log-section {
  background: #fff;
  border-radius: 20rpx;
  padding: 30rpx;
  box-shadow: 0 2rpx 12rpx rgba(0, 0, 0, 0.05);
}
.section-title {
  font-size: 32rpx;
  font-weight: bold;
  color: #333;
  margin-bottom: 24rpx;
}

/* 日志项 */
.log-item {
  padding: 24rpx;
  border-radius: 16rpx;
  background: #fafbfc;
  margin-bottom: 16rpx;
}
.log-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 16rpx;
}
.header-left {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  flex: 1;
  min-width: 0;
  gap: 12rpx;
}
.model-tag {
  background-color: #f3e8ff; /* 浅紫背景 */
  color: #9333ea; /* 深紫文字 */
  padding: 6rpx 14rpx;
  border-radius: 20rpx;
  font-size: 22rpx;
  line-height: 1.4;
  max-width: 100%;
  white-space: normal; /* 允许换行 */
  word-break: break-all; /* 长模型名也能完整折行 */
}
.stream-tag {
  background-color: #f0f9eb;
  color: #67c23a;
  padding: 4rpx 10rpx;
  border-radius: 16rpx;
  font-size: 20rpx;
}
.stream-tag.non-stream {
  background-color: #fdf6ec;
  color: #e6a23c;
}
.time {
  flex-shrink: 0;
  margin-left: 16rpx;
  font-size: 24rpx;
  color: #999;
}

/* 内容 */
.log-content {
  margin-bottom: 16rpx;
}
.content-text {
  font-size: 26rpx;
  color: #333;
  line-height: 1.5;
}

/* 日志行 */
.log-row {
  font-size: 24rpx;
  color: #666;
  margin-bottom: 10rpx;
  line-height: 1.5;
}
.real-model {
  color: #999;
  font-size: 23rpx;
}
.cost-text {
  color: #ff4d4f;
  font-weight: bold;
}

:deep(.empty) {
  padding: 60rpx 0;
}

:deep(.empty .wd-empty__icon) {
  display: none;
}

:deep(.empty .wd-empty__text) {
  margin-top: 0;
  font-size: 26rpx;
  color: #999;
  font-weight: normal;
}
</style>
