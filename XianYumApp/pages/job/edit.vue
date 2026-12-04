<template>
  <view class="form-container">
    <view class="form-card">
      <view class="card-title">基本信息</view>

      <view class="form-group">
        <view class="form-label required">任务名称</view>
        <wd-input
            v-model="form.jobName"
            custom-class="form-input"
            placeholder="请输入任务名称"
            :maxlength="100"
        />
      </view>

      <view class="form-group">
        <view class="form-label required">JobHandler</view>
        <wd-input
            v-model="form.jobHandler"
            custom-class="form-input"
            placeholder="请输入 JobHandler（spring bean 名称）"
            :maxlength="100"
        />
        <text class="field-hint">需实现 IJobHandler 并重写 execute 方法</text>
      </view>

      <view class="form-group">
        <view class="form-label required">cron 表达式</view>
        <view class="cron-row">
          <wd-input
              v-model="form.cronExpression"
              custom-class="form-input"
              placeholder="请输入 cron 执行表达式"
              :maxlength="100"
          />
          <view class="cron-btn" @tap="showCronPicker = true">生成表达式</view>
        </view>
      </view>
    </view>

    <view class="form-card">
      <view class="card-title">执行配置</view>

      <view class="form-group">
        <view class="form-label">执行策略</view>
        <wd-segmented
            v-model:value="form.misfirePolicy"
            :options="misfireOptions"
            custom-class="form-segment compact-segment"
        >
          <template #label="{ option }">{{ option.label }}</template>
        </wd-segmented>
      </view>

      <view class="form-group">
        <view class="form-label">是否并发</view>
        <wd-segmented
            v-model:value="form.concurrent"
            :options="concurrentOptions"
            custom-class="form-segment"
        >
          <template #label="{ option }">{{ option.label }}</template>
        </wd-segmented>
      </view>

      <view class="form-group">
        <view class="form-label">任务状态</view>
        <wd-segmented
            v-model:value="form.status"
            :options="statusOptions"
            custom-class="form-segment"
        >
          <template #label="{ option }">{{ option.label }}</template>
        </wd-segmented>
      </view>
    </view>

    <view class="form-card">
      <view class="card-title">通知与备注</view>

      <view class="form-group">
        <view class="form-label">告警通知</view>
        <view class="select-box" @tap="showMessagePicker = true">
          <text class="select-text" :class="{ placeholder: !messageLabel }">
            {{ messageLabel || '请选择消息类型通知' }}
          </text>
          <wd-icon name="right" size="14px" color="#c0c4cc" />
        </view>
      </view>

      <view class="form-group">
        <view class="form-label">任务参数</view>
        <wd-textarea
            v-model="form.jobParams"
            :maxlength="500"
            placeholder='JSON 格式，如 {"batchSize": "500"}'
            custom-class="form-textarea"
        />
        <text class="field-hint">value 为字符串，可在 execute 中通过 jobMapParams 使用</text>
      </view>

      <view class="form-group">
        <view class="form-label">任务备注</view>
        <wd-textarea
            v-model="form.remark"
            :maxlength="200"
            placeholder="请输入任务备注"
            custom-class="form-textarea"
        />
      </view>
    </view>

    <view class="bottom-bar">
      <wd-button custom-class="cancel-btn" @click="cancel">取 消</wd-button>
      <wd-button custom-class="save-btn" :loading="submitting" @click="submitForm">保 存</wd-button>
    </view>

    <!-- 消息类型选择 -->
    <wd-popup
        v-model="showMessagePicker"
        position="bottom"
        round
        :z-index="2000"
        custom-style="height: 66vh; display: flex; flex-direction: column; overflow: hidden;"
    >
      <view class="picker-panel">
        <view class="picker-header">
          <text class="picker-title">告警通知</text>
          <wd-icon name="close" size="20px" color="#909399" @click="showMessagePicker = false" />
        </view>
        <scroll-view scroll-y class="picker-list">
          <view class="picker-item" @tap="selectMessage(undefined)">
            <text class="item-main" :class="{ selected: !form.messageCode }">不设置告警通知</text>
            <wd-icon v-if="!form.messageCode" name="check" size="18px" color="#667eea" />
          </view>
          <view
              v-for="item in messageTypeList"
              :key="item.messageCode"
              class="picker-item"
              @tap="selectMessage(item)"
          >
            <view class="item-info">
              <text class="item-main" :class="{ selected: form.messageCode === item.messageCode }">{{ item.messageCode }}</text>
              <text v-if="item.description" class="item-desc">{{ item.description }}</text>
            </view>
            <wd-icon
                v-if="form.messageCode === item.messageCode"
                name="check"
                size="18px"
                color="#667eea"
            />
          </view>
          <view v-if="messageTypeList.length === 0" class="picker-empty">暂无可选消息类型</view>
        </scroll-view>
      </view>
    </wd-popup>

    <!-- cron 常用表达式 -->
    <wd-popup
        v-model="showCronPicker"
        position="bottom"
        round
        :z-index="2000"
        custom-style="height: 70vh; display: flex; flex-direction: column; overflow: hidden;"
    >
      <view class="picker-panel">
        <view class="picker-header">
          <text class="picker-title">常用 cron 表达式</text>
          <wd-icon name="close" size="20px" color="#909399" @click="showCronPicker = false" />
        </view>
        <scroll-view scroll-y class="picker-list">
          <view
              v-for="preset in cronPresets"
              :key="preset.expression"
              class="picker-item"
              @tap="selectCron(preset)"
          >
            <view class="item-info">
              <text class="item-main" :class="{ selected: form.cronExpression === preset.expression }">{{ preset.label }}</text>
              <text class="item-desc mono">{{ preset.expression }}</text>
            </view>
            <wd-icon
                v-if="form.cronExpression === preset.expression"
                name="check"
                size="18px"
                color="#667eea"
            />
          </view>
        </scroll-view>
      </view>
    </wd-popup>

    <wd-toast />
  </view>
