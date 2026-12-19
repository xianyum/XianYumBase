<template>
  <view class="ai-page">
    <!-- 当前模型：整卡可点击切换 -->
    <view class="card model-card" @tap="modelPickerVisible = true">
      <view class="model-icon">
        <wd-icon name="robot" size="20px" color="#667eea" />
      </view>
      <view class="model-main">
        <text class="model-label">当前使用模型</text>
        <text class="model-name">{{ currentModel || '-' }}</text>
      </view>
      <view class="switch-pill">
        <wd-icon name="swap" size="13px" color="#5464dc" />
        <text class="switch-text">切换</text>
      </view>
    </view>

    <wd-picker
        v-model:visible="modelPickerVisible"
        :columns="modelColumns"
        title="选择模型"
        @confirm="changeModel"
    />

    <!-- 令牌额度概览 -->
    <view class="card quota-card">
      <view class="quota-head">
        <text class="card-title">令牌额度</text>
        <text class="quota-rate" v-if="isLoaded">已使用 {{ usagePercentText }}</text>
      </view>

      <view v-if="!isLoaded" class="state-box">
        <wd-loading color="#667eea" text="加载中..." />
      </view>

      <block v-else>
        <view class="quota-amount">
          <text class="amount-symbol">$</text>
          <text class="amount-num">{{ availableAmount }}</text>
          <text class="amount-unit">剩余可用</text>
        </view>

        <view class="progress-track">
          <view class="progress-fill" :style="{ width: usagePercentWidth }"></view>
        </view>

        <view class="quota-stats">
          <view class="stat-item">
            <text class="stat-label">总额度</text>
            <text class="stat-value">${{ grantedAmount }}</text>
          </view>
          <view class="stat-divider"></view>
          <view class="stat-item">
            <text class="stat-label">已使用</text>
            <text class="stat-value used">${{ usedAmount }}</text>
          </view>
          <view class="stat-divider"></view>
          <view class="stat-item">
            <text class="stat-label">使用率</text>
            <text class="stat-value">{{ usagePercentText }}</text>
          </view>
        </view>
      </block>
    </view>

    <!-- 使用日志 -->
    <view class="section-head">
      <text class="section-title">使用日志</text>
    </view>

    <view v-if="logLoading" class="state-box">
      <wd-loading color="#667eea" text="加载中..." />
    </view>

    <block v-else>
      <view class="card log-card" v-for="item in logList" :key="item.id">
        <view class="log-top">
          <view class="log-tags">
            <text class="model-tag">{{ item.modelName }}</text>
            <text class="stream-tag" :class="{ 'non-stream': !item.isStream }">
              {{ item.isStream ? '流式' : '非流式' }}
            </text>
          </view>
          <text class="log-time">{{ formatLogTime(item.createdAt) }}</text>
        </view>

        <view class="log-content" v-if="item.content" @tap="toggleContent(item.id)">
          <text class="content-text" :class="{ clamped: !expandedMap[item.id] }">{{ item.content }}</text>
          <text class="expand-text" v-if="isLongContent(item.content)">
            {{ expandedMap[item.id] ? '收起' : '展开' }}
          </text>
        </view>

        <view class="log-metrics">
          <view class="metric-item">
            <text class="metric-label">输入</text>
            <text class="metric-value">{{ toNumber(item.promptTokens) }}</text>
          </view>
          <view class="metric-item">
            <text class="metric-label">输出</text>
            <text class="metric-value">{{ toNumber(item.completionTokens) }}</text>
          </view>
          <view class="metric-item">
            <text class="metric-label">耗时</text>
            <text class="metric-value">{{ formatUseTime(item.useTime) }}</text>
          </view>
        </view>

        <view class="log-foot">
          <text class="real-model" v-if="getUpstreamModelName(item.other)">
            实际模型：{{ getUpstreamModelName(item.other) }}
          </text>
          <text class="cost-text">${{ formatDollar(item.quota, COST_DIGITS) }}</text>
        </view>
      </view>

      <wd-empty v-if="logList.length === 0" custom-class="page-empty" tip="暂无使用日志" />
    </block>

    <wd-toast />
    <wd-dialog />
  </view>
</template>

