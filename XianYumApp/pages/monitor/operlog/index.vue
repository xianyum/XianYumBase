<template>
  <view class="operlog-container">
    <view class="top-bar">
      <view class="search-input-wrap">
        <wd-icon name="search-line" size="32rpx" color="#909399" />
        <wd-input
            v-model="queryParams.userName"
            custom-class="search-inner"
            placeholder="搜索账号"
            confirm-type="search"
            @confirm="handleQuery"
        />
        <wd-icon
            v-if="queryParams.userName"
            name="close-circle"
            size="28rpx"
            color="#c0c4cc"
            @click="clearUserName"
        />
      </view>
      <view class="filter-btn" :class="{ active: hasFilter }" @tap="showFilter = true">
        <wd-icon name="list" size="36rpx" color="#606266" />
      </view>
    </view>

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
          <wd-icon name="close" size="40rpx" color="#909399" @click="showFilter = false" />
        </view>
        <scroll-view scroll-y class="drawer-body">
          <view class="filter-group">
            <view class="filter-label">模块</view>
            <view class="filter-input-wrap">
              <wd-input
                  v-model="queryParams.module"
                  custom-class="filter-inner"
                  placeholder="请输入模块名称"
              />
            </view>
          </view>
          <view class="filter-group">
            <view class="filter-label">操作类型 <text class="multi-hint">可多选</text></view>
            <view class="chip-list">
              <view
                  v-for="item in operTypeOptions"
                  :key="item.dictValue"
                  class="chip"
                  :class="{ active: operTypeList.includes(item.dictValue) }"
                  @tap="toggleOperType(item.dictValue)"
              >{{ item.dictLabel }}</view>
            </view>
          </view>
          <view class="filter-group">
            <view class="filter-label">操作状态</view>
            <view class="chip-list">
              <view
                  class="chip"
                  :class="{ active: !queryParams.status }"
                  @tap="selectStatus(null)"
              >全部</view>
              <view
                  class="chip"
                  :class="{ active: queryParams.status === '1' }"
                  @tap="selectStatus('1')"
              >成功</view>
              <view
                  class="chip"
                  :class="{ active: queryParams.status === '0' }"
                  @tap="selectStatus('0')"
              >失败</view>
            </view>
          </view>
        </scroll-view>
        <view class="drawer-footer">
          <view class="drawer-btn reset" @tap="resetQuery">重置</view>
          <view class="drawer-btn confirm" @tap="handleFilterConfirm">确定</view>
        </view>
      </view>
    </wd-popup>

    <view class="operlog-list" v-if="operlogList.length > 0">
      <view v-for="item in operlogList" :key="item.id" class="operlog-item" @tap="handleView(item)">
        <view class="operlog-header">
          <view class="operlog-title">
            <wd-tag custom-class="module-tag" type="primary" variant="light">{{ item.module || '-' }}</wd-tag>
            <text class="oper-desc">{{ item.operDesc || '-' }}</text>
          </view>
          <wd-tag
              custom-class="status-tag"
              :type="item.status === 1 ? 'success' : 'danger'"
              variant="light"
          >{{ item.status === 1 ? '成功' : '失败' }}</wd-tag>
        </view>
        <view class="operlog-body">
          <view class="info-row">
            <text class="label">账号：</text>
            <text class="value">{{ item.userName || '-' }}</text>
          </view>
          <view class="info-row">
            <text class="label">操作类型：</text>
            <text class="value">{{ getDictLabel('user_oper_type', item.operType) || '-' }}</text>
          </view>
          <view class="info-row">
            <text class="label">请求方式：</text>
            <text class="value">{{ item.requestMethod || '-' }}</text>
          </view>
          <view class="info-row">
            <text class="label">IP地址：</text>
            <text class="value">{{ item.ipAddress || '-' }}</text>
          </view>
          <view class="info-row">
            <text class="label">IP归属地：</text>
            <text class="value clickable" @tap.stop="showText('IP归属地', item.location)">{{ item.location || '-' }}</text>
          </view>
          <view class="info-row">
            <text class="label">耗时：</text>
            <text class="value">{{ item.costTime || 0 }}ms</text>
          </view>
          <view class="info-row full-width">
            <text class="label">操作时间：</text>
            <text class="value">{{ formatTime(item.createTime) }}</text>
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

    <wd-empty v-else custom-class="page-empty" tip="暂无操作日志数据" />

    <wd-popup
        v-model="showDetail"
        position="bottom"
        round
        :z-index="1000"
        custom-style="height: 85vh; display: flex; flex-direction: column; overflow: hidden;"
    >
      <view class="detail-content">
        <view class="detail-header">
          <text class="detail-title">操作日志详情</text>
          <wd-icon name="close" size="40rpx" color="#909399" @click="showDetail = false" />
        </view>
        <scroll-view scroll-y class="detail-body">
          <view class="detail-section">
            <view class="section-title">基本信息</view>
            <view class="detail-grid">
              <view class="detail-row">
                <text class="row-label">日志编号</text>
                <text class="row-value">{{ detailData.id || '-' }}</text>
              </view>
              <view class="detail-row">
                <text class="row-label">操作账号</text>
                <text class="row-value">{{ detailData.userName || '-' }}</text>
              </view>
              <view class="detail-row">
                <text class="row-label">操作模块</text>
                <text class="row-value">{{ detailData.module || '-' }}</text>
              </view>
              <view class="detail-row">
                <text class="row-label">操作类型</text>
                <text class="row-value">{{ getDictLabel('user_oper_type', detailData.operType) || '-' }}</text>
              </view>
              <view class="detail-row">
                <text class="row-label">操作状态</text>
                <text class="row-value" :class="detailData.status === 1 ? 'text-success' : 'text-danger'">
                  {{ detailData.status === 1 ? '成功' : '失败' }}
                </text>
              </view>
              <view class="detail-row">
                <text class="row-label">执行耗时</text>
                <text class="row-value">{{ detailData.costTime || 0 }}ms</text>
              </view>
              <view class="detail-row full">
                <text class="row-label">操作时间</text>
                <text class="row-value">{{ formatTime(detailData.createTime) }}</text>
              </view>
            </view>
          </view>

          <view class="detail-section">
            <view class="section-title">请求信息</view>
            <view class="detail-grid">
              <view class="detail-row">
                <text class="row-label">请求方式</text>
                <text class="row-value">{{ detailData.requestMethod || '-' }}</text>
              </view>
              <view class="detail-row">
                <text class="row-label">IP地址</text>
                <text class="row-value">{{ detailData.ipAddress || '-' }}</text>
              </view>
              <view class="detail-row full">
                <text class="row-label">IP归属地</text>
                <text class="row-value">{{ detailData.location || '-' }}</text>
              </view>
              <view class="detail-row full">
                <text class="row-label">请求URL</text>
                <text class="row-value break-all">{{ detailData.requestUrl || '-' }}</text>
              </view>
              <view class="detail-row full">
                <text class="row-label">操作描述</text>
                <text class="row-value break-all">{{ detailData.operDesc || '-' }}</text>
              </view>
            </view>
          </view>

          <view class="detail-section" v-if="detailData.className || detailData.methodName">
            <view class="section-title">代码信息</view>
            <view class="detail-grid">
              <view class="detail-row" v-if="detailData.className">
                <text class="row-label">类名</text>
                <text class="row-value break-all">{{ detailData.className }}</text>
              </view>
              <view class="detail-row" v-if="detailData.methodName">
                <text class="row-label">方法名</text>
                <text class="row-value break-all">{{ detailData.methodName }}</text>
              </view>
            </view>
          </view>

          <view class="detail-section" v-if="detailData.errorMsg">
            <view class="section-title">错误信息</view>
            <view class="error-msg">{{ detailData.errorMsg }}</view>
          </view>

          <view class="detail-section" v-if="detailData.requestParams">
            <view class="section-title-row">
              <view class="section-title">请求参数</view>
              <text class="view-btn" @tap="showJsonDetail('请求参数', detailData.requestParams)">查看完整</text>
            </view>
            <view class="json-content" @tap="showJsonDetail('请求参数', detailData.requestParams)">{{ parseJson(detailData.requestParams) }}</view>
          </view>

          <view class="detail-section" v-if="detailData.responseResult">
            <view class="section-title-row">
              <view class="section-title">响应结果</view>
              <text class="view-btn" @tap="showJsonDetail('响应结果', detailData.responseResult)">查看完整</text>
            </view>
            <view class="json-content" @tap="showJsonDetail('响应结果', detailData.responseResult)">{{ parseJson(detailData.responseResult) }}</view>
          </view>
        </scroll-view>
      </view>
    </wd-popup>

    <wd-popup
        v-model="showJson"
        position="center"
        round
        :z-index="2000"
        custom-style="width: 92%; height: 70vh; overflow: hidden;"
    >
      <view class="json-modal-content">
        <view class="json-modal-header">
          <text class="json-modal-title">{{ jsonTitle }}</text>
          <wd-icon name="close" size="40rpx" color="#909399" @click="showJson = false" />
        </view>
        <scroll-view scroll-y class="json-modal-body">
          <text class="json-full">{{ jsonContent }}</text>
        </scroll-view>
        <view class="json-modal-footer">
          <wd-button custom-class="copy-btn" @click="copyJson">复制</wd-button>
          <wd-button custom-class="close-btn" @click="showJson = false">关闭</wd-button>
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
import { list } from '@/api/monitor/operlog'
import { getDictData, getDictLabel } from '@/utils/dict'
import { formatTime } from '@/utils/dateFormat'
import { useToast } from '@/uni_modules/wot-ui/components/wd-toast'
import { useDialog } from '@/uni_modules/wot-ui/components/wd-dialog'

