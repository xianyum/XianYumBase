<template>
  <view class="form-container">
    <view class="form-card">
      <view class="form-group">
        <view class="form-label">ApiKey</view>
        <view v-if="isEdit" class="readonly-box">
          <text class="readonly-text">{{ form.apiKey || '-' }}</text>
          <view class="copy-btn" @tap="copyApiKey">复制</view>
        </view>
        <wd-input
            v-else
            v-model="form.apiKey"
            custom-class="form-input"
            placeholder="留空则由系统自动生成"
        />
      </view>

      <view class="form-group">
        <view class="form-label required">名称</view>
        <wd-input
            v-model="form.title"
            custom-class="form-input"
            placeholder="请输入名称"
            :maxlength="64"
        />
      </view>

      <view class="form-group">
        <view class="form-label required">归属账号</view>
        <view class="select-box" :class="{ disabled: isEdit }" @tap="openUserPicker">
          <text class="select-text" :class="{ placeholder: !selectedUserLabel }">
            {{ selectedUserLabel || '请选择归属账号' }}
          </text>
          <wd-icon name="right" size="14px" color="#c0c4cc" />
        </view>
      </view>

      <view class="form-group">
        <view class="form-label">介绍</view>
        <wd-textarea
            v-model="form.intro"
            :maxlength="200"
            placeholder="请输入用途描述"
            custom-class="form-textarea"
        />
        <text class="word-count">{{ (form.intro || '').length }}/200</text>
      </view>

      <view class="form-group">
        <view class="form-label">授权范围</view>
        <view class="scope-list" v-if="scopeOptions.length > 0">
          <view
              v-for="scope in visibleScopes"
              :key="scope"
              class="scope-chip"
              :class="{ active: form.scopes.includes(scope) }"
              @tap="toggleScope(scope)"
          >{{ scope }}</view>
        </view>
        <view class="scope-toggle" v-if="hasMoreScopes" @tap="scopeExpanded = !scopeExpanded">
          <text>{{ scopeToggleText }}</text>
          <wd-icon :name="scopeExpanded ? 'up' : 'down'" size="12px" color="#409eff" />
        </view>
        <view class="scope-add">
          <wd-input
              v-model="scopeInput"
              class="flex-1"
              custom-class="form-input"
              placeholder="自定义授权范围，如 chat"
              confirm-type="done"
              @confirm="addCustomScope"
          />
          <wd-button size="medium" custom-class="add-scope-btn" @click="addCustomScope">添加</wd-button>
        </view>
      </view>

      <view class="form-group">
        <view class="form-label">到期时间</view>
        <wd-segmented
            v-model:value="form.expiresType"
            :options="expireOptions"
            custom-class="expire-segment"
            @change="handleExpiresTypeChange"
        >
          <template #label="{ option }">{{ option.label }}</template>
        </wd-segmented>
        <view v-if="form.expiresType === 'custom'" class="expire-picker">
          <view class="picker-box" @tap="expirePickerVisible = true">
            <text class="picker-text">{{ expireDisplay }}</text>
            <wd-icon name="calendar-line" size="16px" color="#c0c4cc" />
          </view>
          <wd-datetime-picker
              v-model="expireTs"
              v-model:visible="expirePickerVisible"
              type="datetime"
              title="选择到期时间"
              :min-date="minDateTs"
          />
        </view>
      </view>

      <view class="form-group">
        <view class="form-label">状态</view>
        <wd-radio-group v-model="form.isValid" type="button" direction="horizontal" custom-class="status-group">
          <wd-radio :value="true" custom-class="status-radio is-enable">
            <wd-icon name="check-circle" size="14px" custom-class="status-icon" />
            <text>生效</text>
          </wd-radio>
          <wd-radio :value="false" custom-class="status-radio is-disable">
            <wd-icon name="close-circle" size="14px" custom-class="status-icon" />
            <text>禁用</text>
          </wd-radio>
        </wd-radio-group>
      </view>
    </view>

    <view class="form-actions">
      <wd-button custom-class="submit-btn" @click="submitForm">提 交</wd-button>
      <wd-button custom-class="cancel-btn" @click="cancel">取 消</wd-button>
    </view>

    <wd-popup
        v-model="showUserPicker"
        position="bottom"
        custom-style="height: 76vh; border-radius: 24rpx 24rpx 0 0; overflow: hidden;"
    >
      <view class="picker-panel">
        <view class="picker-header">
          <text class="picker-title">选择归属账号</text>
          <wd-icon name="close" size="20px" color="#909399" @click="showUserPicker = false" />
        </view>
        <view class="user-search">
          <wd-icon name="search-line" size="16px" color="#909399" />
          <wd-input
              v-model="userKeyword"
              class="search-input"
              custom-class="search-input-inner"
              placeholder="搜索账号"
              confirm-type="search"
              @confirm="loadUsers(true)"
          />
          <wd-icon
              v-if="userKeyword"
              name="close-circle"
              size="14px"
              color="#c0c4cc"
              @click="userKeyword = ''; loadUsers(true)"
          />
        </view>
        <scroll-view scroll-y class="user-list" @scrolltolower="loadMoreUsers">
          <view
              v-for="user in userOptions"
              :key="user.id"
              class="user-item"
              @tap="selectUser(user)"
          >
            <view class="user-info">
              <text class="user-name">{{ user.username }}</text>
              <text v-if="user.nickName" class="user-nick">{{ user.nickName }}</text>
            </view>
            <wd-icon
                v-if="String(form.loginId) === String(user.id)"
                name="check"
                size="18px"
                color="#409eff"
            />
          </view>
          <view v-if="userOptions.length === 0 && !userLoading" class="user-empty">暂无匹配账号</view>
          <view v-if="userLoading" class="user-loading">加载中...</view>
        </scroll-view>
      </view>
    </wd-popup>
    <wd-toast />
  </view>