</template>

<script setup>
import { ref, reactive, computed, getCurrentInstance } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { getJob, addJob, updateJob } from '@/api/job/job'
import { getMessageTypeList } from '@/api/message/messageTypeConfig'
import { useToast } from '@/uni_modules/wot-ui/components/wd-toast'

const { proxy } = getCurrentInstance()
const toast = useToast()

const jobId = ref(undefined)
const isEdit = ref(false)
const submitting = ref(false)
const showMessagePicker = ref(false)
const showCronPicker = ref(false)
const messageTypeList = ref([])

const form = reactive({
  jobName: '',
  jobHandler: '',
  cronExpression: '',
  misfirePolicy: '0',
  concurrent: '1',
  status: '0',
  messageCode: '',
  jobParams: '',
  remark: ''
})

const misfireOptions = [
  { value: '0', label: '默认策略' },
  { value: '1', label: '立即执行' },
  { value: '2', label: '执行一次' },
  { value: '3', label: '放弃执行' }
]

const concurrentOptions = [
  { value: '0', label: '允许' },
  { value: '1', label: '禁止' }
]

const statusOptions = [
  { value: '0', label: '正常' },
  { value: '1', label: '暂停' }
]

const cronPresets = [
  { label: '每分钟执行', expression: '0 * * * * ?' },
  { label: '每 5 分钟执行', expression: '0 0/5 * * * ?' },
  { label: '每 30 分钟执行', expression: '0 0/30 * * * ?' },
  { label: '每小时整点执行', expression: '0 0 * * * ?' },
  { label: '每天凌晨 2 点执行', expression: '0 0 2 * * ?' },
  { label: '每天 8 点 30 分执行', expression: '0 30 8 * * ?' },
  { label: '每周一 9 点执行', expression: '0 0 9 ? * MON' },
  { label: '每月 1 号 8 点执行', expression: '0 0 8 1 * ?' }
]

const messageLabel = computed(() => {
  if (!form.messageCode) return ''
  const target = messageTypeList.value.find(item => item.messageCode === form.messageCode)
  return target && target.description ? target.description : form.messageCode
})

const loadMessageTypes = async () => {
  try {
    const response = await getMessageTypeList()
    messageTypeList.value = response.data || []
  } catch (error) {
    messageTypeList.value = []
  }
}

