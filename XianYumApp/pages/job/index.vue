<template>
  <view class="job-container">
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
      <view class="circle-btn log" @tap="openJobLog()">
        <wd-icon name="history" size="18px" color="#667eea" />
      </view>
      <view v-if="checkPermi(['job:mange:save'])" class="circle-btn add" @tap="handleAdd">
        <wd-icon name="plus" size="18px" color="#5aa832" />
      </view>
      <view class="circle-btn filter" :class="{ active: hasFilter }" @tap="showFilter = true">
        <wd-icon name="list" size="18px" color="#606266" />
      </view>
    </view>

    <view v-if="loading && jobList.length === 0" class="page-loading">
      <wd-loading size="64rpx" color="#667eea" />
    </view>

    <view v-else-if="jobList.length > 0" class="job-list">
      <view
          v-for="item in jobList"
          :key="item.jobId"
          class="job-card"
          @tap="handleView(item)"
      >
        <view class="job-head">
          <text class="job-title">{{ item.jobName || '未命名任务' }}</text>
          <view class="head-right">
            <view class="status-tag" :class="isNormal(item) ? 'is-success' : 'is-gray'">
              <view class="tag-dot"></view>
              <text>{{ isNormal(item) ? '正常' : '暂停' }}</text>
            </view>
            <view v-if="hasAnyAction" class="more-btn" @tap.stop="openActionMenu(item)">
              <wd-icon name="more-vertical" size="16px" color="#909399" />
            </view>
            <wd-icon v-else name="right" size="14px" color="#c0c4cc" />
          </view>
        </view>

        <view class="meta-box">
          <view class="meta-row">
            <text class="lbl">CRON</text>
            <text class="val mono">{{ item.cronExpression || '-' }}</text>
          </view>
          <view class="meta-row">
            <text class="lbl">JobHandler</text>
            <text class="val mono">{{ item.jobHandler || '-' }}</text>
          </view>
          <view class="meta-row">
            <text class="lbl">下次执行</text>
            <text class="val" :class="{ 'next-time': isNormal(item) }">{{ getNextTime(item) }}</text>
          </view>
          <view class="meta-row">
            <text class="lbl">创建日期</text>
            <text class="val">{{ formatTime(item.createTime) || '-' }}</text>
          </view>
        </view>
      </view>

      <wd-loadmore
          v-if="loadMoreStatus !== 'more'"
          :state="loadmoreState"
          loading-text="正在加载..."
          finished-text="没有更多数据了"
      />
      <view v-else class="load-more-tip">上拉显示更多</view>
    </view>

    <wd-empty v-else custom-class="page-empty" tip="暂无定时任务" />

    <!-- 筛选抽屉 -->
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
            <view class="filter-label">任务状态</view>
            <view class="chip-list">
              <view class="chip" :class="{ active: queryParams.status === undefined }" @tap="queryParams.status = undefined">全部</view>
              <view class="chip" :class="{ active: queryParams.status === '0' }" @tap="queryParams.status = '0'">正常</view>
              <view class="chip" :class="{ active: queryParams.status === '1' }" @tap="queryParams.status = '1'">暂停</view>
            </view>
          </view>
        </scroll-view>
        <view class="drawer-footer">
          <view class="drawer-btn reset" @tap="resetQuery">重置</view>
          <view class="drawer-btn confirm" @tap="handleFilterConfirm">确定</view>
        </view>
      </view>
    </wd-popup>

    <!-- 任务详情 -->
    <wd-popup
        v-model="showDetail"
        position="bottom"
        round
        :z-index="2100"
        :safe-area-inset-bottom="true"
        custom-style="height: 74vh; display: flex; flex-direction: column; overflow: hidden;"
    >
      <view class="detail-content">
        <view class="detail-header">
          <text class="detail-title">任务详情</text>
          <wd-icon name="close" size="20px" color="#909399" @click="showDetail = false" />
        </view>
        <scroll-view scroll-y class="detail-body">
          <view class="detail-row">
            <text class="row-label">任务编号</text>
            <text class="row-value">{{ detailData.jobId || '-' }}</text>
          </view>
          <view class="detail-row">
            <text class="row-label">任务名称</text>
            <text class="row-value">{{ detailData.jobName || '-' }}</text>
          </view>
          <view class="detail-row">
            <text class="row-label">JobHandler</text>
            <text class="row-value mono">{{ detailData.jobHandler || '-' }}</text>
          </view>
          <view class="detail-row">
            <text class="row-label">cron 表达式</text>
            <view class="row-value">
              <text class="cron-pill">{{ detailData.cronExpression || '-' }}</text>
            </view>
          </view>
          <view class="detail-row">
            <text class="row-label">下次执行</text>
            <text class="row-value next-time">{{ formatTime(detailData.nextValidTime) || '-' }}</text>
          </view>
          <view class="detail-row">
            <text class="row-label">任务状态</text>
            <view class="row-value">
              <view class="status-tag" :class="isNormal(detailData) ? 'is-success' : 'is-gray'">
                <view class="tag-dot"></view>
                <text>{{ isNormal(detailData) ? '正常' : '暂停' }}</text>
              </view>
            </view>
          </view>
          <view class="detail-row">
            <text class="row-label">是否并发</text>
            <text class="row-value">{{ getConcurrentText(detailData.concurrent) }}</text>
          </view>
          <view class="detail-row">
            <text class="row-label">执行策略</text>
            <text class="row-value">{{ getMisfireText(detailData.misfirePolicy) }}</text>
          </view>
          <view class="detail-row">
            <text class="row-label">告警通知</text>
            <text class="row-value">{{ detailData.messageCode || '-' }}</text>
          </view>
          <view class="detail-row">
            <text class="row-label">任务参数</text>
            <view class="row-value">
              <text v-if="detailData.jobParams" class="code-block">{{ detailData.jobParams }}</text>
              <text v-else>-</text>
            </view>
          </view>
          <view class="detail-row">
            <text class="row-label">任务备注</text>
            <text class="row-value">{{ detailData.remark || '-' }}</text>
          </view>
          <view class="detail-row">
            <text class="row-label">创建时间</text>
            <text class="row-value">{{ formatTime(detailData.createTime) || '-' }}</text>
          </view>
        </scroll-view>
        <view
            v-if="checkPermi(['job:mange:once']) || checkPermi(['job:mange:update'])"
            class="detail-footer"
        >
          <view
              v-if="checkPermi(['job:mange:once'])"
              class="foot-btn ghost"
              @tap="handleRun(detailData)"
          >执行一次</view>
          <view
              v-if="checkPermi(['job:mange:update'])"
              class="foot-btn primary"
              @tap="handleEdit(detailData)"
          >修改任务</view>
        </view>
      </view>
    </wd-popup>

    <!-- 更多操作 -->
    <wd-action-sheet v-model="showActionMenu" :z-index="2500" custom-class="job-action-sheet">
      <view class="action-header">
        <text class="action-title">{{ actionData.jobName || '未命名任务' }}</text>
      </view>
      <view
          v-if="checkPermi(['job:mange:once'])"
          class="action-item"
          @tap="handleRunFromMenu"
      >执行一次</view>
      <view
          v-if="checkPermi(['job:log:page'])"
          class="action-item"
          @tap="handleJobLog"
      >调度日志</view>
      <view
          v-if="checkPermi(['job:mange:update'])"
          class="action-item"
          @tap="handleToggleStatus"
      >{{ isNormal(actionData) ? '暂停任务' : '启用任务' }}</view>
      <view
          v-if="checkPermi(['job:mange:update'])"
          class="action-item"
          @tap="handleEditFromMenu"
      >修改</view>
      <view
          v-if="checkPermi(['job:mange:delete'])"
          class="action-item danger"
          @tap="handleDeleteFromMenu"
      >删除</view>
      <view class="action-cancel" @tap="showActionMenu = false">取消</view>
    </wd-action-sheet>

    <wd-toast />
    <wd-dialog />
  </view>
