<template>
  <view class="log-container">
    <view class="top-bar">
      <view class="search-input-wrap">
        <wd-icon name="search-line" size="16px" color="#909399" />
        <wd-input
            v-model="queryParams.jobName"
            custom-class="search-inner"
            placeholder="搜索任务名称"
            confirm-type="search"
            @confirm="handleQuery"
        />
        <wd-icon
            v-if="queryParams.jobName"
            name="close-circle"
            size="14px"
            color="#c0c4cc"
            @click="clearKeyword"
        />
      </view>
      <view class="circle-btn filter" :class="{ active: hasFilter }" @tap="showFilter = true">
        <wd-icon name="list" size="18px" color="#606266" />
      </view>
      <view
          v-if="checkPermi(['job:log:delete'])"
          class="circle-btn clear"
          @tap="handleClean"
      >
        <wd-icon name="delete" size="18px" color="#f56c6c" />
      </view>
    </view>

    <view v-if="hasCount" class="summary-bar">
      <view
          class="summary-item total"
          :class="{ active: queryParams.status === undefined }"
          @tap="selectStatus(undefined)"
      >
        <text class="num blue">{{ statusCount.successCount + statusCount.failCount }}</text>
        <text class="label">总记录</text>
      </view>
      <view
          class="summary-item success"
          :class="{ active: queryParams.status === '0' }"
          @tap="selectStatus('0')"
      >
        <text class="num green">{{ statusCount.successCount }}</text>
        <text class="label">执行成功</text>
      </view>
      <view
          class="summary-item fail"
          :class="{ active: queryParams.status === '1' }"
          @tap="selectStatus('1')"
      >
        <text class="num red">{{ statusCount.failCount }}</text>
        <text class="label">执行失败</text>
      </view>
    </view>

    <view v-if="loading && logList.length === 0" class="page-loading">
      <wd-loading size="64rpx" color="#667eea" />
    </view>

    <view v-else-if="logList.length > 0" class="log-list">
      <view v-for="item in logList" :key="item.id" class="log-card" @tap="handleView(item)">
        <view class="log-top">
          <text class="log-name">{{ item.jobName || '未命名任务' }}</text>
          <view class="status-tag" :class="isFail(item) ? 'is-fail' : 'is-success'">
            {{ isFail(item) ? '失败' : '正常' }}
          </view>
          <text class="duration">{{ formatDuration(item.jobRunTime) }}</text>
        </view>
        <text class="handler-line">{{ item.jobHandler || '-' }}</text>
        <view class="log-info">
          <view class="info-row">
            <text class="lbl">开始时间</text>
            <text class="val">{{ formatTime(item.startTime) || '-' }}</text>
          </view>
          <view class="info-row">
            <text class="lbl">结束时间</text>
            <text class="val">{{ formatTime(item.stopTime) || '-' }}</text>
          </view>
          <view class="info-row">
            <text class="lbl">执行 IP</text>
            <text class="val">{{ item.executeIp || '-' }}</text>
          </view>
        </view>
        <view v-if="item.exceptionInfo" class="err-line">{{ item.exceptionInfo }}</view>
      </view>

      <wd-loadmore
          v-if="loadMoreStatus !== 'more'"
          :state="loadmoreState"
          loading-text="正在加载..."
          finished-text="没有更多数据了"
      />
      <view v-else class="load-more-tip">上拉显示更多</view>
    </view>

    <wd-empty v-else custom-class="page-empty" :tip="queryParams.status === undefined ? '暂无调度日志' : '暂无该状态的调度日志'" />

    <!-- 筛选抽屉 -->
    <wd-popup
        v-model="showFilter"
        position="bottom"
        round
        :z-index="2000"
        custom-style="max-height: 78vh; display: flex; flex-direction: column; overflow: hidden;"
    >
      <view class="drawer-content">
        <view class="drawer-header">
          <text class="drawer-title">筛选条件</text>
          <wd-icon name="close" size="20px" color="#909399" @click="showFilter = false" />
        </view>
        <scroll-view scroll-y class="drawer-body">
          <view class="filter-group">
            <view class="filter-label">JobHandler</view>
            <view class="filter-input-wrap">
              <wd-input
                  v-model="queryParams.jobHandler"
                  custom-class="filter-inner"
                  placeholder="请输入 JobHandler"
              />
            </view>
          </view>
          <view class="filter-group">
            <view class="filter-label">执行状态</view>
            <view class="chip-list">
              <view class="chip" :class="{ active: queryParams.status === undefined }" @tap="queryParams.status = undefined">全部</view>
              <view class="chip" :class="{ active: queryParams.status === '0' }" @tap="queryParams.status = '0'">正常</view>
              <view class="chip" :class="{ active: queryParams.status === '1' }" @tap="queryParams.status = '1'">失败</view>
            </view>
          </view>
        </scroll-view>
        <view class="drawer-footer">
          <view class="drawer-btn reset" @tap="resetQuery">重置</view>
          <view class="drawer-btn confirm" @tap="handleFilterConfirm">确定</view>
        </view>
      </view>
    </wd-popup>

    <!-- 日志详情 -->
    <wd-popup
        v-model="showDetail"
        position="bottom"
        round
        :z-index="2100"
        :safe-area-inset-bottom="false"
        custom-style="max-height: 80vh; display: flex; flex-direction: column; overflow: hidden;"
    >
      <view class="detail-content">
        <view class="detail-header">
          <text class="detail-title">执行日志详情</text>
          <wd-icon name="close" size="20px" color="#909399" @click="showDetail = false" />
        </view>
        <scroll-view scroll-y class="detail-body">
          <view class="info-grid">
            <view class="grid-item">
              <text class="grid-label">任务名称</text>
              <text class="grid-value">{{ detailData.jobName || '-' }}</text>
            </view>
            <view class="grid-item">
              <text class="grid-label">任务 Handler</text>
              <text class="grid-value">{{ detailData.jobHandler || '-' }}</text>
            </view>
            <view class="grid-item">
              <text class="grid-label">执行状态</text>
              <view class="grid-value">
                <view class="status-tag" :class="isFail(detailData) ? 'is-fail' : 'is-success'">
                  {{ isFail(detailData) ? '失败' : '正常' }}
                </view>
              </view>
            </view>
            <view class="grid-item">
              <text class="grid-label">执行 IP</text>
              <text class="grid-value">{{ detailData.executeIp || '-' }}</text>
            </view>
            <view class="grid-item">
              <text class="grid-label">开始时间</text>
              <text class="grid-value">{{ formatTime(detailData.startTime) || '-' }}</text>
            </view>
            <view class="grid-item">
              <text class="grid-label">结束时间</text>
              <text class="grid-value">{{ formatTime(detailData.stopTime) || '-' }}</text>
            </view>
            <view class="grid-item">
              <text class="grid-label">执行耗时</text>
              <text class="grid-value">{{ formatDuration(detailData.jobRunTime) }}</text>
            </view>
          </view>

          <view v-if="detailData.exceptionInfo" class="log-block err">
            <view class="block-header">
              <text>异常信息</text>
            </view>
            <scroll-view scroll-y class="block-body err-body">
              <text class="block-text">{{ detailData.exceptionInfo }}</text>
            </scroll-view>
          </view>

          <view v-if="detailData.logMessage" class="log-block">
            <view class="block-header">
              <text>执行日志</text>
              <view class="copy-btn" @tap="handleCopyLog">复制日志</view>
            </view>
            <scroll-view scroll-y class="block-body">
              <text class="block-text">{{ detailData.logMessage }}</text>
            </scroll-view>
          </view>
        </scroll-view>
        <view class="detail-footer">
          <view
              v-if="checkPermi(['job:log:delete'])"
              class="foot-btn danger"
              @tap="handleDelete(detailData)"
          >删除日志</view>
          <view class="foot-btn ghost" @tap="showDetail = false">关 闭</view>
        </view>
      </view>
    </wd-popup>

    <wd-toast />
    <wd-dialog />
  </view>
