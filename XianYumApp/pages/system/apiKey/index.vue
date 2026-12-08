<template>
  <view class="apikey-container">
    <view class="top-bar">
      <view class="search-input-wrap">
        <wd-icon name="search-line" size="32rpx" color="#909399" />
        <wd-input
            v-model="queryParams.title"
            custom-class="search-inner"
            placeholder="搜索名称"
            confirm-type="search"
            @confirm="handleQuery"
        />
        <wd-icon
            v-if="queryParams.title"
            name="close-circle"
            size="28rpx"
            color="#c0c4cc"
            @click="clearTitle"
        />
      </view>
      <view class="add-btn" v-if="checkPermi(['system:apiKey:save'])" @tap="handleAdd">
        <wd-icon name="plus" size="36rpx" color="#67c23a" />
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
            <view class="filter-label">ApiKey</view>
            <view class="filter-input-wrap">
              <wd-input
                  v-model="queryParams.apiKey"
                  custom-class="filter-inner"
                  placeholder="请输入完整 ApiKey"
              />
            </view>
          </view>
          <view class="filter-group">
            <view class="filter-label">状态</view>
            <view class="chip-list">
              <view
                  class="chip"
                  :class="{ active: queryParams.isValid === undefined }"
                  @tap="selectValid(undefined)"
              >全部</view>
              <view
                  class="chip"
                  :class="{ active: queryParams.isValid === true }"
                  @tap="selectValid(true)"
              >生效</view>
              <view
                  class="chip"
                  :class="{ active: queryParams.isValid === false }"
                  @tap="selectValid(false)"
              >禁用</view>
            </view>
          </view>
        </scroll-view>
        <view class="drawer-footer">
          <view class="drawer-btn reset" @tap="resetQuery">重置</view>
          <view class="drawer-btn confirm" @tap="handleFilterConfirm">确定</view>
        </view>
      </view>
    </wd-popup>

    <view class="apikey-list" v-if="apiKeyList.length > 0">
      <view v-for="item in apiKeyList" :key="item.id" class="apikey-item" @tap="handleView(item)">
        <view class="item-header">
          <text class="item-title">{{ item.title || '未命名' }}</text>
          <view class="header-right">
            <view class="stat-badge stat-badge-today">
              <text class="badge-label">今日</text>
              <text class="badge-value">{{ formatCount(item.todayRequestCount) }}</text>
            </view>
            <view class="stat-badge stat-badge-total">
              <text class="badge-label">总</text>
              <text class="badge-value">{{ formatCount(item.totalRequestCount) }}</text>
            </view>
            <wd-tag
                custom-class="status-tag"
                :type="item.isValid ? 'success' : 'danger'"
                variant="light"
            >{{ item.isValid ? '生效' : '禁用' }}</wd-tag>
            <view
                v-if="checkPermi(['system:apiKey:update']) || checkPermi(['system:apiKey:delete'])"
                class="more-btn"
                @tap.stop="openActionMenu(item)"
            >
              <wd-icon name="more-vertical" size="36rpx" color="#909399" />
            </view>
            <wd-icon v-else name="right" size="28rpx" color="#c0c4cc" />
          </view>
        </view>

        <view class="intro" v-if="item.intro">{{ item.intro }}</view>

        <view class="meta-list">
          <view class="meta-row">
            <text class="label">归属账号</text>
            <text class="value">{{ getUserLabel(item) }}</text>
          </view>
          <view class="meta-row">
            <text class="label">授权范围</text>
            <view class="value scope-wrap">
              <wd-tag
                  v-for="scope in getVisibleScopes(item.scopes)"
                  :key="scope"
                  custom-class="scope-tag"
                  type="primary"
                  variant="light"
                  size="small"
              >{{ scope }}</wd-tag>
              <wd-tag
                  v-if="getMoreScopeCount(item.scopes) > 0"
                  custom-class="scope-more"
                  size="small"
              >+{{ getMoreScopeCount(item.scopes) }}</wd-tag>
              <text v-if="!item.scopes || item.scopes.length === 0">-</text>
            </view>
          </view>
          <view class="meta-row">
            <text class="label">到期时间</text>
            <text class="value">{{ isNeverExpires(item.expiresTime) ? '永不过期' : formatTime(item.expiresTime) }}</text>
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

    <wd-empty v-else custom-class="page-empty" tip="暂无 ApiKey 数据" />

    <wd-popup
        v-model="showDetail"
        position="bottom"
        round
        :z-index="1000"
        :safe-area-inset-bottom="true"
        custom-style="max-height: 65vh; display: flex; flex-direction: column; overflow: hidden;"
    >
      <view class="detail-content">
        <view class="detail-header">
          <text class="detail-title">ApiKey详情</text>
          <wd-icon name="close" size="40rpx" color="#909399" @click="showDetail = false" />
        </view>
        <scroll-view scroll-y class="detail-body">
          <view class="detail-row">
            <text class="row-label">名称</text>
            <text class="row-value">{{ detailData.title || '-' }}</text>
          </view>
          <view class="detail-row">
            <text class="row-label">ApiKey</text>
            <view class="key-block">
              <text class="key-text">{{ detailKeyRevealed ? (detailData.apiKey || '-') : maskApiKey(detailData.apiKey) }}</text>
              <view class="key-actions">
                <view class="key-btn" @tap="detailKeyRevealed = !detailKeyRevealed">
                  <wd-icon
                      :name="detailKeyRevealed ? 'eye' : 'eye-invisible'"
                      size="30rpx"
                      color="#606266"
                  />
                </view>
                <view class="key-btn primary" @tap="handleCopy(detailData)">
                  <wd-icon name="copy" size="30rpx" color="#409eff" />
                </view>
              </view>
            </view>
          </view>
          <view class="detail-row">
            <text class="row-label">归属账号</text>
            <text class="row-value">{{ getUserLabel(detailData) }}</text>
          </view>
          <view class="detail-row">
            <text class="row-label">授权范围</text>
            <view class="row-value scope-wrap">
              <wd-tag
                  v-for="scope in detailData.scopes"
                  :key="scope"
                  custom-class="scope-tag"
                  type="primary"
                  variant="light"
                  size="small"
              >{{ scope }}</wd-tag>
              <text v-if="!detailData.scopes || detailData.scopes.length === 0">-</text>
            </view>
          </view>
          <view class="detail-row">
            <text class="row-label">到期时间</text>
            <text class="row-value">{{ isNeverExpires(detailData.expiresTime) ? '永不过期' : formatTime(detailData.expiresTime) }}</text>
          </view>
          <view class="detail-row">
            <text class="row-label">状态</text>
            <text class="row-value" :class="detailData.isValid ? 'text-success' : 'text-danger'">
              {{ detailData.isValid ? '生效' : '禁用' }}
            </text>
          </view>
          <view class="detail-row">
            <text class="row-label">请求量</text>
            <view class="row-value req-stats">
              <view class="req-item">
                <text class="req-label">今日</text>
                <text class="req-value">{{ formatCount(detailData.todayRequestCount) }}</text>
              </view>
              <view class="req-item">
                <text class="req-label">总</text>
                <text class="req-value">{{ formatCount(detailData.totalRequestCount) }}</text>
              </view>
            </view>
          </view>
          <view class="detail-row">
            <text class="row-label">创建时间</text>
            <text class="row-value">{{ formatTime(detailData.createTime) || '-' }}</text>
          </view>
          <view class="detail-row" v-if="detailData.intro">
            <text class="row-label">介绍</text>
            <text class="row-value">{{ detailData.intro }}</text>
          </view>
        </scroll-view>
      </view>
    </wd-popup>

    <wd-action-sheet v-model="showActionMenu" :z-index="2500" custom-class="apikey-action-sheet">
      <view class="action-header">
        <text class="action-title">{{ actionData.title || '未命名' }}</text>
      </view>
      <view
          v-if="checkPermi(['system:apiKey:update'])"
          class="action-item"
          @tap="handleEditFromMenu"
      >修改</view>
      <view
          v-if="checkPermi(['system:apiKey:delete'])"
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
import { onLoad, onPullDownRefresh, onReachBottom } from '@dcloudio/uni-app'
import tab from '@/plugins/tab'
import { listApiKey, getApiKey, delApiKey } from '@/api/system/apiKey'
import { listUser } from '@/api/system/user'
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
  title: undefined,
  apiKey: undefined,
  isValid: undefined
})
const apiKeyList = ref([])
const userMap = ref({})
const showDetail = ref(false)
const detailData = ref({})
const detailKeyRevealed = ref(false)
const showActionMenu = ref(false)
const actionData = ref({})
const loading = ref(false)
const hasMore = ref(true)
const total = ref(0)
const loadMoreStatus = ref('more')
const showFilter = ref(false)