</template>

<script setup>
import { ref, reactive, computed, getCurrentInstance } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { getApiKey, addApiKey, updateApiKey, getScopeList } from '@/api/system/apiKey'
import { listUser, getUser } from '@/api/system/user'
import { formatTime } from '@/utils/dateFormat'
import { useToast } from '@/uni_modules/wot-ui/components/wd-toast'

const { proxy } = getCurrentInstance()
const toast = useToast()

const id = ref(undefined)
const isEdit = ref(false)
const form = reactive({
  apiKey: '',
  title: '',
  intro: '',
  loginId: undefined,
  scopes: [],
  expiresType: 'never',
  isValid: true
})

const expireOptions = [
  { value: 'never', label: '永不过期' },
  { value: 'custom', label: '指定时间' }
]

const scopeOptions = ref([])
const scopeInput = ref('')
const scopeExpanded = ref(false)
const selectedUserLabel = ref('')
const userOptions = ref([])
const userKeyword = ref('')
const userPageNum = ref(1)
const userHasMore = ref(true)
const userLoading = ref(false)
const showUserPicker = ref(false)
// 到期时间：wd-datetime-picker 只接受时间戳
const expireTs = ref(null)
const expirePickerVisible = ref(false)
const minDateTs = ref(Date.now())
const submitting = ref(false)

const expireDisplay = computed(() => {
  if (!expireTs.value) return '请选择日期时间'
  return formatTime(new Date(expireTs.value), '{y}-{m}-{d} {h}:{i}')
})

const visibleScopes = computed(() => {
  const selected = []
  const unselected = []
  scopeOptions.value.forEach(scope => {
    if (form.scopes.includes(scope)) {
      selected.push(scope)
    } else {
      unselected.push(scope)
    }
  })
  const orderedScopes = [...selected, ...unselected]
  return scopeExpanded.value ? orderedScopes : orderedScopes.slice(0, 6)
})

const hasMoreScopes = computed(() => scopeOptions.value.length > 6)

const scopeToggleText = computed(() => {
  if (scopeExpanded.value) {
    return '收起'
  }
  return `展开更多（+${scopeOptions.value.length - visibleScopes.value.length}）`
})

function isNeverExpires(value) {
  if (value === null || value === undefined || value === '') {
    return true
  }
  return Number(value) === -1
}