</template>

<script setup>
import { ref, reactive, computed, getCurrentInstance } from 'vue'
import { onLoad, onPullDownRefresh, onReachBottom } from '@dcloudio/uni-app'
import { listJobLog, getJobLog, delJobLog, cleanJobLog, getJobLogStatusCount } from '@/api/job/jobLog'
import { checkPermi } from '@/utils/permission'
import { formatTime } from '@/utils/dateFormat'
import { useToast } from '@/uni_modules/wot-ui/components/wd-toast'
import { useDialog } from '@/uni_modules/wot-ui/components/wd-dialog'

const { proxy } = getCurrentInstance()
const toast = useToast()
const dialog = useDialog()

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  jobName: undefined,
  jobHandler: undefined,
  status: undefined
})
const logList = ref([])
const total = ref(0)
const loading = ref(false)
const hasMore = ref(true)
const loadMoreStatus = ref('more')
const showFilter = ref(false)
const showDetail = ref(false)
const detailData = ref({})

const hasFilter = computed(() => !!(queryParams.jobHandler || queryParams.status !== undefined))
const loadmoreState = computed(() => {
  if (loadMoreStatus.value === 'noMore') return 'finished'
  if (loadMoreStatus.value === 'loading') return 'loading'
  return ''
})
const statusCount = ref({ successCount: 0, failCount: 0 })
const hasCount = computed(() => statusCount.value.successCount + statusCount.value.failCount > 0)

