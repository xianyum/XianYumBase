<template>
  <view class="user-online-container" :class="{ 'select-mode': selectionMode }">
    <view class="top-bar">
      <view class="search-input-wrap">
        <wd-icon name="search-line" size="32rpx" color="#909399" />
        <wd-input
            v-model="queryParams.username"
            custom-class="search-inner"
            placeholder="搜索账号"
            confirm-type="search"
            @confirm="handleQuery"
        />
        <wd-icon
            v-if="queryParams.username"
            name="close-circle"
            size="28rpx"
            color="#c0c4cc"
            @click="clearUsername"
        />
      </view>
      <view class="filter-btn" :class="{ active: hasFilter }" @tap="showFilter = true">
        <wd-icon name="list" size="36rpx" color="#606266" />
      </view>
      <view
          v-if="checkPermi(['monitor:online:exit'])"
          class="select-btn"
          :class="{ active: selectionMode }"
          @tap="toggleSelectionMode"
      >{{ selectionMode ? '取消' : '多选' }}</view>
    </view>

    <wd-popup
        v-model="showFilter"
        position="bottom"
        round
        :z-index="2000"
        custom-style="max-height: 70vh; display: flex; flex-direction: column; overflow: hidden;"
    >
      <view class="drawer-content">
        <view class="drawer-header">
          <text class="drawer-title">筛选条件</text>
          <wd-icon name="close" size="40rpx" color="#909399" @click="showFilter = false" />
        </view>
        <scroll-view scroll-y class="drawer-body">
          <view class="filter-group">
            <view class="filter-label">登录类型</view>
            <view class="chip-list">
              <view
                  class="chip"
                  :class="{ active: !queryParams.loginType }"
                  @tap="selectLoginType(null)"
              >全部</view>
              <view
                  v-for="item in loginTypeOptions"
                  :key="item.dictValue"
                  class="chip"
                  :class="{ active: queryParams.loginType === item.dictValue }"
                  @tap="selectLoginType(item.dictValue)"
              >{{ item.dictLabel }}</view>
            </view>
          </view>
        </scroll-view>
        <view class="drawer-footer">
          <view class="drawer-btn reset" @tap="resetQuery">重置</view>
          <view class="drawer-btn confirm" @tap="handleFilterConfirm">确定</view>
        </view>
      </view>
    </wd-popup>

    <view class="user-online-list" v-if="userOnlineList.length > 0">
      <view
          v-for="(item, index) in userOnlineList"
          :key="index"
          class="user-online-item"
          :class="{ selecting: selectionMode, checked: isSelected(item) }"
          @tap="handleItemTap(item)"
          @longpress="enterSelectionMode"
      >
        <view v-if="selectionMode" class="select-check" :class="{ checked: isSelected(item) }">
          <wd-icon v-if="isSelected(item)" name="check" size="26rpx" color="#fff" />
        </view>
        <view class="user-online-info">
          <view class="info-row">
            <text class="label">登录账号：</text>
            <text class="value">
              {{ item.username }}
              <text v-if="item.loginType" class="login-type-tag">({{ getDictLabel('sys_user_login_type', item.loginType) }})</text>
            </text>
          </view>
          <view class="info-row">
            <text class="label">登录地点：</text>
            <text class="value text-ellipsis">
              {{ item.loginLocation }}({{item.ipaddr}})
            </text>
          </view>
          <view class="info-row">
            <text class="label">登录时间：</text>
            <text class="value">{{ formatTime(item.loginTime) }}</text>
          </view>
          <view class="info-row">
            <text class="label">登录系统：</text>
            <text class="value" :class="{ bold: isCurrentDevice(item) }">
              {{ item.os + (isCurrentDevice(item) ? '（本机）' : '') }}
            </text>
          </view>
          <view class="info-row">
            <text class="label">过期时间：</text>
            <text class="value">{{item.expireStr}}</text>
          </view>
        </view>
        <view class="user-online-actions" v-if="!selectionMode">
          <wd-button
              v-if="checkPermi(['monitor:online:exit'])"
              custom-class="kick-btn"
              size="mini"
              icon="arrow-right"
              @click.stop="handleDelete(item)"
          >
            <text class="kick-text">踢出</text>
          </wd-button>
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

    <wd-empty v-else custom-class="page-empty" tip="暂无数据" />

    <view class="batch-bar" v-if="selectionMode">
      <view class="batch-all" @tap="toggleSelectAll">
        <view class="select-check" :class="{ checked: allSelected }">
          <wd-icon v-if="allSelected" name="check" size="26rpx" color="#fff" />
        </view>
        <text class="batch-all-text">全选（已选 {{ selectedCount }} 项）</text>
      </view>
      <view class="batch-delete-btn" :class="{ disabled: selectedCount === 0 }" @tap="handleBatchDelete">
        批量踢出{{ selectedCount > 0 ? `(${selectedCount})` : '' }}
      </view>
    </view>

    <wd-toast />
    <wd-dialog />
  </view>