const { proxy } = getCurrentInstance()
const toast = useToast()
const dialog = useDialog()

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  userName: undefined,
  module: undefined,
  status: undefined
})
const operTypeList = ref([])
const operlogList = ref([])
const loading = ref(false)
const hasMore = ref(true)
const total = ref(0)
const loadMoreStatus = ref('more')
const operTypeOptions = ref([])
const showDetail = ref(false)
const detailData = ref({})
const showJson = ref(false)
const jsonTitle = ref('')
const jsonContent = ref('')
const showFilter = ref(false)

const hasFilter = computed(() => !!(queryParams.module || operTypeList.value.length || queryParams.status))
const loadmoreState = computed(() => {
  if (loadMoreStatus.value === 'noMore') return 'finished'
  if (loadMoreStatus.value === 'loading') return 'loading'
  return ''
})

const initDictData = async () => {
  operTypeOptions.value = (await getDictData('user_oper_type')) || []
}

const toggleOperType = (val) => {
  const idx = operTypeList.value.indexOf(val)
  if (idx > -1) {
    operTypeList.value.splice(idx, 1)
  } else {
    operTypeList.value.push(val)
  }
}

const selectStatus = (val) => {
  queryParams.status = val || undefined
}

const handleFilterConfirm = () => {
  showFilter.value = false
  handleQuery()
}