async function loadScopeOptions() {
  try {
    const response = await getScopeList()
    scopeOptions.value = response.data || []
  } catch (error) {
    scopeOptions.value = []
  }
}

async function loadDetail() {
  toast.loading('加载中...')
  try {
    const response = await getApiKey(id.value)
    const data = response.data || {}
    const neverExpires = isNeverExpires(data.expiresTime)
    Object.assign(form, {
      apiKey: data.apiKey,
      title: data.title || '',
      intro: data.intro || '',
      loginId: data.loginId ? String(data.loginId) : undefined,
      scopes: data.scopes || [],
      expiresType: neverExpires ? 'never' : 'custom',
      isValid: data.isValid !== false
    })
    mergeScopes()
    if (!neverExpires) {
      const timestamp = Number(data.expiresTime)
      if (!isNaN(timestamp)) {
        expireTs.value = timestamp
      }
    }
    if (form.loginId) {
      loadUserLabel(form.loginId)
    }
  } catch (error) {
    // 请求异常已由拦截器提示
  } finally {
    toast.close()
  }
}

function mergeScopes() {
  form.scopes.forEach(scope => {
    if (!scopeOptions.value.includes(scope)) {
      scopeOptions.value.push(scope)
    }
  })
}

async function loadUserLabel(userId) {
  try {
    const response = await getUser(userId)
    selectedUserLabel.value = formatUserLabel(response.data || {})
  } catch (error) {
    selectedUserLabel.value = String(userId)
  }
}

function formatUserLabel(user) {
  if (!user.username) return ''
  return user.nickName ? `${user.username}（${user.nickName}）` : user.username
}

function openUserPicker() {
  if (isEdit.value) return
  showUserPicker.value = true
  userKeyword.value = ''
  loadUsers(true)
}

async function loadUsers(reset = false) {
  if (reset) {
    userPageNum.value = 1
    userOptions.value = []
    userHasMore.value = true
  }
  if (userLoading.value || !userHasMore.value) return
  userLoading.value = true
  try {
    const response = await listUser({
      pageNum: userPageNum.value,
      pageSize: 20,
      username: userKeyword.value || undefined
    })
    const listData = response.data || []
    const total = response.total || 0
    userOptions.value = userPageNum.value === 1 ? listData : [...userOptions.value, ...listData]
    userHasMore.value = userOptions.value.length < total
  } catch (error) {
    userOptions.value = []
    userHasMore.value = false
  } finally {
    userLoading.value = false
  }
}

function loadMoreUsers() {
  if (userHasMore.value && !userLoading.value) {
    userPageNum.value++
    loadUsers()
  }
}

function selectUser(user) {
  form.loginId = String(user.id)
  selectedUserLabel.value = formatUserLabel(user)
  userHasMore.value = false
  showUserPicker.value = false
}

function toggleScope(scope) {
  const index = form.scopes.indexOf(scope)
  if (index > -1) {
    form.scopes.splice(index, 1)
  } else {
    form.scopes.push(scope)
  }
}

function addCustomScope() {
  const inputValue = (scopeInput.value || '').trim()
  if (!inputValue) {
    toast.show('请输入授权范围')
    return
  }
  inputValue.split(/[,，\s]+/).filter(Boolean).forEach(scope => {
    if (!scopeOptions.value.includes(scope)) {
      scopeOptions.value.push(scope)
    }
    if (!form.scopes.includes(scope)) {
      form.scopes.unshift(scope)
    }
  })
  scopeInput.value = ''
}

function handleExpiresTypeChange(e) {
  const type = e && e.value
  if (type === 'custom' && !expireTs.value) {
    // 默认今天 23:59，若已过则顺延到明天
    const today = new Date()
    today.setHours(23, 59, 0, 0)
    expireTs.value = today.getTime() > Date.now()
      ? today.getTime()
      : today.getTime() + 24 * 60 * 60 * 1000
    minDateTs.value = Date.now()
  }
}