</template>

<script setup>
import { ref, reactive, computed, getCurrentInstance } from 'vue'
import { onLoad, onPullDownRefresh, onReachBottom } from '@dcloudio/uni-app'
import { useStore } from 'vuex'
import { queryUserOnlinePage, forceLogout } from '@/api/monitor/user-online'
import { checkPermi } from '@/utils/permission'
import { getDictData, getDictLabel } from '@/utils/dict'
import { formatTime } from '@/utils/dateFormat'
import { useToast } from '@/uni_modules/wot-ui/components/wd-toast'
import { useDialog } from '@/uni_modules/wot-ui/components/wd-dialog'

const { proxy } = getCurrentInstance()
const toast = useToast()
const dialog = useDialog()
const store = useStore()

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  username: undefined,
  loginType: undefined
})
const userOnlineList = ref([])
const loading = ref(false)
const hasMore = ref(true)
const total = ref(0)
const loadMoreStatus = ref('more')
const loginTypeOptions = ref([])
const showFilter = ref(false)
const selectionMode = ref(false)
const selectedTokens = ref([])

const hasFilter = computed(() => !!queryParams.loginType)
const selectedCount = computed(() => selectedTokens.value.length)
const allSelected = computed(() =>
    userOnlineList.value.length > 0 &&
    userOnlineList.value.every(item => !!item.token && selectedTokens.value.includes(item.token))
)
const loadmoreState = computed(() => {
  if (loadMoreStatus.value === 'noMore') return 'finished'
  if (loadMoreStatus.value === 'loading') return 'loading'
  return ''
})

const initDictData = async () => {
  loginTypeOptions.value = (await getDictData('sys_user_login_type')) || []
}

const selectLoginType = (val) => {
  queryParams.loginType = val || undefined
}

const handleFilterConfirm = () => {
  showFilter.value = false
  handleQuery()
}

const handleDelete = async (item) => {
  const res = await dialog.confirm({ msg: `确定踢出【${item.username}】吗？` }).catch(() => false)
  if (res) {
    const tokenLists = [item.token]
    const result = await forceLogout(tokenLists)
    if (result.code === 200) {
      toast.success('踢出成功')
      handleQuery()
    }
  }
}

const isSelected = (item) => !!item.token && selectedTokens.value.includes(item.token)

const toggleSelectionMode = () => {
  if (selectionMode.value) {
    exitSelectionMode()
  } else {
    selectionMode.value = true
  }
}

const enterSelectionMode = () => {
  if (!checkPermi(['monitor:online:exit'])) return
  selectionMode.value = true
}

const exitSelectionMode = () => {
  selectionMode.value = false
  selectedTokens.value = []
}

const handleItemTap = (item) => {
  if (!selectionMode.value) return
  const index = selectedTokens.value.indexOf(item.token)
  if (index > -1) {
    selectedTokens.value.splice(index, 1)
  } else if (item.token) {
    selectedTokens.value.push(item.token)
  }
}