<script setup>
import { ref, reactive, computed, getCurrentInstance } from 'vue'
import { onLoad, onPullDownRefresh } from '@dcloudio/uni-app'
import { getAiModels, getAiTokenUsage, getAiTokenLog, setAiCurrentModel, getAiCurrentModel } from '@/api/tools/ai/aiStatistics.js'
import { formatTime } from '@/utils/dateFormat.js'
import { useToast } from '@/uni_modules/wot-ui/components/wd-toast'
import { useDialog } from '@/uni_modules/wot-ui/components/wd-dialog'

const { proxy } = getCurrentInstance()
const toast = useToast()
const dialog = useDialog()

/** 额度与美元换算基数：接口返回的额度值除以该基数即为美元 */
const QUOTA_PER_DOLLAR = 500000
/** 额度概览金额保留小数位 */
const AMOUNT_DIGITS = 2
/** 单条日志花费保留小数位 */
const COST_DIGITS = 6
/** 日志内容超过该字符数时提供展开/收起 */
const CONTENT_CLAMP_LENGTH = 60
/** 日志列表时间展示格式 */
const LOG_TIME_FORMAT = '{m}-{d} {h}:{i}'

const modelList = ref([])
const currentModel = ref('auto-model')
const currModelUsage = ref({})
const isLoaded = ref(false)
const logList = ref([])
const logLoading = ref(true)
const modelPickerVisible = ref(false)
const expandedMap = reactive({})

const modelColumns = computed(() => modelList.value.map(item => ({ label: item, value: item })))

/** 使用率（0~1），总额度为空或为0时按0处理 */
const usagePercent = computed(() => {
  const total = toNumber(currModelUsage.value.totalGranted)
  const used = toNumber(currModelUsage.value.totalUsed)
  if (!total) return 0
  return Math.min(used / total, 1)
})

/** 使用率文案 */
const usagePercentText = computed(() => `${Math.round(usagePercent.value * 100)}%`)

/** 进度条宽度 */
const usagePercentWidth = computed(() => `${(usagePercent.value * 100).toFixed(2)}%`)

/** 总额度（美元） */
const grantedAmount = computed(() => formatDollar(currModelUsage.value.totalGranted, AMOUNT_DIGITS))

/** 已使用（美元） */
const usedAmount = computed(() => formatDollar(currModelUsage.value.totalUsed, AMOUNT_DIGITS))

/** 剩余可用（美元） */
const availableAmount = computed(() => formatDollar(currModelUsage.value.totalAvailable, AMOUNT_DIGITS))

onLoad((options) => {
  proxy.$setPageTitle(options.pageTitle)
  initData()
})

onPullDownRefresh(async () => {
  await initData()
  toast.success('刷新成功')
})

/**
 * 初始化页面数据：模型列表、额度、日志
 */
async function initData() {
  try {
    // 加载模型列表，失败不影响额度与日志展示
    try {
      const modelRes = await getAiModels()
      if (modelRes.code === 200 && modelRes.data) {
        modelList.value = modelRes.data.map(item => item.id)
        const currentModelName = await getAiCurrentModel()
        currentModel.value = currentModelName.msg
      }
    } catch (e) {
      // 异常提示已由请求拦截器统一处理
    }
    // 加载用量与日志
    await Promise.all([loadTokenUsage(), loadTokenLog()])
  } finally {
    // 无论成功失败，都关闭下拉刷新
    uni.stopPullDownRefresh()
  }
}

/**
 * 加载令牌额度
 */
async function loadTokenUsage() {
  try {
    const res = await getAiTokenUsage()
    if (res.code === 200) {
      currModelUsage.value = res.data || {}
    }
  } catch (e) {
    // 异常提示已由请求拦截器统一处理
  } finally {
    isLoaded.value = true
  }
}

/**
 * 加载令牌使用日志
 */
async function loadTokenLog() {
  logLoading.value = true
  try {
    const res = await getAiTokenLog()
    if (res.code === 200) logList.value = res.data || []
  } catch (e) {
    // 异常提示已由请求拦截器统一处理
  } finally {
    logLoading.value = false
  }
}

/**
 * 切换当前使用模型
 * @param {Object} event 选择器确认事件
 */