</template>

<script setup>
import { ref, reactive, computed, getCurrentInstance } from 'vue'
import { onLoad, onUnload, onPullDownRefresh, onReachBottom } from '@dcloudio/uni-app'
import tab from '@/plugins/tab'
import { listJob, getJob, delJob, runJob, changeJobStatus } from '@/api/job/job'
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
const jobList = ref([])
const total = ref(0)
const loading = ref(false)
const hasMore = ref(true)
const loadMoreStatus = ref('more')
const showFilter = ref(false)
const showDetail = ref(false)
const detailData = ref({})
const showActionMenu = ref(false)
const actionData = ref({})

const hasFilter = computed(() => !!(queryParams.jobHandler || queryParams.status !== undefined))
const loadmoreState = computed(() => {
  if (loadMoreStatus.value === 'noMore') return 'finished'
  if (loadMoreStatus.value === 'loading') return 'loading'
  return ''
})
const hasAnyAction = computed(() => {
  return checkPermi(['job:mange:once'])
      || checkPermi(['job:mange:update'])
      || checkPermi(['job:mange:delete'])
      || checkPermi(['job:log:page'])
})

const isNormal = (item) => String(item.status) === '0'

const getNextTime = (item) => {
  if (!isNormal(item)) return '-'
  return formatTime(item.nextValidTime) || '-'
}