const toggleSelectAll = () => {
  if (allSelected.value) {
    selectedTokens.value = []
  } else {
    selectedTokens.value = userOnlineList.value.map(item => item.token).filter(Boolean)
  }
}

const handleBatchDelete = async () => {
  if (selectedCount.value === 0) {
    toast.info('请先选择要踢出的用户')
    return
  }
  const res = await dialog.confirm({ msg: `确定踢出选中的 ${selectedCount.value} 个用户吗？` }).catch(() => false)
  if (!res) return
  try {
    const result = await forceLogout([...selectedTokens.value])
    if (result.code === 200) {
      toast.success('踢出成功')
      exitSelectionMode()
      handleQuery()
    }
  } catch (error) {
    toast.error('踢出失败')
  }
}

const isCurrentDevice = (item) => {
  if (!item?.token || !store.getters.token) return false
  return item.token === store.getters.token
}

const getList = async (type = 'more') => {
  if (loading.value) return
  loading.value = true
  try {
    const response = await queryUserOnlinePage(queryParams)
    if (response.code === 200) {
      const list = response.data
      const totalNum = response.total

      if (type === 'refresh' || queryParams.pageNum === 1) {
        userOnlineList.value = list
      } else {
        userOnlineList.value = [...userOnlineList.value, ...list]
      }
      total.value = totalNum
      hasMore.value = userOnlineList.value.length < totalNum
      loadMoreStatus.value = hasMore.value ? 'more' : 'noMore'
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
  exitSelectionMode()
  queryParams.pageNum = 1
  userOnlineList.value = []
  hasMore.value = true
  loadMoreStatus.value = 'more'
  getList('refresh')
}

const clearUsername = () => {
  queryParams.username = ''
  handleQuery()
}

const resetQuery = () => {
  Object.assign(queryParams, {
    pageNum: 1,
    pageSize: 10,
    username: undefined,
    loginType: undefined
  })
  showFilter.value = false
  handleQuery()
}

onLoad((options) => {
  proxy.$setPageTitle(options.pageTitle)
  initDictData()
  getList()
})

onPullDownRefresh(() => {
  exitSelectionMode()
  queryParams.pageNum = 1
  userOnlineList.value = []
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
$color-gray: #909399;
$color-text: #303133;
$color-text-light: #606266;
$color-border: #ebeef5;
$color-bg: #f5f5f5;
$color-card: #fff;

.login-type-tag {
  color: #909399;
  font-size: 24rpx;
  font-weight: normal;
  margin-left: 8rpx;
}

.user-online-container {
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

      /* wd-input 外观：融入搜索胶囊 */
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

    .select-btn {
      flex-shrink: 0;
      height: 72rpx;
      line-height: 72rpx;
      padding: 0 28rpx;
      border-radius: 36rpx;
      font-size: 26rpx;
      color: $color-main;
      background-color: rgba($color-main, 0.1);
      transition: all 0.2s;

      &.active {
        color: #fff;
        background-color: $color-main;
      }

      &:active {
        opacity: 0.7;
      }
    }
  }

  /* 筛选弹层内容 */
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
      max-height: 50vh;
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

  .user-online-list {
    padding: 20rpx 24rpx 40rpx;

    .load-more-tip {
      text-align: center;
      font-size: 24rpx;
      color: $color-gray;
      padding: 24rpx 0;
    }

    .user-online-item {
      position: relative;
      background-color: $color-card;
      padding: 32rpx;
      margin-bottom: 24rpx;
      border-radius: 16rpx;
      box-shadow: 0 2rpx 12rpx rgba(0, 0, 0, 0.05);
      transition: background-color 0.2s, border-color 0.2s;

      &.selecting {
        padding-left: 100rpx;

        .user-online-info {
          padding-right: 0;
        }
      }

      &.checked {
        background-color: #f7faff;
        border: 2rpx solid rgba($color-main, 0.4);
      }

      .select-check {
        position: absolute;
        left: 28rpx;
        top: 32rpx;
        width: 40rpx;
        height: 40rpx;
        border-radius: 50%;
        border: 2rpx solid #c0c4cc;
        background-color: #fff;
        display: flex;
        align-items: center;
        justify-content: center;
        box-sizing: border-box;
        transition: all 0.2s;

        &.checked {
          border-color: $color-main;
          background-color: $color-main;
        }
      }

      .user-online-info {
        padding-right: 150rpx;

        .info-row {
          display: flex;
          align-items: center;
          margin-bottom: 16rpx;
          line-height: 1.5;

          &:last-child {
            margin-bottom: 0;
          }

          .label {
            width: 140rpx;
            font-size: 28rpx;
            color: $color-gray;
            flex-shrink: 0;
          }

          .value {
            flex: 1;
            font-size: 28rpx;
            color: $color-text;
            font-weight: 500;
            word-break: break-all;

            &.text-success {
              color: $color-success;
            }

            &.text-ellipsis {
              overflow: hidden;
              text-overflow: ellipsis;
              white-space: nowrap;
            }

            &.bold {
              font-weight: 700 !important;
              color: $color-main;
            }
          }
        }
      }

      .user-online-actions {
        position: absolute;
        right: 24rpx;
        top: 32rpx;
        display: flex;
        gap: 16rpx;

        /* wd-button 还原原「踢出」胶囊按钮 */
        :deep(.kick-btn) {
          height: 52rpx !important;
          min-height: 52rpx;
          padding: 0 20rpx !important;
          margin: 0;
          display: flex;
          align-items: center;
          justify-content: center;
          gap: 6rpx;
          border-radius: 26rpx !important;
          background-color: #fef0f0 !important;
          border: none;
          box-sizing: border-box;

          &::after {
            border: none;
          }

          .wd-button__content {
            gap: 6rpx;
          }

          .wd-button__icon {
            font-size: 26rpx;
            color: #f56c6c;
            margin-right: 4rpx;
          }

          .wd-button__text {
            color: #f56c6c;
          }

          .kick-text {
            font-size: 22rpx;
            line-height: 1;
            color: #f56c6c;
            font-weight: 500;
          }
        }
      }

      &:active {
        opacity: 0.9;
      }
    }
  }

  /* wd-empty 还原原空态卡片 */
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

  /* 多选模式下为底部操作栏留出空间 */
  &.select-mode {
    .user-online-list {
      padding-bottom: calc(180rpx + env(safe-area-inset-bottom));
    }
  }

  .batch-bar {
    position: fixed;
    left: 0;
    right: 0;
    bottom: 0;
    z-index: 500;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 24rpx;
    padding: 20rpx 24rpx;
    padding-bottom: calc(20rpx + env(safe-area-inset-bottom));
    background-color: $color-card;
    box-shadow: 0 -4rpx 16rpx rgba(0, 0, 0, 0.08);

    .batch-all {
      display: flex;
      align-items: center;
      gap: 16rpx;
      flex-shrink: 0;

      .select-check {
        width: 40rpx;
        height: 40rpx;
        border-radius: 50%;
        border: 2rpx solid #c0c4cc;
        background-color: #fff;
        display: flex;
        align-items: center;
        justify-content: center;
        box-sizing: border-box;
        transition: all 0.2s;

        &.checked {
          border-color: $color-main;
          background-color: $color-main;
        }
      }

      .batch-all-text {
        font-size: 26rpx;
        color: $color-text-light;
        white-space: nowrap;
      }
    }

    .batch-delete-btn {
      flex: 1;
      height: 76rpx;
      line-height: 76rpx;
      text-align: center;
      border-radius: 38rpx;
      font-size: 28rpx;
      font-weight: 500;
      color: #fff;
      background: linear-gradient(135deg, #f78989 0%, #f56c6c 100%);
      box-shadow: 0 8rpx 18rpx rgba(245, 108, 108, 0.28);
      transition: opacity 0.2s;

      &:active {
        opacity: 0.85;
      }

      &.disabled {
        color: #c0c4cc;
        background: #f2f3f5;
        box-shadow: none;
      }
    }
  }
}
</style>
