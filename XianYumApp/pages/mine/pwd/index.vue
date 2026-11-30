<template>
  <view class="pwd-page">
    <view class="tip-card">
      <view class="tip-icon">
        <wd-icon name="lock" size="20px" color="#ffffff" />
      </view>
      <view class="tip-text">
        <text class="tip-title">保护你的账号安全</text>
        <text class="tip-desc">建议定期更换密码，并避免与其他平台重复</text>
      </view>
    </view>

    <view class="form-card">
      <view class="field">
        <view class="field-label">
          <text>旧密码</text>
          <text class="required">*</text>
        </view>
        <wd-input
            v-model="user.oldPassword"
            show-password
            :maxlength="20"
            placeholder="请输入旧密码"
            :error="!!errors.oldPassword"
            :class="['pwd-input', errors.oldPassword ? 'is-error' : '']"
            @input="clearError('oldPassword')"
        />
        <text class="field-tip" v-if="errors.oldPassword">{{ errors.oldPassword }}</text>
      </view>

      <view class="field">
        <view class="field-label">
          <text>新密码</text>
          <text class="required">*</text>
        </view>
        <wd-input
            v-model="user.newPassword"
            show-password
            :maxlength="20"
            placeholder="请输入新密码（6-20位字符）"
            :error="!!errors.newPassword"
            :class="['pwd-input', errors.newPassword ? 'is-error' : '']"
            @input="clearError('newPassword')"
        />
        <text class="field-tip" v-if="errors.newPassword">{{ errors.newPassword }}</text>
      </view>

      <view class="field">
        <view class="field-label">
          <text>确认密码</text>
          <text class="required">*</text>
        </view>
        <wd-input
            v-model="user.confirmPassword"
            show-password
            :maxlength="20"
            placeholder="请再次输入新密码"
            :error="!!errors.confirmPassword"
            :class="['pwd-input', errors.confirmPassword ? 'is-error' : '']"
            @input="clearError('confirmPassword')"
        />
        <text class="field-tip" v-if="errors.confirmPassword">{{ errors.confirmPassword }}</text>
      </view>
    </view>

    <view class="submit-wrap">
      <wd-button block custom-class="submit-btn" :loading="submitting" @click="submit">
        {{ submitting ? '提交中...' : '确认修改' }}
      </wd-button>
    </view>
    <wd-toast />
  </view>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { updateUserPwd } from '@/api/system/user'
import { useToast } from '@/uni_modules/wot-ui/components/wd-toast'

const toast = useToast()

const user = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})
const errors = ref({})
const submitting = ref(false)

function clearError(field) {
  if (errors.value[field]) {
    errors.value[field] = ''
  }
}

function validate() {
  const errs = {}
  const oldPassword = user.oldPassword || ''
  const newPassword = user.newPassword || ''
  const confirmPassword = user.confirmPassword || ''
  if (!oldPassword) {
    errs.oldPassword = '旧密码不能为空'
  }
  if (!newPassword) {
    errs.newPassword = '新密码不能为空'
  } else if (newPassword.length < 6 || newPassword.length > 20) {
    errs.newPassword = '长度在 6 到 20 个字符'
  }
  if (!confirmPassword) {
    errs.confirmPassword = '确认密码不能为空'
  } else if (newPassword !== confirmPassword) {
    errs.confirmPassword = '两次输入的密码不一致'
  }
  errors.value = errs
  return Object.keys(errs).length === 0
}

function submit() {
  if (submitting.value) return
  if (!validate()) return
  submitting.value = true
  updateUserPwd(user.oldPassword, user.newPassword)
      .then(() => {
        toast.success('修改成功')
      })
      .catch(() => {})
      .finally(() => {
        submitting.value = false
      })
}
</script>

<style lang="scss">
  page {
    background-color: #f4f6fb;
  }
</style>

<style lang="scss" scoped>
  .pwd-page {
    min-height: 100vh;
    background: #f4f6fb;
    padding: 30rpx 30rpx 60rpx;
    box-sizing: border-box;
  }

  .tip-card {
    display: flex;
    align-items: center;
    background: #ffffff;
    border-radius: 28rpx;
    padding: 30rpx 32rpx;
    margin-bottom: 28rpx;
    box-shadow: 0 8rpx 30rpx rgba(23, 43, 99, 0.05);

    .tip-icon {
      width: 72rpx;
      height: 72rpx;
      border-radius: 20rpx;
      background: linear-gradient(135deg, #4f7cff, #7c5cff);
      display: flex;
      align-items: center;
      justify-content: center;
      margin-right: 24rpx;
      flex-shrink: 0;
    }

    .tip-text {
      flex: 1;
      min-width: 0;
    }

    .tip-title {
      display: block;
      font-size: 28rpx;
      font-weight: 600;
      color: #1f2430;
      margin-bottom: 6rpx;
    }

    .tip-desc {
      display: block;
      font-size: 23rpx;
      color: #9aa4b8;
      line-height: 1.5;
    }
  }

  .form-card {
    background: #ffffff;
    border-radius: 28rpx;
    padding: 36rpx 32rpx;
    box-shadow: 0 8rpx 30rpx rgba(23, 43, 99, 0.05);
  }

  .field {
    margin-bottom: 28rpx;

    &:last-child {
      margin-bottom: 0;
    }

    .field-label {
      display: flex;
      align-items: center;
      font-size: 26rpx;
      color: #6b7488;
      margin-bottom: 14rpx;
    }

    .required {
      color: #ff5a5f;
      font-size: 24rpx;
      margin-left: 6rpx;
    }

    .field-tip {
      display: block;
      margin-top: 10rpx;
      font-size: 23rpx;
      color: #ff5a5f;
    }
  }

  /* wd-input 外观对齐原设计 */
  :deep(.pwd-input) {
    height: 92rpx;
    padding: 0 26rpx;
    background: #f5f7fc;
    border: 2rpx solid transparent;
    border-radius: 20rpx;
    box-sizing: border-box;
    transition: border-color 0.2s, background-color 0.2s;

    .wd-input__inner {
      height: 100%;
      font-size: 30rpx;
      color: #1f2430;
    }

    .wd-input__placeholder {
      color: #b6bdcb;
      font-size: 28rpx;
    }

    .wd-input__icon {
      font-size: 34rpx;
      color: #9aa4b8;
    }
  }

  :deep(.pwd-input.is-error) {
    background: #fff6f6;
    border-color: #ffb3b6;
  }

  .submit-wrap {
    margin-top: 50rpx;
  }

  :deep(.submit-btn) {
    height: 96rpx;
    border: none;
    border-radius: 48rpx;
    background: linear-gradient(135deg, #667eea, #764ba2) !important;
    box-shadow: 0 14rpx 30rpx rgba(102, 126, 234, 0.3);

    &::after {
      border: none;
    }

    &:active {
      opacity: 0.85;
    }

    .wd-button__text {
      font-size: 31rpx;
      font-weight: 600;
      color: #ffffff;
      letter-spacing: 2rpx;
    }
  }
</style>
