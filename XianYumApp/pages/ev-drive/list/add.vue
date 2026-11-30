<template>
  <view class="form-container">
    <view class="form-card">
      <view class="form-group">
        <view class="form-label required">驾驶日期</view>
        <view class="picker-box" @tap="pickerVisible = true">
          <text class="picker-text" :class="{ placeholder: !formData.driveDate }">
            {{ formData.driveDate || '请选择驾驶日期' }}
          </text>
          <wd-icon name="calendar-line" size="16px" color="#c0c4cc" />
        </view>
        <wd-datetime-picker
            v-model="driveDateTs"
            v-model:visible="pickerVisible"
            type="date"
            title="选择驾驶日期"
            :max-date="maxDate"
        />
      </view>

      <!-- 行驶公里数 -->
      <view class="form-group">
        <view class="form-label required">行驶公里数</view>
        <wd-input
            v-model="formData.distanceKm"
            type="digit"
            custom-class="form-input"
            placeholder="请输入行驶公里数"
            @input="handleNumberInput('distanceKm')"
        >
          <template #suffix>
            <text class="unit-text">km</text>
          </template>
        </wd-input>
      </view>

      <!-- 消耗电量 -->
      <view class="form-group">
        <view class="form-label required">消耗电量</view>
        <wd-input
            v-model="formData.electricityConsumed"
            type="digit"
            custom-class="form-input"
            placeholder="请输入消耗电量"
            @input="handleNumberInput('electricityConsumed')"
        >
          <template #suffix>
            <text class="unit-text">kWh</text>
          </template>
        </wd-input>
      </view>

      <view class="form-group">
        <view class="form-label required">行驶事项</view>
        <wd-checkbox-group v-model="formData.matter" custom-class="matter-group">
          <wd-checkbox
              v-for="item in options"
              :key="item.value"
              :name="item.value"
              type="button"
              custom-class="matter-checkbox"
          >
            {{ item.text }}
          </wd-checkbox>
        </wd-checkbox-group>
      </view>
    </view>

    <!-- 提交按钮 -->
    <view class="form-actions">
      <wd-button custom-class="submit-btn" :loading="submitting" @click="submitForm">提 交</wd-button>
      <wd-button custom-class="cancel-btn" @click="cancel">取 消</wd-button>
    </view>

    <wd-toast />
  </view>
</template>

<script setup>
import { ref, reactive, watch } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { formatTime } from '@/utils/dateFormat'
import { saveEvDriveRecords } from '@/api/ev-drive/list'
import { getDicts } from '@/api/system/dict/data'
import { useToast } from '@/uni_modules/wot-ui/components/wd-toast'

const toast = useToast()

const options = ref([])
const maxDate = ref(Date.now())
const submitting = ref(false)
const pickerVisible = ref(false)
// wd-datetime-picker 的值为时间戳，展示用的字符串单独维护
const driveDateTs = ref(Date.now())

const formData = reactive({
  driveDate: '',
  distanceKm: '',
  electricityConsumed: '',
  matter: []
})

async function queryEvDriveMatter() {
  await getDicts('ev_drive_matter').then(response => {
    const list = response.data.map(item => ({
      value: item.dictValue,
      text: item.dictLabel
    }))
    options.value = list
    // 默认选中第一项
    if (list.length > 0) {
      formData.matter = [list[0].value]
    }
  })
}

// 处理数字输入过滤（防止输入多个小数点）
function handleNumberInput(field) {
  let value = formData[field]
  if (!value) return

  // 只保留数字和一个小数点，且小数点后最多两位
  value = value.replace(/[^0-9.]/g, '')
  value = value.replace(/\.{2,}/g, '.')
  if (value.indexOf('.') !== -1) {
    const parts = value.split('.')
    value = parts[0] + '.' + (parts[1] || '').slice(0, 2)
  }
  formData[field] = value
}