const isFail = (item) => String(item.status) === '1'

const toCount = (value) => {
  const num = Number(value)
  return isNaN(num) ? 0 : num
}

const loadStatusCount = async () => {
  const params = {}
  if (queryParams.jobName) {
    params.jobName = queryParams.jobName
  }
  if (queryParams.jobHandler) {
    params.jobHandler = queryParams.jobHandler
  }
  try {
    const response = await getJobLogStatusCount(params)
    if (response.code === 200 && response.data) {
      statusCount.value = {
        successCount: toCount(response.data.successCount),
        failCount: toCount(response.data.failCount)
      }
    }
  } catch (error) {
    // 请求异常已由拦截器提示
  }
}

const formatDuration = (value) => {
  if (value === null || value === undefined || value === '') return '-'
  const ms = Number(value)
  if (isNaN(ms)) return '-'
  return ms < 1000 ? ms + ' ms' : (ms / 1000).toFixed(1) + ' s'
}

const getList = async (type = 'more') => {
  if (loading.value) {
    if (type === 'refresh') {
      uni.stopPullDownRefresh()
    }
    return
  }
  loading.value = true
  loadMoreStatus.value = 'loading'
  try {
    const response = await listJobLog(queryParams)
    if (response.code === 200) {
      const listData = response.data || []
      const totalNum = response.total || 0
      if (type === 'refresh' || queryParams.pageNum === 1) {
        logList.value = listData
      } else {
        logList.value = [...logList.value, ...listData]
      }
      total.value = totalNum
      hasMore.value = logList.value.length < totalNum
      loadMoreStatus.value = hasMore.value ? 'more' : 'noMore'
      if (type === 'refresh' || queryParams.pageNum === 1) {
        loadStatusCount()
      }
    } else {
      loadMoreStatus.value = 'more'
    }
  } catch (error) {
    loadMoreStatus.value = 'more'
  } finally {
    loading.value = false
    if (type === 'refresh') {
      uni.stopPullDownRefresh()
    }
  }
}

const handleQuery = () => {
  queryParams.pageNum = 1
  logList.value = []
  hasMore.value = true
  loadMoreStatus.value = 'more'
  getList('refresh')
}

const clearKeyword = () => {
  queryParams.jobName = undefined
  handleQuery()
}

// 点击统计卡片按状态筛选，再次点击同一项取消筛选
const selectStatus = (status) => {
  if (loading.value) return
  queryParams.status = queryParams.status === status ? undefined : status
  handleQuery()
}