const parseJson = (str) => {
  if (!str) return '-'
  if (typeof str === 'object') return JSON.stringify(str, null, 2)
  try {
    return JSON.stringify(JSON.parse(str), null, 2)
  } catch (e) {
    return str
  }
}

const showJsonDetail = (title, content) => {
  jsonTitle.value = title
  jsonContent.value = parseJson(content)
  showJson.value = true
}

const copyJson = () => {
  uni.setClipboardData({
    data: jsonContent.value,
    success: () => {
      toast.success('已复制到剪贴板')
    }
  })
}

const handleView = (item) => {
  detailData.value = item
  showDetail.value = true
}

const showText = (title, content) => {
  if (!content) return
  dialog.alert({
    title: title,
    msg: content,
    confirmButtonText: '关闭'
  }).catch(() => {})
}

const getList = async (type = 'more') => {
  if (loading.value) return
  loading.value = true
  loadMoreStatus.value = 'loading'
  try {
    const params = { ...queryParams }
    if (operTypeList.value.length) {
      params.operTypeList = operTypeList.value
    }
    const response = await list(params)
    if (response.code === 200) {
      const listData = response.data || []
      const totalNum = response.total || 0

      if (type === 'refresh' || queryParams.pageNum === 1) {
        operlogList.value = listData
      } else {
        operlogList.value = [...operlogList.value, ...listData]
      }
      total.value = totalNum
      hasMore.value = operlogList.value.length < totalNum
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
  operlogList.value = []
  hasMore.value = true
  loadMoreStatus.value = 'more'
  getList('refresh')
}

const clearUserName = () => {
  queryParams.userName = ''
  handleQuery()
}

const resetQuery = () => {
  Object.assign(queryParams, {
    pageNum: 1,
    pageSize: 10,
    userName: undefined,
    module: undefined,
    status: undefined
  })
  operTypeList.value = []
  showFilter.value = false
  handleQuery()
}

onLoad((options) => {
  proxy.$setPageTitle(options.pageTitle)
  initDictData()
  getList()
})

onPullDownRefresh(() => {
  queryParams.pageNum = 1
  operlogList.value = []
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
$color-main: #409eff;
$color-success: #67c23a;
$color-warning: #e6a23c;
$color-danger: #f56c6c;
$color-gray: #909399;
$color-text: #303133;
$color-text-light: #606266;
$color-border: #ebeef5;
$color-bg: #f5f5f5;
$color-card: #fff;

.operlog-container {
  background-color: $color-bg;
  min-height: 100vh;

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

    .filter-btn {
      width: 72rpx;
      height: 72rpx;
      display: flex;
      align-items: center;
      justify-content: center;
      background-color: #f5f7fa;
      border-radius: 50%;
      flex-shrink: 0;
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

      &:active {
        opacity: 0.7;
      }
    }
  }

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

          .multi-hint {
            font-size: 22rpx;
            color: #c0c4cc;
            margin-left: 8rpx;
          }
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
            border-radius: 8rpx;
            font-size: 26rpx;
            color: $color-text-light;
            transition: all 0.2s;

            &.active {
              background-color: rgba($color-main, 0.1);
              color: $color-main;
              border: 1rpx solid $color-main;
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

          &:active {
            background-color: #e9e9eb;
          }
        }

        &.confirm {
          background-color: $color-main;
          color: #fff;

          &:active {
            background-color: darken($color-main, 5%);
          }
        }
      }
    }
  }

  .operlog-list {
    padding: 20rpx 24rpx 40rpx;

    .load-more-tip {
      text-align: center;
      font-size: 24rpx;
      color: $color-gray;
      padding: 24rpx 0;
    }

    .operlog-item {
      background-color: $color-card;
      margin-bottom: 24rpx;
      border-radius: 16rpx;
      box-shadow: 0 2rpx 12rpx rgba(0, 0, 0, 0.05);
      overflow: hidden;

      .operlog-header {
        display: flex;
        align-items: center;
        justify-content: space-between;
        padding: 24rpx 28rpx;
        border-bottom: 1rpx solid #f0f2f5;

        .operlog-title {
          flex: 1;
          display: flex;
          align-items: center;
          gap: 16rpx;
          overflow: hidden;

          :deep(.module-tag) {
            background-color: #ecf5ff !important;
            color: $color-main !important;
            font-size: 24rpx !important;
            line-height: 1.4 !important;
            padding: 6rpx 16rpx !important;
            border-radius: 6rpx !important;
            flex-shrink: 0;
          }

          .oper-desc {
            font-size: 30rpx;
            font-weight: 600;
            color: $color-text;
            overflow: hidden;
            text-overflow: ellipsis;
            white-space: nowrap;
          }
        }

        :deep(.status-tag) {
          font-size: 24rpx !important;
          line-height: 1.4 !important;
          padding: 8rpx 20rpx !important;
          border-radius: 6rpx !important;
          flex-shrink: 0;
          margin-left: 16rpx;

          &.is-success {
            background-color: #f0f9eb !important;
            color: $color-success !important;
          }

          &.is-danger {
            background-color: #fef0f0 !important;
            color: $color-danger !important;
          }
        }
      }

      .operlog-body {
        padding: 16rpx 28rpx;
        display: flex;
        flex-wrap: wrap;
      }

      .info-row {
        display: flex;
        align-items: center;
        width: 50%;
        line-height: 1.6;
        box-sizing: border-box;
        padding-right: 16rpx;
        margin-bottom: 6rpx;

        &:nth-child(2n) {
          padding-right: 0;
        }

        &.full-width {
          width: 100%;
          padding-right: 0;
        }

        .label {
          font-size: 24rpx;
          color: $color-gray;
          flex-shrink: 0;
          margin-right: 6rpx;
        }

        .value {
          flex: 1;
          font-size: 24rpx;
          color: $color-text;
          overflow: hidden;
          text-overflow: ellipsis;
          white-space: nowrap;

          &.text-ellipsis {
            overflow: hidden;
            text-overflow: ellipsis;
            white-space: nowrap;
          }

          &.clickable {
            color: $color-main;
            text-decoration: underline;
          }
        }
      }

      .operlog-footer {
        display: flex;
        align-items: center;
        justify-content: space-between;
        padding: 16rpx 28rpx;
        background-color: #fafafa;
        border-top: 1rpx solid #f0f2f5;

        .log-id {
          font-size: 24rpx;
          color: $color-gray;
        }

        .detail-hint {
          display: flex;
          align-items: center;
          gap: 4rpx;
          font-size: 24rpx;
          color: #c0c4cc;
        }
      }

      &:active {
        opacity: 0.85;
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
    border-radius: 16rpx;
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

.detail-content {
  display: flex;
  flex-direction: column;
  height: 85vh;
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
    padding: 24rpx 32rpx;
    box-sizing: border-box;

    .detail-section {
      margin-bottom: 28rpx;

      .section-title {
        font-size: 28rpx;
        font-weight: 600;
        color: $color-main;
        margin-bottom: 16rpx;
        padding-left: 16rpx;
        border-left: 6rpx solid $color-main;
      }

      .section-title-row {
        display: flex;
        align-items: center;
        justify-content: space-between;
        margin-bottom: 16rpx;

        .section-title {
          margin-bottom: 0;
        }

        .view-btn {
          font-size: 24rpx;
          color: $color-main;
          padding: 6rpx 16rpx;
          border: 1rpx solid $color-main;
          border-radius: 6rpx;
        }
      }

      .detail-grid {
        display: flex;
        flex-wrap: wrap;
      }

      .detail-row {
        display: flex;
        padding: 10rpx 0;
        border-bottom: 1rpx solid #f5f5f5;
        width: 50%;
        box-sizing: border-box;
        padding-right: 20rpx;

        &:nth-child(2n) {
          padding-right: 0;
        }

        &.full {
          width: 100%;
          padding-right: 0;
        }

        &.full + .detail-row:not(.full) {
          width: 50%;
        }

        .row-label {
          min-width: 130rpx;
          font-size: 26rpx;
          color: $color-gray;
          flex-shrink: 0;
        }

        .row-value {
          flex: 1;
          font-size: 26rpx;
          color: $color-text;
          word-break: break-all;

          &.break-all {
            word-break: break-all;
          }

          &.text-success {
            color: $color-success;
          }

          &.text-danger {
            color: $color-danger;
          }
        }
      }

      .error-msg {
        background-color: #fef0f0;
        border-radius: 8rpx;
        padding: 20rpx;
        font-size: 26rpx;
        color: $color-danger;
        word-break: break-all;
      }

      .json-content {
        background-color: #f5f7fa;
        border-radius: 8rpx;
        padding: 20rpx;
        font-size: 24rpx;
        color: $color-text-light;
        word-break: break-all;
        font-family: monospace;
        white-space: pre-wrap;
        max-height: 400rpx;
        overflow: hidden;

        &:active {
          opacity: 0.8;
        }
      }
    }
  }
}

.json-modal-content {
  width: 100%;
  height: 100%;
  background-color: $color-card;
  display: flex;
  flex-direction: column;
  overflow: hidden;

  .json-modal-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 28rpx 32rpx;
    border-bottom: 1rpx solid $color-border;
    flex-shrink: 0;

    .json-modal-title {
      font-size: 30rpx;
      font-weight: 600;
      color: $color-text;
    }
  }

  .json-modal-body {
    flex: 1;
    height: 0;
    padding: 24rpx 32rpx;
    background-color: #1e1e1e;

    .json-full {
      font-size: 24rpx;
      color: #d4d4d4;
      font-family: monospace;
      white-space: pre-wrap;
      word-break: break-all;
      line-height: 1.6;
    }
  }

  .json-modal-footer {
    display: flex;
    gap: 20rpx;
    padding: 24rpx 32rpx;
    border-top: 1rpx solid $color-border;
    flex-shrink: 0;

    :deep(.copy-btn),
    :deep(.close-btn) {
      flex: 1;
      height: 80rpx;
      line-height: 80rpx;
      border-radius: 8rpx;
      border: none;
      padding: 0;

      &::after {
        border: none;
      }

      .wd-button__text {
        font-size: 28rpx;
      }
    }

    :deep(.copy-btn) {
      background-color: #f0f2f5 !important;

      .wd-button__text {
        color: $color-text;
      }

      &:active {
        background-color: #e4e7ed !important;
      }
    }

    :deep(.close-btn) {
      background-color: $color-main !important;

      .wd-button__text {
        color: #fff;
      }

      &:active {
        background-color: #3a8ee6 !important;
      }
    }
  }
}
</style>