const loadDetail = async () => {
  toast.loading('加载中...')
  try {
    const response = await getJob(jobId.value)
    const data = response.data || {}
    Object.assign(form, {
      jobName: data.jobName || '',
      jobHandler: data.jobHandler || '',
      cronExpression: data.cronExpression || '',
      misfirePolicy: String(data.misfirePolicy ?? '0'),
      concurrent: String(data.concurrent ?? '1'),
      status: String(data.status ?? '0'),
      messageCode: data.messageCode || '',
      jobParams: data.jobParams || '',
      remark: data.remark || ''
    })
  } catch (error) {
    // 请求异常已由拦截器提示
  } finally {
    toast.close()
  }
}

const selectMessage = (item) => {
  form.messageCode = item ? item.messageCode : ''
  showMessagePicker.value = false
}

const selectCron = (preset) => {
  form.cronExpression = preset.expression
  showCronPicker.value = false
}

const validate = () => {
  if (!(form.jobName || '').trim()) {
    toast.show('请输入任务名称')
    return false
  }
  if (!(form.jobHandler || '').trim()) {
    toast.show('请输入 JobHandler')
    return false
  }
  if (!(form.cronExpression || '').trim()) {
    toast.show('请输入 cron 执行表达式')
    return false
  }
  const params = (form.jobParams || '').trim()
  if (params) {
    try {
      JSON.parse(params)
    } catch (e) {
      toast.show('任务参数必须为合法 JSON')
      return false
    }
  }
  return true
}