const hasFilter = computed(() => !!(queryParams.apiKey || queryParams.isValid !== undefined))
const loadmoreState = computed(() => {
  if (loadMoreStatus.value === 'noMore') return 'finished'
  if (loadMoreStatus.value === 'loading') return 'loading'
  return ''
})

const isNeverExpires = (value) => {
  if (value === null || value === undefined || value === '') {
    return true
  }
  return Number(value) === -1
}

const getUserLabel = (item) => {
  return userMap.value[String(item.loginId)] || item.loginId || '-'
}

const abbrNumber = (num) => num.toFixed(1).replace(/\.0$/, '')

const formatCount = (value) => {
  if (value === null || value === undefined || value === '') {
    return '-'
  }
  const num = Number(value)
  if (!isFinite(num) || num <= 0) {
    return '-'
  }
  if (num >= 10000) {
    return abbrNumber(num / 10000) + 'w'
  }
  if (num >= 1000) {
    return abbrNumber(num / 1000) + 'k'
  }
  return String(num)
}

const getUserMap = async () => {
  try {
    const response = await listUser({ pageNum: 1, pageSize: 10000 })
    const users = response.data || []
    const map = {}
    users.forEach(item => {
      map[String(item.id)] = item.username
    })
    userMap.value = map
  } catch (error) {
    // 无用户查询权限时仅展示 loginId
  }
}