function changeModel({ value }) {
  // 获取选中的新模型
  const newModel = value[0]
  // 如果和当前模型一样，不处理
  if (newModel === currentModel.value) return
  dialog.confirm({ msg: `是否从模型：${currentModel.value}变更为：${newModel}` }).then(async () => {
    const res = await setAiCurrentModel(newModel)
    if (res.code === 200) {
      toast.success('切换成功')
      currentModel.value = newModel
    }
  }).catch(() => {})
}

/**
 * 数值兜底转换，非数字统一按0处理
 * @param {Number|String} value 原始值
 * @returns {Number} 数字值
 */
function toNumber(value) {
  const num = Number(value)
  return Number.isFinite(num) ? num : 0
}

/**
 * 额度转换为美元金额文本
 * @param {Number|String} quota 额度值
 * @param {Number} digits 保留小数位
 * @returns {String} 美元金额
 */
function formatDollar(quota, digits) {
  return (toNumber(quota) / QUOTA_PER_DOLLAR).toFixed(digits)
}

/**
 * 格式化日志时间
 * @param {String|Number} time 时间值
 * @returns {String} 时间文本
 */
function formatLogTime(time) {
  return formatTime(time, LOG_TIME_FORMAT) || '-'
}

/**
 * 格式化耗时，最多保留两位小数并去除多余的0
 * @param {Number|String} useTime 耗时（秒）
 * @returns {String} 耗时文本
 */
function formatUseTime(useTime) {
  return `${Number(toNumber(useTime).toFixed(2))}s`
}

/**
 * 内容是否需要展开/收起
 * @param {String} content 日志内容
 * @returns {Boolean} 是否超出折叠阈值
 */
function isLongContent(content) {
  return String(content || '').length > CONTENT_CLAMP_LENGTH
}

/**
 * 展开/收起日志内容
 * @param {String|Number} id 日志ID
 */
function toggleContent(id) {
  expandedMap[id] = !expandedMap[id]
}

/**
 * 解析日志扩展字段中的实际模型名称
 * @param {String} otherStr 扩展字段JSON字符串
 * @returns {String} 实际模型名称
 */
function getUpstreamModelName(otherStr) {
  try {
    return JSON.parse(otherStr || '{}').upstream_model_name || ''
  } catch (e) {
    return ''
  }
}
</script>

<style lang="scss" scoped>
.ai-page {
  min-height: 100vh;
  padding: 24rpx 24rpx 60rpx;
  background-color: #f5f7fa;
  box-sizing: border-box;
}

/* 通用卡片：细边框 + 弱阴影 */
.card {
  background-color: #fff;
  border: 1px solid rgba(31, 35, 41, 0.06);
  border-radius: 24rpx;
  box-shadow: 0 4rpx 16rpx rgba(31, 36, 48, 0.04);
}

/* 加载态 */
.state-box {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 60rpx 0;
}

/* ============ 当前模型 ============ */
.model-card {
  display: flex;
  align-items: center;
  gap: 20rpx;
  padding: 26rpx 28rpx;

  &:active {
    background-color: #fafbfc;
  }
}

.model-icon {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 72rpx;
  height: 72rpx;
  border-radius: 20rpx;
  background-color: rgba(102, 126, 234, 0.1);
}

.model-main {
  flex: 1;
  min-width: 0;
}

.model-label {
  display: block;
  font-size: 22rpx;
  color: #939aac;
}

.model-name {
  display: block;
  margin-top: 6rpx;
  font-size: 30rpx;
  font-weight: 600;
  line-height: 1.4;
  color: #1f2329;
  word-break: break-all;
}

.switch-pill {
  flex-shrink: 0;
  display: inline-flex;
  align-items: center;
  gap: 8rpx;
  height: 56rpx;
  padding: 0 22rpx;
  border: 1px solid rgba(102, 126, 234, 0.24);
  border-radius: 999rpx;
  background-color: rgba(102, 126, 234, 0.08);
}

.switch-text {
  font-size: 24rpx;
  color: #5464dc;
}

/* ============ 令牌额度 ============ */
.quota-card {
  margin-top: 24rpx;
  padding: 30rpx 28rpx 26rpx;
}

.quota-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.card-title {
  font-size: 28rpx;
  font-weight: 600;
  color: #1f2329;
}

.quota-rate {
  font-size: 22rpx;
  color: #939aac;
}