function validate() {
  if (!formData.driveDate) {
    return '请选择驾驶日期'
  }
  if (!formData.distanceKm) {
    return '请输入行驶公里数'
  }
  if (!/^(\d+)(\.\d{1,2})?$/.test(formData.distanceKm)) {
    return '公里数最多两位小数'
  }
  if (!(Number(formData.distanceKm) > 0)) {
    return '公里数必须大于0'
  }
  if (!formData.electricityConsumed) {
    return '请输入消耗电量'
  }
  if (!/^(\d+)(\.\d{1,2})?$/.test(formData.electricityConsumed)) {
    return '电量最多两位小数'
  }
  if (!(Number(formData.electricityConsumed) > 0)) {
    return '电量必须大于0'
  }
  if (!formData.matter || formData.matter.length === 0) {
    return '请至少选择一项行驶事项'
  }
  return ''
}

// 提交表单
async function submitForm() {
  if (submitting.value) return
  const error = validate()
  if (error) {
    toast.show(error)
    return
  }
  submitting.value = true
  toast.loading('提交中...')

  let success = false
  try {
    const submitData = {
      driveDate: formData.driveDate,
      distanceKm: Number(formData.distanceKm),
      electricityConsumed: Number(formData.electricityConsumed),
      matter: formData.matter
    }

    const result = await saveEvDriveRecords(submitData)

    if (result.code === 200) {
      success = true
      toast.success('新增成功')
      setTimeout(() => {
        const pages = getCurrentPages()
        const prevPage = pages[pages.length - 2]
        if (prevPage && prevPage.$vm) {
          prevPage.$vm.handleQuery()
        }
        uni.navigateBack()
      }, 1000)
    }
  } catch (e) {
    console.error('提交失败:', e)
  } finally {
    if (!success) toast.close()
    submitting.value = false
  }
}

// 取消操作
function cancel() {
  uni.navigateBack()
}

onLoad(() => {
  // 默认选中今天，最大可选到今天（含当天）
  const endOfToday = new Date()
  endOfToday.setHours(23, 59, 59, 999)
  maxDate.value = endOfToday.getTime()
  driveDateTs.value = Date.now()
  formData.driveDate = formatTime(new Date(driveDateTs.value), '{y}-{m}-{d}')
  queryEvDriveMatter()
})

watch(driveDateTs, (ts) => {
  formData.driveDate = ts ? formatTime(new Date(ts), '{y}-{m}-{d}') : ''
})
</script>

<style lang="scss" scoped>
.form-container {
  padding: 20rpx;
  background-color: #f5f5f5;
  min-height: 100vh;

  .form-card {
    background-color: #fff;
    border-radius: 16rpx;
    padding: 30rpx;
    margin-bottom: 24rpx;
    box-shadow: 0 2rpx 12rpx rgba(0, 0, 0, 0.05);

    .form-group {
      margin-bottom: 28rpx;

      &:last-child {
        margin-bottom: 0;
      }

      .form-label {
        font-size: 28rpx;
        color: #606266;
        margin-bottom: 12rpx;
        font-weight: 500;

        &.required::before {
          content: '*';
          color: #f56c6c;
          margin-right: 8rpx;
        }
      }

      .unit-text {
        margin-left: 12rpx;
        font-size: 26rpx;
        color: #606266;
      }
    }
  }

  /* 日期选择触发区 */
  .picker-box {
    display: flex;
    align-items: center;
    justify-content: space-between;
    height: 88rpx;
    padding: 0 28rpx;
    background-color: #f8f9fa;
    border-radius: 12rpx;
    box-sizing: border-box;

    .picker-text {
      font-size: 28rpx;
      color: #2c3e50;

      &.placeholder {
        color: #909399;
      }
    }

    &:active {
      opacity: 0.8;
    }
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
      color: #909399;
      font-size: 28rpx;
    }
  }

  /* 行驶事项多选 */
  :deep(.matter-group) {
    display: flex;
    flex-wrap: wrap;
    gap: 16rpx;

    .matter-checkbox {
      margin-right: 0;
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

  :deep(.submit-btn) {
    flex: 1;
    height: 88rpx;
    border: none;
    border-radius: 44rpx;
    background-color: #409eff !important;
    box-shadow: 0 8rpx 16rpx rgba(64, 158, 255, 0.2);

    &::after {
      border: none;
    }

    .wd-button__text {
      font-size: 30rpx;
      font-weight: 500;
      color: #fff;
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
      color: #606266;
    }
  }
}
</style>