const selectValid = (val) => {
  queryParams.isValid = val
}

const handleFilterConfirm = () => {
  showFilter.value = false
  handleQuery()
}

const maskApiKey = (apiKey) => (apiKey ? '************' : '-')

const getVisibleScopes = (scopes) => {
  if (!scopes || scopes.length === 0) return []
  return scopes.slice(0, 3)
}

const getMoreScopeCount = (scopes) => (scopes && scopes.length > 3 ? scopes.length - 3 : 0)

const handleView = (item) => {
  detailData.value = item
  detailKeyRevealed.value = false
  showDetail.value = true
  loadDetail(item.id)
}

const loadDetail = async (id) => {
  try {
    const response = await getApiKey(id)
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

const handleEditFromMenu = () => {
  const item = actionData.value
  showActionMenu.value = false
  handleEdit(item)
}

const handleDeleteFromMenu = () => {
  const item = actionData.value
  showActionMenu.value = false
  handleDelete(item)
}

const handleCopy = (item) => {
  if (!item.apiKey) return
  // #ifdef H5
  // H5端自行写入剪贴板，避免 uni.setClipboardData 的默认提示与自定义提示重复
  const showCopied = () => toast.success({ msg: '复制成功', zIndex: 3000 })
  const fallbackCopy = () => {
    const textarea = document.createElement('textarea')
    textarea.value = item.apiKey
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
    navigator.clipboard.writeText(item.apiKey).then(showCopied).catch(fallbackCopy)
  } else {
    fallbackCopy()
  }
  // #endif
  // #ifndef H5
  uni.setClipboardData({ data: item.apiKey })
  // #endif
}

const handleAdd = () => {
  tab.navigateTo('/pages/system/apiKey/edit')
}

const handleEdit = (item) => {
  tab.navigateTo('/pages/system/apiKey/edit?id=' + item.id)
}

const handleDelete = (item) => {
  dialog.confirm({ msg: `确定要删除【${item.title || item.apiKey}】吗？` }).then(async () => {
    toast.loading('删除中...')
    let success = false
    try {
      const response = await delApiKey([item.id])
      if (response.code === 200) {
        success = true
        toast.success('删除成功')
        handleQuery()
      }
    } catch (error) {
      // 请求异常已由拦截器提示
    } finally {
      if (!success) toast.close()
    }
  }).catch(() => {})
}

const getList = async (type = 'more') => {
  if (loading.value) return
  loading.value = true
  loadMoreStatus.value = 'loading'
  try {
    const response = await listApiKey(queryParams)
    if (response.code === 200) {
      const listData = response.data || []
      const totalNum = response.total || 0

      if (type === 'refresh' || queryParams.pageNum === 1) {
        apiKeyList.value = listData
      } else {
        apiKeyList.value = [...apiKeyList.value, ...listData]
      }
      total.value = totalNum
      hasMore.value = apiKeyList.value.length < totalNum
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
  apiKeyList.value = []
  hasMore.value = true
  loadMoreStatus.value = 'more'
  getList('refresh')
}

const clearTitle = () => {
  queryParams.title = ''
  handleQuery()
}

const resetQuery = () => {
  Object.assign(queryParams, {
    pageNum: 1,
    pageSize: 10,
    title: undefined,
    apiKey: undefined,
    isValid: undefined
  })
  showFilter.value = false
  handleQuery()
}

onLoad((options) => {
  proxy.$setPageTitle(options.pageTitle)
  getUserMap()
  getList()
})

onPullDownRefresh(() => {
  queryParams.pageNum = 1
  apiKeyList.value = []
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
$color-danger: #f56c6c;
$color-gray: #909399;
$color-text: #303133;
$color-text-light: #606266;
$color-border: #ebeef5;
$color-bg: #f5f5f5;
$color-card: #fff;

.apikey-container {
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

    .add-btn {
      width: 72rpx;
      height: 72rpx;
      display: flex;
      align-items: center;
      justify-content: center;
      background-color: rgba($color-success, 0.1);
      border-radius: 50%;
      flex-shrink: 0;

      &:active {
        opacity: 0.7;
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

  .apikey-list {
    padding: 20rpx 24rpx 40rpx;

    .load-more-tip {
      text-align: center;
      font-size: 24rpx;
      color: $color-gray;
      padding: 24rpx 0;
    }

    .apikey-item {
      background-color: $color-card;
      margin-bottom: 24rpx;
      border-radius: 16rpx;
      box-shadow: 0 2rpx 12rpx rgba(0, 0, 0, 0.05);
      overflow: hidden;

      .item-header {
        display: flex;
        align-items: center;
        justify-content: space-between;
        padding: 24rpx 28rpx;
        border-bottom: 1rpx solid #f0f2f5;

        .item-title {
          flex: 1;
          font-size: 30rpx;
          font-weight: 600;
          color: $color-text;
          overflow: hidden;
          text-overflow: ellipsis;
          white-space: nowrap;
          margin-right: 16rpx;
        }

        .header-right {
          display: flex;
          align-items: center;
          gap: 12rpx;
          flex-shrink: 0;

          .stat-badge {
            display: flex;
            align-items: center;
            gap: 4rpx;
            padding: 6rpx 14rpx;
            border-radius: 999rpx;
            font-size: 22rpx;
            line-height: 1;
            flex-shrink: 0;
            white-space: nowrap;

            .badge-label {
              font-size: 20rpx;
              opacity: 0.8;
              flex-shrink: 0;
            }

            .badge-value {
              font-size: 22rpx;
              font-weight: 600;
            }

            &.stat-badge-today {
              color: $color-main;
              background-color: #ecf5ff;
            }

            &.stat-badge-total {
              color: $color-gray;
              background-color: #f4f4f5;
            }
          }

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

        :deep(.status-tag) {
          font-size: 24rpx !important;
          line-height: 1.4 !important;
          padding: 8rpx 20rpx !important;
          border-radius: 6rpx !important;
          flex-shrink: 0;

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

      .intro {
        margin: 16rpx 28rpx 0;
        font-size: 26rpx;
        color: $color-gray;
        line-height: 1.5;
        word-break: break-all;
      }

      .meta-list {
        padding: 16rpx 28rpx 20rpx;

        .meta-row {
          display: flex;
          align-items: flex-start;
          padding: 6rpx 0;
          line-height: 1.6;

          .label {
            width: 130rpx;
            font-size: 24rpx;
            color: $color-gray;
            flex-shrink: 0;
          }

          .value {
            flex: 1;
            font-size: 24rpx;
            color: $color-text;
            word-break: break-all;
          }

          .scope-wrap {
            display: flex;
            flex-wrap: wrap;
            gap: 10rpx;

            :deep(.scope-tag) {
              font-size: 22rpx !important;
              line-height: 1.4 !important;
              color: $color-main !important;
              background-color: #ecf5ff !important;
              padding: 4rpx 14rpx !important;
              border-radius: 6rpx !important;
            }

            :deep(.scope-more) {
              font-size: 22rpx !important;
              line-height: 1.4 !important;
              color: $color-gray !important;
              background-color: #f5f7fa !important;
              padding: 4rpx 14rpx !important;
              border-radius: 6rpx !important;
            }
          }
        }
      }

      &:active {
        opacity: 0.95;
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
  max-height: 65vh;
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
    max-height: calc(65vh - 120rpx);
    padding: 8rpx 32rpx 32rpx;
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
      width: 140rpx;
      font-size: 26rpx;
      color: $color-gray;
      flex-shrink: 0;
    }

    .row-value {
      flex: 1;
      font-size: 26rpx;
      color: $color-text;
      word-break: break-all;

      &.text-success {
        color: $color-success;
      }

      &.text-danger {
        color: $color-danger;
      }
    }

    .key-block {
      flex: 1;
      min-width: 0;
      display: flex;
      align-items: center;
      gap: 12rpx;

      .key-text {
        flex: 1;
        min-width: 0;
        padding: 16rpx 20rpx;
        font-size: 24rpx;
        color: $color-text-light;
        font-family: monospace;
        background-color: #f5f7fa;
        border-radius: 10rpx;
        word-break: break-all;
        line-height: 1.5;
      }

      .key-actions {
        display: flex;
        align-items: center;
        gap: 12rpx;
        flex-shrink: 0;

        .key-btn {
          width: 56rpx;
          height: 56rpx;
          display: flex;
          align-items: center;
          justify-content: center;
          background-color: #f5f7fa;
          border-radius: 10rpx;

          &.primary {
            background-color: #ecf5ff;
          }

          &:active {
            opacity: 0.7;
          }
        }
      }
    }

    .req-stats {
      display: flex;
      align-items: center;
      gap: 40rpx;

      .req-item {
        display: flex;
        align-items: baseline;
        gap: 8rpx;

        .req-label {
          font-size: 24rpx;
          color: $color-gray;
        }

        .req-value {
          font-size: 26rpx;
          font-weight: 600;
          color: $color-text;
        }
      }
    }

    .scope-wrap {
      display: flex;
      flex-wrap: wrap;
      gap: 10rpx;

      :deep(.scope-tag) {
        font-size: 22rpx !important;
        line-height: 1.4 !important;
        color: $color-main !important;
        background-color: #ecf5ff !important;
        padding: 4rpx 14rpx !important;
        border-radius: 6rpx !important;
      }
    }
  }
}

/* wd-action-sheet 内还原原动作菜单 */
:deep(.apikey-action-sheet) {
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