const submitForm = async () => {
  if (submitting.value) return
  if (!validate()) return
  submitting.value = true
  toast.loading('提交中...')
  let success = false
  try {
    const payload = {
      jobName: form.jobName.trim(),
      jobHandler: form.jobHandler.trim(),
      cronExpression: form.cronExpression.trim(),
      misfirePolicy: form.misfirePolicy,
      concurrent: form.concurrent,
      status: form.status,
      messageCode: form.messageCode || '',
      jobParams: (form.jobParams || '').trim(),
      remark: (form.remark || '').trim()
    }
    let response
    if (isEdit.value) {
      payload.jobId = jobId.value
      response = await updateJob(payload)
    } else {
      response = await addJob(payload)
    }
    if (response.code === 200) {
      success = true
      toast.success(isEdit.value ? '修改成功' : '新增成功')
      setTimeout(() => {
        uni.$emit('refreshJobList')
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

const cancel = () => {
  uni.navigateBack()
}

onLoad((options) => {
  loadMessageTypes()
  if (options.jobId) {
    jobId.value = options.jobId
    isEdit.value = true
    proxy.$setPageTitle('修改定时任务')
    loadDetail()
  } else {
    proxy.$setPageTitle('新增定时任务')
  }
})
</script>

<style lang="scss" scoped>
$color-main: #667eea;
$color-danger: #f56c6c;
$color-gray: #909399;
$color-text: #303133;
$color-text-light: #606266;
$color-border: #ebeef5;
$color-bg: #f5f5f5;
$color-card: #fff;

.form-container {
  padding: 20rpx 20rpx 180rpx;
  background-color: $color-bg;
  min-height: 100vh;
  box-sizing: border-box;

  .form-card {
    background-color: $color-card;
    border-radius: 20rpx;
    padding: 24rpx 28rpx 28rpx;
    box-shadow: 0 2rpx 12rpx rgba(0, 0, 0, 0.05);
    margin-bottom: 20rpx;

    .card-title {
      display: flex;
      align-items: center;
      gap: 12rpx;
      font-size: 28rpx;
      font-weight: 600;
      color: $color-text;
      padding-bottom: 12rpx;
      border-bottom: 1rpx solid #f5f6f8;
      margin-bottom: 22rpx;

      &::before {
        content: '';
        width: 6rpx;
        height: 26rpx;
        border-radius: 4rpx;
        background: linear-gradient(180deg, #667eea, #764ba2);
      }
    }

    .form-group {
      margin-bottom: 28rpx;

      &:last-child {
        margin-bottom: 0;
      }

      .form-label {
        font-size: 26rpx;
        color: $color-text-light;
        margin-bottom: 14rpx;

        &.required::before {
          content: '*';
          color: $color-danger;
          margin-right: 8rpx;
        }
      }

      .field-hint {
        display: block;
        margin-top: 10rpx;
        font-size: 22rpx;
        color: #a8afbd;
        line-height: 1.5;
      }

      .cron-row {
        display: flex;
        align-items: center;
        gap: 16rpx;

        :deep(.form-input) {
          flex: 1;
          min-width: 0;
        }

        .cron-btn {
          flex-shrink: 0;
          height: 76rpx;
          line-height: 76rpx;
          padding: 0 20rpx;
          font-size: 24rpx;
          color: $color-main;
          background-color: rgba($color-main, 0.1);
          border-radius: 12rpx;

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

        .select-text {
          flex: 1;
          min-width: 0;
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
    }
  }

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

  :deep(.form-textarea) {
    --wot-textarea-inner-min-height: 140rpx;
    padding: 14rpx 24rpx;
    background-color: #f8f9fa;
    border-radius: 12rpx;

    .wd-textarea__inner {
      height: 140rpx !important;
      min-height: 140rpx !important;
      font-size: 26rpx;
      color: #2c3e50;
      line-height: 1.5;
    }
  }

  :deep(.form-segment) {
    width: 100%;
    padding: 6rpx;
    box-sizing: border-box;
    --wot-segmented-bg: #eef0f7;
    --wot-segmented-padding: 6rpx;
    --wot-segmented-radius: 32rpx;
    --wot-segmented-item-bg-active: linear-gradient(135deg, #667eea, #764ba2);
    --wot-segmented-item-color: #7a8499;
    --wot-segmented-item-color-active: #ffffff;
    --wot-segmented-item-font-size: 26rpx;
    --wot-segmented-item-line-height: 56rpx;
    --wot-segmented-item-padding: 0 24rpx;
    --wot-segmented-item-font-weight-active: 500;

    .wd-segmented__slider {
      box-shadow: 0 6rpx 14rpx rgba(102, 126, 234, 0.28);
    }
  }

  :deep(.compact-segment) {
    --wot-segmented-item-font-size: 23rpx;
    --wot-segmented-item-padding: 0 8rpx;
  }

  .bottom-bar {
    position: fixed;
    left: 0;
    right: 0;
    bottom: 0;
    z-index: 100;
    display: flex;
    gap: 20rpx;
    padding: 20rpx 24rpx;
    padding-bottom: calc(20rpx + env(safe-area-inset-bottom));
    background-color: $color-card;
    border-top: 1rpx solid $color-border;
    box-shadow: 0 -2rpx 12rpx rgba(0, 0, 0, 0.04);
  }

  :deep(.save-btn) {
    flex: 1;
    height: 88rpx;
    border: none;
    border-radius: 12rpx;
    background: linear-gradient(135deg, #667eea, #764ba2) !important;
    box-shadow: 0 8rpx 16rpx rgba(102, 126, 234, 0.24);

    &::after {
      border: none;
    }

    .wd-button__text {
      font-size: 30rpx;
      font-weight: 600;
      color: #ffffff;
    }
  }

  :deep(.cancel-btn) {
    flex: 0 0 180rpx;
    height: 88rpx;
    border: none;
    border-radius: 12rpx;
    background-color: #f5f7fa !important;

    &::after {
      border: none;
    }

    .wd-button__text {
      font-size: 28rpx;
      color: $color-text-light;
    }
  }
}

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

  .picker-list {
    flex: 1;
    height: 0;

    .picker-item {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 20rpx;
      padding: 26rpx 32rpx;
      border-bottom: 1rpx solid #f5f5f5;

      .item-info {
        flex: 1;
        min-width: 0;
        display: flex;
        flex-direction: column;
        gap: 6rpx;
      }

      .item-main {
        font-size: 28rpx;
        color: $color-text;

        &.selected {
          color: $color-main;
          font-weight: 500;
        }
      }

      .item-desc {
        font-size: 24rpx;
        color: $color-gray;
        line-height: 1.5;

        &.mono {
          font-family: Consolas, "Courier New", monospace;
        }
      }

      &:active {
        background-color: #fafafa;
      }
    }

    .picker-empty {
      text-align: center;
      padding: 60rpx 0;
      font-size: 26rpx;
      color: $color-gray;
    }
  }
}
</style>