function getExpiresTimestamp() {
  if (!expireTs.value) return null
  // 选择器只到分钟，提交时补齐到该分钟的最后一秒
  const date = new Date(expireTs.value)
  date.setSeconds(59, 999)
  return date.getTime()
}

function copyApiKey() {
  if (!form.apiKey) return
  uni.setClipboardData({
    data: form.apiKey,
    success: () => {
      toast.success('复制成功')
    }
  })
}

function validate() {
  if (!(form.title || '').trim()) {
    toast.show('请输入名称')
    return false
  }
  if (!form.loginId) {
    toast.show('请选择归属账号')
    return false
  }
  if (form.expiresType === 'custom') {
    const timestamp = getExpiresTimestamp()
    if (!timestamp) {
      toast.show('请选择到期时间')
      return false
    }
    if (timestamp <= Date.now()) {
      toast.show('到期时间必须晚于当前时间')
      return false
    }
  }
  return true
}

async function submitForm() {
  if (submitting.value) return
  if (!validate()) return
  submitting.value = true
  toast.loading('提交中...')
  let success = false
  try {
    const payload = {
      title: (form.title || '').trim(),
      intro: (form.intro || '').trim(),
      scopes: form.scopes,
      expiresTime: form.expiresType === 'never' ? -1 : getExpiresTimestamp(),
      isValid: form.isValid
    }
    let response
    if (isEdit.value) {
      payload.id = id.value
      response = await updateApiKey(payload)
    } else {
      const apiKey = (form.apiKey || '').trim()
      if (apiKey) {
        payload.apiKey = apiKey
      }
      payload.loginId = form.loginId
      response = await addApiKey(payload)
    }
    if (response.code === 200) {
      success = true
      toast.success(isEdit.value ? '修改成功' : '新增成功')
      setTimeout(() => {
        const pages = getCurrentPages()
        const prevPage = pages[pages.length - 2]
        if (prevPage && prevPage.$vm && prevPage.$vm.handleQuery) {
          prevPage.$vm.handleQuery()
        }
        uni.navigateBack()
      }, 800)
    }
  } catch (error) {
    // 请求异常已由拦截器提示
  } finally {
    if (!success) {
      toast.close()
      submitting.value = false
    }
  }
}

function cancel() {
  uni.navigateBack()
}

