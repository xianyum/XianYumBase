<template>
  <view class="edit-page">
    <view class="form-card">
      <view class="card-head">
        <view class="card-title-wrap">
          <view class="title-bar"></view>
          <text class="card-title">基本资料</text>
        </view>
        <text class="card-desc">完善资料，让你的账号更完整</text>
      </view>

      <view class="field">
        <view class="field-label">
          <text>用户昵称</text>
          <text class="required">*</text>
        </view>
        <wd-input
            v-model="user.nickName"
            :maxlength="30"
            placeholder="请输入昵称"
            :error="!!errors.nickName"
            :class="['edit-input', errors.nickName ? 'is-error' : '']"
            @input="clearError('nickName')"
        />
        <text class="field-tip" v-if="errors.nickName">{{ errors.nickName }}</text>
      </view>

      <view class="field">
        <view class="field-label">
          <text>手机号码</text>
          <text class="required">*</text>
        </view>
        <wd-input
            v-model="user.mobile"
            type="number"
            :maxlength="11"
            placeholder="请输入手机号码"
            :error="!!errors.mobile"
            :class="['edit-input', errors.mobile ? 'is-error' : '']"
            @input="clearError('mobile')"
        />
        <text class="field-tip" v-if="errors.mobile">{{ errors.mobile }}</text>
      </view>

      <view class="field">
        <view class="field-label">
          <text>邮箱</text>
          <text class="required">*</text>
        </view>
        <wd-input
            v-model="user.email"
            :maxlength="50"
            placeholder="请输入邮箱"
            :error="!!errors.email"
            :class="['edit-input', errors.email ? 'is-error' : '']"
            @input="clearError('email')"
        />
        <text class="field-tip" v-if="errors.email">{{ errors.email }}</text>
      </view>

      <view class="field">
        <view class="field-label">
          <text>性别</text>
        </view>
        <wd-radio-group
            v-model="user.sex"
            type="button"
            direction="horizontal"
            custom-class="sex-group"
        >
          <wd-radio :value="0" custom-class="sex-radio">
            <wd-icon name="user" size="14px" custom-class="sex-radio-icon" />
            <text>男</text>
          </wd-radio>
          <wd-radio :value="1" custom-class="sex-radio">
            <wd-icon name="user" size="14px" custom-class="sex-radio-icon" />
            <text>女</text>
          </wd-radio>
        </wd-radio-group>
      </view>
    </view>

    <view class="submit-wrap">
      <wd-button block custom-class="submit-btn" :loading="submitting" @click="submit">
        {{ submitting ? '保存中...' : '保存修改' }}
      </wd-button>
    </view>
    <wd-toast />
  </view>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { getUserProfile, updateUserProfile } from '@/api/system/user'
import { useToast } from '@/uni_modules/wot-ui/components/wd-toast'

const toast = useToast()

const user = reactive({
  nickName: '',
  mobile: '',
  email: '',
  sex: null
})
const errors = ref({})
const submitting = ref(false)

function getUser() {
  getUserProfile().then(response => {
    const data = response.data || {}
    Object.assign(user, data)
    // 接口可能返回字符串，统一成数字，保证和 wd-radio 的 value 匹配
    const sex = Number(data.sex)
    user.sex = data.sex === null || data.sex === undefined || data.sex === '' || isNaN(sex) ? null : sex
  })
}

function clearError(field) {
  if (errors.value[field]) {
    errors.value[field] = ''
  }
}

function validate() {
  const errs = {}
  if (!(user.nickName || '').trim()) {
    errs.nickName = '用户昵称不能为空'
  }
  const mobile = (user.mobile || '').trim()
  if (!mobile) {
    errs.mobile = '手机号码不能为空'
  } else if (!/^1[3-9]\d{9}$/.test(mobile)) {
    errs.mobile = '请输入正确的手机号码'
  }
  const email = (user.email || '').trim()
  if (!email) {
    errs.email = '邮箱地址不能为空'
  } else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
    errs.email = '请输入正确的邮箱地址'
  }
  errors.value = errs
  return Object.keys(errs).length === 0
}

function submit() {
  if (submitting.value) return
  if (!validate()) return
  const submitData = {
    nickName: (user.nickName || '').trim(),
    mobile: (user.mobile || '').trim(),
    email: (user.email || '').trim(),
    sex: user.sex
  }
  submitting.value = true
  updateUserProfile(submitData)
      .then(() => {
        toast.success('修改成功')
      })
      .catch(() => {})
      .finally(() => {
        submitting.value = false
      })
}

onLoad(() => {
  getUser()
})
</script>

<style lang="scss">
  page {
    background-color: #f4f6fb;
  }
</style>

<style lang="scss" scoped>
  .edit-page {
    min-height: 100vh;
    background: #f4f6fb;
    padding: 30rpx 30rpx 60rpx;
    box-sizing: border-box;
  }

  .form-card {
    background: #ffffff;
    border-radius: 28rpx;
    padding: 36rpx 32rpx;
    box-shadow: 0 8rpx 30rpx rgba(23, 43, 99, 0.05);

    & + .form-card {
      margin-top: 28rpx;
    }
  }

  .card-head {
    margin-bottom: 32rpx;

    .card-title-wrap {
      display: flex;
      align-items: center;
    }

    .title-bar {
      width: 8rpx;
      height: 30rpx;
      border-radius: 4rpx;
      background: linear-gradient(180deg, #667eea, #764ba2);
      margin-right: 14rpx;
    }

    .card-title {
      font-size: 34rpx;
      font-weight: 600;
      color: #1f2430;
      letter-spacing: 1rpx;
    }

    .card-desc {
      display: block;
      margin-top: 10rpx;
      padding-left: 22rpx;
      font-size: 24rpx;
      color: #9aa4b8;
    }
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
  :deep(.edit-input) {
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
  }

  :deep(.edit-input.is-error) {
    background: #fff6f6;
    border-color: #ffb3b6;
  }

  /* 性别单选：复用原胶囊样式覆盖 wd-radio 的 button 形态 */
  :deep(.sex-group) {
    display: flex;
    flex-wrap: wrap;
    gap: 20rpx;

    .sex-radio {
      margin: 0;
      min-width: 132rpx;
      height: 64rpx;
      padding: 0;
      border: 2rpx solid transparent;
      border-radius: 32rpx;
      background: #f5f7fc;
      box-shadow: none;

      .wd-radio__label {
        padding: 0 28rpx;
        line-height: 60rpx;
        font-size: 26rpx;
        color: #5b6478;
      }

      /* 隐藏按钮形态自带的角标勾选图案，避免破坏胶囊外观 */
      .wd-radio__shape {
        display: none;
      }

      &.is-checked {
        background: linear-gradient(135deg, #667eea, #764ba2);
        border-color: transparent;
        box-shadow: 0 8rpx 18rpx rgba(102, 126, 234, 0.26);

        .wd-radio__label {
          color: #ffffff;
          font-weight: 500;
        }
      }
    }

    .sex-radio-icon {
      margin-right: 8rpx;
      vertical-align: -2rpx;
    }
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