const handleFilterConfirm = () => {
  showFilter.value = false
  handleQuery()
}

const resetQuery = () => {
  Object.assign(queryParams, {
    pageNum: 1,
    pageSize: 10,
    jobName: undefined,
    jobHandler: undefined,
    status: undefined
  })
  showFilter.value = false
  handleQuery()
}

const handleView = async (item) => {
  detailData.value = { ...item, logMessage: item.logMessage || null }
  showDetail.value = true
  try {
    const response = await getJobLog(item.id)
    if (response.code === 200 && response.data) {
      detailData.value = response.data
    }
  } catch (error) {
    // 请求异常已由拦截器提示，保留列表数据展示
  }
}

const handleCopyLog = () => {
  const text = detailData.value.logMessage || ''
  if (!text) {
    toast.show('暂无执行日志')
    return
  }
  uni.setClipboardData({
    data: text,
    success: () => {
      toast.success('日志已复制')
    }
  })
}

const handleDelete = (item) => {
  dialog.confirm({ msg: '确认删除该条调度日志吗？', zIndex: 3000 }).then(async () => {
    showDetail.value = false
    toast.loading({ msg: '删除中...', zIndex: 3000 })
    let success = false
    try {
      const response = await delJobLog([item.id])
      if (response.code === 200) {
        success = true
        toast.success({ msg: '删除成功', zIndex: 3000 })
        handleQuery()
      }
    } catch (error) {
      // 请求异常已由拦截器提示
    } finally {
      if (!success) {
        toast.close()
      }
    }
  }).catch(() => {})
}

const handleClean = () => {
  showFilter.value = false
  dialog.confirm({ msg: '确认清空全部调度日志吗？清空后不可恢复。', zIndex: 3000 }).then(async () => {
    try {
      const response = await cleanJobLog()
      if (response.code === 200) {
        toast.success('清空成功')
        handleQuery()
      }
    } catch (error) {
      // 请求异常已由拦截器提示
    }
  }).catch(() => {})
}

onLoad((options) => {
  proxy.$setPageTitle(options.pageTitle || '调度日志')
  if (options.jobHandler) {
    queryParams.jobHandler = decodeURIComponent(options.jobHandler)
  }
  getList()
})

onPullDownRefresh(() => {
  queryParams.pageNum = 1
  logList.value = []
  hasMore.value = true
  getList('refresh')
})

onReachBottom(() => {
  if (hasMore.value && !loading.value) {
    queryParams.pageNum++
    getList('more')
  }
})
</script>

<style lang="scss" scoped>
$color-main: #667eea;
$color-success: #67c23a;
$color-danger: #f56c6c;
$color-gray: #909399;
$color-text: #303133;
$color-text-light: #606266;
$color-border: #ebeef5;
$color-bg: #f5f5f5;
$color-card: #fff;