onLoad((options) => {
  minDateTs.value = Date.now()
  loadScopeOptions()
  if (options.id) {
    id.value = options.id
    isEdit.value = true
    proxy.$setPageTitle('修改ApiKey')
    loadDetail()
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

.form-container {
  padding: 20rpx;
  background-color: $color-bg;
  min-height: 100vh;
  box-sizing: border-box;

  .form-card {
    background-color: $color-card;
    border-radius: 16rpx;
    padding: 30rpx;
    box-shadow: 0 2rpx 12rpx rgba(0, 0, 0, 0.05);

    .form-group {
      margin-bottom: 32rpx;

      &:last-child {
        margin-bottom: 0;
      }

      .form-label {
        font-size: 28rpx;
        color: $color-text-light;
        margin-bottom: 14rpx;
        font-weight: 500;

        &.required::before {
          content: '*';
          color: $color-danger;
          margin-right: 8rpx;
        }
      }

      .readonly-box {
        display: flex;
        align-items: center;
        gap: 16rpx;
        min-height: 88rpx;
        padding: 16rpx 28rpx;
        background-color: #f8f9fa;
        border-radius: 12rpx;
        box-sizing: border-box;

        .readonly-text {
          flex: 1;
          min-width: 0;
          font-size: 26rpx;
          color: #2c3e50;
          font-family: monospace;
          word-break: break-all;
        }

        .copy-btn {
          flex-shrink: 0;
          padding: 8rpx 20rpx;
          font-size: 22rpx;
          color: $color-main;
          background-color: #ecf5ff;
          border-radius: 6rpx;

          &:active {
            opacity: 0.7;
          }
        }
      }

      .select-box {
        display: flex;
        align-items: center;
        justify-content: space-between;
        height: 88rpx;
        padding: 0 28rpx;
        background-color: #f8f9fa;
        border-radius: 12rpx;

        &.disabled {
          opacity: 0.7;
        }

        .select-text {
          flex: 1;
          font-size: 28rpx;
          color: #2c3e50;
          overflow: hidden;
          text-overflow: ellipsis;
          white-space: nowrap;

          &.placeholder {
            color: $color-gray;
          }
        }

        &:active {
          opacity: 0.8;
        }
      }

      .word-count {
        display: block;
        margin-top: 8rpx;
        text-align: right;
        font-size: 22rpx;
        color: #c0c4cc;
      }

      .scope-list {
        display: flex;
        flex-wrap: wrap;
        gap: 16rpx;
        margin-bottom: 20rpx;

        .scope-chip {
          padding: 12rpx 26rpx;
          font-size: 24rpx;
          color: $color-text-light;
          background-color: #f5f7fa;
          border-radius: 8rpx;
          border: 1rpx solid transparent;
          transition: all 0.2s;

          &.active {
            color: $color-main;
            background-color: rgba(64, 158, 255, 0.1);
            border-color: $color-main;
          }

          &:active {
            opacity: 0.7;
          }
        }
      }

      .scope-toggle {
        display: inline-flex;
        align-items: center;
        gap: 4rpx;
        margin-top: -8rpx;
        margin-bottom: 20rpx;
        font-size: 24rpx;
        color: $color-main;

        &:active {
          opacity: 0.7;
        }
      }

      .scope-add {
        display: flex;
        align-items: center;
        gap: 16rpx;

        .flex-1 {
          flex: 1;
          min-width: 0;
        }
      }

      .expire-picker {
        margin-top: 20rpx;

        .picker-box {
          display: flex;
          align-items: center;
          justify-content: space-between;
          height: 88rpx;
          padding: 0 24rpx;
          background-color: #f8f9fa;
          border-radius: 12rpx;
          box-sizing: border-box;

          .picker-text {
            font-size: 28rpx;
            color: #2c3e50;
          }

          &:active {
            opacity: 0.8;
          }
        }
      }

      :deep(.status-group) {
        display: flex;
        flex-wrap: wrap;
        gap: 20rpx;

        .status-radio {
          flex: 1;
          min-width: 0;
          height: 66rpx;
          margin: 0;
          padding: 0;
          border: 2rpx solid #e9edf5;
          border-radius: 12rpx;
          background-color: #f8f9fa;
          box-shadow: none;

          .wd-radio__label {
            display: flex;
            align-items: center;
            justify-content: center;
            width: 100%;
            height: 100%;
            padding: 0;
            font-size: 26rpx;
            color: #606266;
          }

          .wd-radio__shape {
            display: none;
          }

          /* 图标继承文字颜色，随选中态变色 */
          .status-icon {
            margin-right: 8rpx;
            vertical-align: -2rpx;
          }

          &.is-enable.is-checked {
            background-color: #f0f9eb;
            border-color: #67c23a;

            .wd-radio__label {
              color: #529b2e;
              font-weight: 500;
            }
          }

          &.is-disable.is-checked {
            background-color: #fef0f0;
            border-color: #f56c6c;

            .wd-radio__label {
              color: #f56c6c;
              font-weight: 500;
            }
          }
        }
      }
    }
  }

  .form-actions {
    display: flex;
    justify-content: center;
    gap: 32rpx;
    margin-top: 48rpx;
    padding: 0 30rpx;
    margin-bottom: 48rpx;
  }

  /* wd-input 外观 */
  :deep(.form-input) {
    height: 88rpx;
    padding: 0 28rpx;
    background-color: #f8f9fa;
    border-radius: 12rpx;
    box-sizing: border-box;

    .wd-input__inner {
      height: 100%;
      font-size: 28rpx;
      color: #2c3e50;
    }

    .wd-input__placeholder {
      color: $color-gray;
      font-size: 28rpx;
    }
  }

  /* wd-textarea 外观 */
  :deep(.form-textarea) {
    --wot-textarea-inner-min-height: 120rpx;
    padding: 14rpx 24rpx;
    background-color: #f8f9fa;
    border-radius: 12rpx;

    /* uni-app 的 textarea 自带 150px 高度，min-height 压不下去，必须显式 height */
    .wd-textarea__inner {
      height: 120rpx !important;
      min-height: 120rpx !important;
      font-size: 28rpx;
      color: #2c3e50;
      line-height: 1.5;
    }
  }

  /* wd-segmented 外观 */
  :deep(.expire-segment) {
    width: 100%;
    padding: 6rpx;
    box-sizing: border-box;
    /* 覆盖组件变量：容器底色、滑块圆角/渐变、选中文字色 */
    --wot-segmented-bg: #eef0f7;
    --wot-segmented-padding: 6rpx;
    --wot-segmented-radius: 32rpx;
    --wot-segmented-item-bg-active: linear-gradient(135deg, #667eea, #764ba2);
    --wot-segmented-item-color: #7a8499;
    --wot-segmented-item-color-active: #ffffff;
    --wot-segmented-item-font-size: 26rpx;
    --wot-segmented-item-line-height: 56rpx;
    --wot-segmented-item-padding: 0 40rpx;
    --wot-segmented-item-font-weight-active: 500;

    .wd-segmented__slider {
      box-shadow: 0 6rpx 14rpx rgba(102, 126, 234, 0.28);
    }
  }

  /* 操作按钮 */
  :deep(.submit-btn) {
    flex: 1;
    height: 88rpx;
    border: none;
    border-radius: 44rpx;
    background-color: $color-main !important;
    box-shadow: 0 8rpx 16rpx rgba(64, 158, 255, 0.2);

    &::after {
      border: none;
    }

    .wd-button__text {
      font-size: 30rpx;
      font-weight: 500;
      color: #ffffff;
    }
  }

  :deep(.cancel-btn) {
    flex: 1;
    height: 88rpx;
    border: 2rpx solid #dcdfe6;
    border-radius: 44rpx;
    background-color: #f5f7fa !important;

    &::after {
      border: none;
    }

    .wd-button__text {
      font-size: 30rpx;
      font-weight: 500;
      color: $color-text-light;
    }
  }

  :deep(.add-scope-btn) {
    flex-shrink: 0;
    height: 88rpx;
    border-radius: 12rpx;
    background-color: #ecf5ff !important;

    &::after {
      border: none;
    }

    .wd-button__text {
      font-size: 26rpx;
      color: $color-main;
    }
  }
}

/* 用户选择弹层 */
.picker-panel {
  height: 100%;
  display: flex;
  flex-direction: column;
  background-color: $color-card;
  overflow: hidden;

  .picker-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 32rpx;
    border-bottom: 1rpx solid $color-border;
    flex-shrink: 0;

    .picker-title {
      font-size: 32rpx;
      font-weight: 600;
      color: $color-text;
    }
  }

  .user-search {
    display: flex;
    align-items: center;
    gap: 12rpx;
    height: 72rpx;
    margin: 24rpx 32rpx;
    padding: 0 24rpx;
    background-color: #f5f7fa;
    border-radius: 36rpx;
    flex-shrink: 0;

    .search-input {
      flex: 1;
      min-width: 0;
    }
  }

  :deep(.search-input-inner) {
    height: 72rpx;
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

  .user-list {
    flex: 1;
    height: 0;

    .user-item {
      display: flex;
      align-items: center;
      justify-content: space-between;
      padding: 26rpx 32rpx;
      border-bottom: 1rpx solid #f5f5f5;

      .user-info {
        flex: 1;
        min-width: 0;
        display: flex;
        align-items: baseline;
        gap: 16rpx;

        .user-name {
          font-size: 28rpx;
          color: $color-text;
          font-weight: 500;
        }

        .user-nick {
          font-size: 24rpx;
          color: $color-gray;
          overflow: hidden;
          text-overflow: ellipsis;
          white-space: nowrap;
        }
      }

      &:active {
        background-color: #fafafa;
      }
    }

    .user-empty,
    .user-loading {
      text-align: center;
      padding: 60rpx 0;
      font-size: 26rpx;
      color: $color-gray;
    }
  }
}
</style>