const getConcurrentText = (value) => {
  if (String(value) === '0') return '允许'
  if (String(value) === '1') return '禁止'
  return '-'
}

const getMisfireText = (value) => {
  const map = {
    '0': '默认策略',
    '1': '立即执行',
    '2': '执行一次',
    '3': '放弃执行'
  }
  return map[String(value)] || '-'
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
    const response = await listJob(queryParams)
    if (response.code === 200) {
      const listData = response.data || []
      const totalNum = response.total || 0
      if (type === 'refresh' || queryParams.pageNum === 1) {
        jobList.value = listData
      } else {
        jobList.value = [...jobList.value, ...listData]
      }
      total.value = totalNum
      hasMore.value = jobList.value.length < totalNum
      loadMoreStatus.value = hasMore.value ? 'more' : 'noMore'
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
  jobList.value = []
  hasMore.value = true
  loadMoreStatus.value = 'more'
  getList('refresh')
}

const clearKeyword = () => {
  queryParams.jobName = undefined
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
  detailData.value = item
  showDetail.value = true
  try {
    const response = await getJob(item.jobId)
    if (response.code === 200 && response.data) {
      detailData.value = response.data
    }
  } catch (error) {
    // 请求异常已由拦截器提示，保留列表数据展示
  }
}

const openActionMenu = (item) => {
  actionData.value = item
  showActionMenu.value = true
}

const handleAdd = () => {
  tab.navigateTo('/pages/job/edit')
}

const handleEdit = (item) => {
  showDetail.value = false
  tab.navigateTo('/pages/job/edit?jobId=' + item.jobId)
}

const handleEditFromMenu = () => {
  const item = actionData.value
  showActionMenu.value = false
  handleEdit(item)
}

// 打开调度日志：不传 jobHandler 时查看全部任务日志
const openJobLog = (jobHandler) => {
  const handler = jobHandler ? encodeURIComponent(jobHandler) : ''
  tab.navigateTo('/pages/job/log?pageTitle=' + encodeURIComponent('调度日志') + (handler ? '&jobHandler=' + handler : ''))
}

const handleJobLog = () => {
  const item = actionData.value
  showActionMenu.value = false
  openJobLog(item.jobHandler)
}

const handleRun = (item) => {
  showActionMenu.value = false
  dialog.confirm({ zIndex: 3000, msg: `确认要立即执行一次【${item.jobName || '该任务'}】吗？` }).then(async () => {
    try {
      const response = await runJob(item.jobId)
      if (response.code === 200) {
        toast.success({ msg: '执行成功', zIndex: 3000 })
      }
    } catch (error) {
      // 请求异常已由拦截器提示
    }
  }).catch(() => {})
}

const handleRunFromMenu = () => {
  const item = actionData.value
  handleRun(item)
}

const handleToggleStatus = () => {
  const item = actionData.value
  showActionMenu.value = false
  const nextStatus = isNormal(item) ? '1' : '0'
  const text = nextStatus === '0' ? '启用' : '暂停'
  dialog.confirm({ zIndex: 3000, msg: `确认要${text}任务【${item.jobName || '未命名任务'}】吗？` }).then(async () => {
    try {
      const response = await changeJobStatus({ ...item, status: nextStatus })
      if (response.code === 200) {
        toast.success(text + '成功')
        handleQuery()
      }
    } catch (error) {
      // 请求异常已由拦截器提示
    }
  }).catch(() => {})
}

const handleDelete = (item) => {
  dialog.confirm({ zIndex: 3000, msg: `请谨慎操作，确认删除任务【${item.jobName || '未命名任务'}】吗？` }).then(async () => {
    try {
      const response = await delJob([item.jobId])
      if (response.code === 200) {
        toast.success('删除成功')
        handleQuery()
      }
    } catch (error) {
      // 请求异常已由拦截器提示
    }
  }).catch(() => {})
}

const handleDeleteFromMenu = () => {
  const item = actionData.value
  showActionMenu.value = false
  handleDelete(item)
}

const refreshHandler = () => {
  handleQuery()
}

onLoad((options) => {
  proxy.$setPageTitle(options.pageTitle || '定时任务')
  uni.$on('refreshJobList', refreshHandler)
  getList()
})

onUnload(() => {
  uni.$off('refreshJobList', refreshHandler)
})

onPullDownRefresh(() => {
  queryParams.pageNum = 1
  jobList.value = []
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

.job-container {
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

      &.add {
        background-color: rgba($color-success, 0.1);
      }

      &.log {
        background-color: rgba($color-main, 0.1);
      }

      &.filter {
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
      }

      &:active {
        opacity: 0.7;
      }
    }
  }

  .job-list {
    padding: 20rpx 24rpx 40rpx;

    .load-more-tip {
      text-align: center;
      font-size: 24rpx;
      color: $color-gray;
      padding: 24rpx 0;
    }

    .job-card {
      background-color: $color-card;
      margin-bottom: 24rpx;
      border-radius: 20rpx;
      box-shadow: 0 2rpx 12rpx rgba(0, 0, 0, 0.05);
      overflow: hidden;

      &:active {
        opacity: 0.95;
      }

      .job-head {
        display: flex;
        align-items: center;
        justify-content: space-between;
        gap: 16rpx;
        padding: 24rpx 28rpx 8rpx;

        .job-title {
          flex: 1;
          min-width: 0;
          font-size: 30rpx;
          font-weight: 600;
          color: $color-text;
          overflow: hidden;
          text-overflow: ellipsis;
          white-space: nowrap;
        }

        .head-right {
          display: flex;
          align-items: center;
          gap: 12rpx;
          flex-shrink: 0;

          .more-btn {
            width: 44rpx;
            height: 44rpx;
            display: flex;
            align-items: center;
            justify-content: center;
            border-radius: 50%;

            &:active {
              opacity: 0.6;
              background-color: #f5f7fa;
            }
          }
        }
      }

      .meta-box {
        padding: 0 28rpx 20rpx;

        .meta-row {
          display: flex;
          align-items: flex-start;
          padding: 8rpx 0;
          line-height: 1.6;

          .lbl {
            width: 150rpx;
            margin-right: 16rpx;
            flex-shrink: 0;
            font-size: 24rpx;
            color: $color-gray;
          }

          .val {
            flex: 1;
            min-width: 0;
            font-size: 24rpx;
            color: $color-text-light;
            word-break: break-all;

            &.mono {
              font-family: "SFMono-Regular", Menlo, Consolas, "Liberation Mono", monospace;
              font-size: 24rpx;
              color: #5a6472;
            }

            &.next-time {
              color: $color-main;
              font-weight: 500;
            }
          }
        }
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
  gap: 8rpx;
  padding: 6rpx 16rpx;
  border-radius: 8rpx;
  font-size: 22rpx;
  line-height: 1.4;
  flex-shrink: 0;

  .tag-dot {
    width: 10rpx;
    height: 10rpx;
    border-radius: 50%;
    background-color: currentColor;
  }

  &.is-success {
    color: #5aa832;
    background-color: #f0f9eb;
  }

  &.is-gray {
    color: $color-gray;
    background-color: #f4f4f5;
  }
}

.cron-pill {
  display: inline-block;
  max-width: 100%;
  padding: 6rpx 16rpx;
  font-family: "SFMono-Regular", Menlo, Consolas, "Liberation Mono", monospace;
  font-size: 24rpx;
  color: #4f5b7d;
  background-color: #f5f7fa;
  border: 1rpx solid #eef0f5;
  border-radius: 8rpx;
  word-break: break-all;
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

      &:last-child {
        margin-bottom: 0;
      }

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
  height: 74vh;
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
    flex: 1;
    height: 0;
    padding: 8rpx 32rpx 16rpx;
    box-sizing: border-box;
  }

  .detail-row {
    display: flex;
    align-items: flex-start;
    padding: 20rpx 0;
    border-bottom: 1rpx solid #f5f5f5;

    &:last-child {
      border-bottom: none;
    }

    .row-label {
      width: 150rpx;
      flex-shrink: 0;
      font-size: 26rpx;
      color: $color-gray;
    }

    .row-value {
      flex: 1;
      min-width: 0;
      font-size: 26rpx;
      color: $color-text;
      word-break: break-all;
      line-height: 1.6;

      &.mono {
        font-family: "SFMono-Regular", Menlo, Consolas, "Liberation Mono", monospace;
        font-size: 26rpx;
      }

      &.next-time {
        color: $color-main;
      }
    }

    .code-block {
      display: block;
      padding: 14rpx 18rpx;
      font-family: "SFMono-Regular", Menlo, Consolas, "Liberation Mono", monospace;
      font-size: 23rpx;
      color: #4f5b7d;
      line-height: 1.6;
      background-color: #f5f7fa;
      border-radius: 10rpx;
      word-break: break-all;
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

      &.primary {
        background: linear-gradient(135deg, #667eea, #764ba2);
        color: #fff;
        font-weight: 500;
      }

      &:active {
        opacity: 0.8;
      }
    }
  }
}

/* 操作菜单 */
:deep(.job-action-sheet) {
  padding: 0 24rpx 24rpx;
  background-color: $color-card;

  .action-header {
    padding: 28rpx 8rpx;
    text-align: center;
    border-bottom: 1rpx solid $color-border;

    .action-title {
      font-size: 26rpx;
      color: $color-gray;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
  }

  .action-item {
    height: 96rpx;
    line-height: 96rpx;
    text-align: center;
    font-size: 30rpx;
    color: $color-text;
    border-bottom: 1rpx solid #f5f5f5;

    &.danger {
      color: $color-danger;
    }

    &:active {
      background-color: #fafafa;
    }
  }

  .action-cancel {
    margin-top: 16rpx;
    height: 96rpx;
    line-height: 96rpx;
    text-align: center;
    font-size: 30rpx;
    color: $color-text-light;
    background-color: #f5f7fa;
    border-radius: 16rpx;

    &:active {
      opacity: 0.8;
    }
  }
}
</style>