.log-container {
  background-color: $color-bg;
  min-height: 100vh;

  .page-loading {
    display: flex;
    justify-content: center;
    padding: 120rpx 0;
  }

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

      :deep(.search-inner) {
        flex: 1;
        min-width: 0;
        height: 100%;
        padding: 0;
        background: transparent;

        .wd-input__inner {
          height: 100%;
          font-size: 28rpx;
          color: $color-text;
        }

        .wd-input__placeholder {
          color: #c0c4cc;
          font-size: 28rpx;
        }
      }
    }

    .circle-btn {
      width: 72rpx;
      height: 72rpx;
      display: flex;
      align-items: center;
      justify-content: center;
      border-radius: 50%;
      flex-shrink: 0;
      background-color: #f5f7fa;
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

      &.clear {
        background-color: rgba($color-danger, 0.1);
      }

      &:active {
        opacity: 0.7;
      }
    }
  }

  .summary-bar {
    display: flex;
    gap: 16rpx;
    padding: 20rpx 24rpx 0;

    .summary-item {
      flex: 1;
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 4rpx;
      padding: 18rpx 0;
      background-color: $color-card;
      border: 1rpx solid transparent;
      border-radius: 16rpx;
      box-shadow: 0 2rpx 12rpx rgba(0, 0, 0, 0.05);
      box-sizing: border-box;
      transition: background-color 0.2s ease, border-color 0.2s ease;

      &:active {
        opacity: 0.75;
      }

      .num {
        font-size: 34rpx;
        font-weight: 700;
        line-height: 1.2;

        &.blue {
          color: $color-main;
        }

        &.green {
          color: $color-success;
        }

        &.red {
          color: $color-danger;
        }
      }

      .label {
        font-size: 22rpx;
        color: $color-gray;
        transition: color 0.2s ease;
      }

      &.total.active {
        background-color: rgba($color-main, 0.05);
        border-color: rgba($color-main, 0.35);

        .label {
          color: $color-main;
          font-weight: 600;
        }
      }

      &.success.active {
        background-color: rgba($color-success, 0.06);
        border-color: rgba($color-success, 0.4);

        .label {
          color: $color-success;
          font-weight: 600;
        }
      }

      &.fail.active {
        background-color: rgba($color-danger, 0.05);
        border-color: rgba($color-danger, 0.35);

        .label {
          color: $color-danger;
          font-weight: 600;
        }
      }
    }
  }

  .log-list {
    padding: 20rpx 24rpx 40rpx;

    .load-more-tip {
      text-align: center;
      font-size: 24rpx;
      color: $color-gray;
      padding: 24rpx 0;
    }

    .log-card {
      background-color: $color-card;
      margin-bottom: 24rpx;
      border-radius: 20rpx;
      box-shadow: 0 2rpx 12rpx rgba(0, 0, 0, 0.05);
      padding: 24rpx 28rpx;

      &:active {
        opacity: 0.95;
      }

      .log-top {
        display: flex;
        align-items: center;
        gap: 12rpx;

        .log-name {
          flex: 1;
          min-width: 0;
          font-size: 28rpx;
          font-weight: 600;
          color: $color-text;
          overflow: hidden;
          text-overflow: ellipsis;
          white-space: nowrap;
        }

        .duration {
          flex-shrink: 0;
          font-size: 22rpx;
          color: $color-gray;
        }
      }

      .handler-line {
        display: block;
        margin-top: 8rpx;
        font-family: Consolas, "Courier New", monospace;
        font-size: 23rpx;
        color: $color-gray;
      }

      .log-info {
        margin-top: 12rpx;

        .info-row {
          display: flex;
          align-items: flex-start;
          padding: 3rpx 0;
          font-size: 23rpx;
          line-height: 1.6;

          .lbl {
            width: 132rpx;
            flex-shrink: 0;
            color: $color-gray;
          }

          .val {
            flex: 1;
            min-width: 0;
            color: $color-text-light;
            word-break: break-all;
          }
        }
      }

      .err-line {
        margin-top: 14rpx;
        padding: 12rpx 18rpx;
        font-size: 22rpx;
        color: #d96a6a;
        background-color: #fef0f0;
        border-radius: 10rpx;
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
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
    border-radius: 20rpx;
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

.status-tag {
  display: inline-flex;
  align-items: center;
  padding: 4rpx 14rpx;
  border-radius: 8rpx;
  font-size: 22rpx;
  line-height: 1.4;
  flex-shrink: 0;

  &.is-success {
    color: #5aa832;
    background-color: #f0f9eb;
  }

  &.is-fail {
    color: $color-danger;
    background-color: #fef0f0;
  }
}

/* 筛选抽屉 */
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

      .filter-label {
        font-size: 28rpx;
        color: $color-text-light;
        margin-bottom: 20rpx;
      }

      .filter-input-wrap {
        height: 76rpx;
        background-color: #f5f7fa;
        border-radius: 12rpx;
        padding: 0 24rpx;
        display: flex;
        align-items: center;

        :deep(.filter-inner) {
          flex: 1;
          min-width: 0;
          height: 100%;
          padding: 0;
          background: transparent;

          .wd-input__inner {
            height: 100%;
            font-size: 28rpx;
            color: $color-text;
          }

          .wd-input__placeholder {
            color: #c0c4cc;
            font-size: 28rpx;
          }
        }
      }

      .chip-list {
        display: flex;
        flex-wrap: wrap;
        gap: 16rpx;

        .chip {
          padding: 14rpx 32rpx;
          background-color: #f5f7fa;
          border: 1rpx solid transparent;
          border-radius: 8rpx;
          font-size: 26rpx;
          color: $color-text-light;
          transition: all 0.2s;

          &.active {
            background-color: rgba($color-main, 0.1);
            color: $color-main;
            border-color: $color-main;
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
      }

      &.confirm {
        background: linear-gradient(135deg, #667eea, #764ba2);
        color: #fff;
      }

      &:active {
        opacity: 0.8;
      }
    }
  }
}

/* 详情弹层 */
.detail-content {
  display: flex;
  flex-direction: column;
  max-height: 80vh;
  background-color: $color-card;
  overflow: hidden;

  .detail-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 32rpx;
    border-bottom: 1rpx solid $color-border;
    flex-shrink: 0;

    .detail-title {
      font-size: 32rpx;
      font-weight: 600;
      color: $color-text;
    }
  }

  .detail-body {
    flex: 0 1 auto;
    min-height: 0;
    max-height: calc(80vh - 320rpx);
    padding: 20rpx 32rpx 16rpx;
    box-sizing: border-box;
  }

  .info-grid {
    display: flex;
    flex-wrap: wrap;
    padding-bottom: 16rpx;
    border-bottom: 1rpx solid #f5f6f8;

    .grid-item {
      width: 50%;
      padding: 10rpx 0;
      box-sizing: border-box;

      .grid-label {
        display: block;
        font-size: 22rpx;
        color: $color-gray;
        margin-bottom: 6rpx;
      }

      .grid-value {
        display: block;
        font-size: 25rpx;
        color: $color-text;
        line-height: 1.5;
        word-break: break-all;
      }
    }
  }

  .log-block {
    margin-top: 24rpx;
    border: 1rpx solid $color-border;
    border-radius: 14rpx;
    overflow: hidden;

    .block-header {
      display: flex;
      align-items: center;
      justify-content: space-between;
      padding: 14rpx 20rpx;
      font-size: 24rpx;
      color: $color-text-light;
      background-color: #f7f8fa;
      border-bottom: 1rpx solid $color-border;

      .copy-btn {
        font-size: 24rpx;
        color: $color-main;

        &:active {
          opacity: 0.7;
        }
      }
    }

    .block-body {
      max-height: 320rpx;
      padding: 16rpx 20rpx;
      background-color: #fbfcfd;
      box-sizing: border-box;

      .block-text {
        font-family: Consolas, "Courier New", monospace;
        font-size: 22rpx;
        line-height: 1.7;
        color: $color-text-light;
        white-space: pre-wrap;
        word-break: break-all;
      }
    }

    &.err {
      border-color: #fbc4c4;

      .block-header {
        color: $color-danger;
        background-color: #fef0f0;
        border-bottom-color: #fbc4c4;
      }

      .err-body {
        background-color: #fff8f8;

        .block-text {
          color: #c45656;
        }
      }
    }
  }

  .detail-footer {
    flex-shrink: 0;
    display: flex;
    gap: 20rpx;
    padding: 20rpx 32rpx;
    padding-bottom: calc(20rpx + env(safe-area-inset-bottom));
    border-top: 1rpx solid $color-border;

    .foot-btn {
      flex: 1;
      height: 84rpx;
      line-height: 84rpx;
      text-align: center;
      border-radius: 12rpx;
      font-size: 28rpx;

      &.ghost {
        background-color: #f5f7fa;
        color: $color-text-light;
      }

      &.danger {
        background-color: #fef0f0;
        color: $color-danger;
      }

      &:active {
        opacity: 0.8;
      }
    }
  }
}
</style>