.quota-amount {
  display: flex;
  align-items: baseline;
  margin-top: 20rpx;
}

.amount-symbol {
  font-size: 30rpx;
  font-weight: 600;
  color: #1f2329;
}

.amount-num {
  margin-left: 4rpx;
  font-size: 60rpx;
  font-weight: 700;
  line-height: 1.1;
  color: #1f2329;
  letter-spacing: -1rpx;
}

.amount-unit {
  margin-left: 12rpx;
  font-size: 22rpx;
  color: #939aac;
}

.progress-track {
  height: 12rpx;
  margin-top: 24rpx;
  border-radius: 999rpx;
  background-color: #eef0f5;
  overflow: hidden;
}

.progress-fill {
  height: 100%;
  border-radius: 999rpx;
  background: linear-gradient(90deg, #667eea 0%, #764ba2 100%);
  transition: width 0.3s ease;
}

.quota-stats {
  display: flex;
  align-items: center;
  margin-top: 28rpx;
}

.stat-item {
  flex: 1;
  text-align: center;
}

.stat-label {
  display: block;
  font-size: 22rpx;
  color: #939aac;
}

.stat-value {
  display: block;
  margin-top: 8rpx;
  font-size: 28rpx;
  font-weight: 600;
  color: #1f2329;

  &.used {
    color: #f08c3a;
  }
}

.stat-divider {
  width: 1px;
  height: 48rpx;
  background-color: #eef0f6;
}

/* ============ 使用日志 ============ */
.section-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin: 36rpx 4rpx 20rpx;
}

.section-title {
  font-size: 30rpx;
  font-weight: 600;
  color: #1f2329;
}

.log-card {
  padding: 26rpx 28rpx;
  margin-bottom: 20rpx;
}

.log-top {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16rpx;
}

.log-tags {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12rpx;
}

/* 模型标签：长模型名完整折行展示，不截断 */
.model-tag {
  max-width: 100%;
  padding: 6rpx 16rpx;
  border-radius: 8rpx;
  font-size: 22rpx;
  line-height: 1.5;
  color: #5464dc;
  background-color: rgba(102, 126, 234, 0.08);
  white-space: normal;
  word-break: break-all;
}

.stream-tag {
  padding: 4rpx 12rpx;
  border-radius: 8rpx;
  font-size: 20rpx;
  line-height: 1.5;
  color: #2f9e63;
  background-color: #eefaf3;

  &.non-stream {
    color: #d98324;
    background-color: #fdf5ec;
  }
}

.log-time {
  flex-shrink: 0;
  padding-top: 6rpx;
  font-size: 22rpx;
  line-height: 1.5;
  color: #a2a8ba;
}

.log-content {
  margin-top: 18rpx;
}

.content-text {
  font-size: 26rpx;
  line-height: 1.6;
  color: #3a4052;
  word-break: break-all;

  &.clamped {
    display: -webkit-box;
    -webkit-box-orient: vertical;
    -webkit-line-clamp: 3;
    overflow: hidden;
  }
}

.expand-text {
  display: block;
  margin-top: 8rpx;
  font-size: 22rpx;
  color: #667eea;
}

.log-metrics {
  display: flex;
  gap: 12rpx;
  margin-top: 20rpx;
}

.metric-item {
  flex: 1;
  min-width: 0;
  padding: 14rpx 16rpx;
  border-radius: 12rpx;
  background-color: #f7f8fb;
}

.metric-label {
  display: block;
  font-size: 20rpx;
  color: #939aac;
}

.metric-value {
  display: block;
  margin-top: 6rpx;
  font-size: 26rpx;
  font-weight: 600;
  color: #1f2329;
  word-break: break-all;
}

.log-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16rpx;
  margin-top: 18rpx;
  padding-top: 16rpx;
  border-top: 1px solid #f0f2f5;
}

.real-model {
  flex: 1;
  min-width: 0;
  font-size: 22rpx;
  line-height: 1.5;
  color: #939aac;
  word-break: break-all;
}

.cost-text {
  flex-shrink: 0;
  font-size: 26rpx;
  font-weight: 600;
  color: #e5484d;
}

:deep(.page-empty) {
  padding: 80rpx 0;
}
</style>
