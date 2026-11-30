<template>
  <view class="normal-login-container">
    <view class="logo-content">
      <image style="width: 100rpx;height: 100rpx;" :src="globalConfig.appInfo.logo" mode="widthFix">
      </image>
      <text class="title">若依移动端注册</text>
    </view>
    <view class="login-form-content">
      <wd-input
          v-model="registerForm.username"
          prefix-icon="user"
          custom-class="input-item"
          placeholder="请输入账号"
          :maxlength="30"
      />
      <wd-input
          v-model="registerForm.password"
          prefix-icon="lock"
          custom-class="input-item"
          placeholder="请输入密码"
          show-password
          :maxlength="20"
      />
      <wd-input
          v-model="registerForm.confirmPassword"
          prefix-icon="lock"
          custom-class="input-item"
          placeholder="请输入重复密码"
          show-password
          :maxlength="20"
      />
      <wd-input
          v-if="captchaEnabled"
          v-model="registerForm.code"
          type="number"
          prefix-icon="code"
          custom-class="input-item captcha-input"
          placeholder="请输入验证码"
          :maxlength="4"
      >
        <template #suffix>
          <view class="login-code">
            <image :src="codeUrl" @click="getCode" class="login-code-img"></image>
          </view>
        </template>
      </wd-input>
      <view class="action-btn">
        <wd-button block custom-class="register-btn" @click="handleRegister()">注册</wd-button>
      </view>
    </view>
    <view class="xieyi">
      <text @click="handleUserLogin" class="login-link">使用已有账号登录</text>
    </view>
    <wd-toast />
    <wd-dialog />
  </view>
</template>

<script setup>
  import { ref, reactive } from 'vue'
  import { register } from '@/api/login'
  import tab from '@/plugins/tab'
  import { useToast } from '@/uni_modules/wot-ui/components/wd-toast'
  import { useDialog } from '@/uni_modules/wot-ui/components/wd-dialog'

  const toast = useToast()
  const dialog = useDialog()

  const globalConfig = getApp().globalData.config
  const codeUrl = ref('')
  const captchaEnabled = ref(false)
  const registerForm = reactive({
    username: '',
    password: '',
    confirmPassword: '',
    code: '',
    uuid: ''
  })

  // 与原页面保持一致：验证码获取逻辑尚未接入
  function getCode() {}

  // 用户登录
  function handleUserLogin() {
    tab.navigateTo('/pages/login')
  }

  // 注册方法
  async function handleRegister() {
    if (registerForm.username === '') {
      toast.error('请输入您的账号')
    } else if (registerForm.password === '') {
      toast.error('请输入您的密码')
    } else if (registerForm.confirmPassword === '') {
      toast.error('请再次输入您的密码')
    } else if (registerForm.password !== registerForm.confirmPassword) {
      toast.error('两次输入的密码不一致')
    } else if (registerForm.code === '' && captchaEnabled.value) {
      toast.error('请输入验证码')
    } else {
      toast.loading('注册中，请耐心等待...')
      doRegister()
    }
  }

  // 用户注册
  async function doRegister() {
    register(registerForm).then(() => {
      toast.close()
      dialog.alert({
        title: '系统提示',
        msg: '恭喜你，您的账号 ' + registerForm.username + ' 注册成功！'
      }).then(() => {
        uni.redirectTo({ url: '/pages/login' })
      })
    }).catch(() => {
      if (captchaEnabled.value) {
        getCode()
      }
    })
  }
</script>

<style lang="scss" scoped>
  page {
    background-color: #ffffff;
  }

  .normal-login-container {
    width: 100%;

    .logo-content {
      display: flex;
      align-items: center;
      justify-content: center;
      width: 100%;
      font-size: 21px;
      text-align: center;
      padding-top: 15%;

      image {
        border-radius: 4px;
      }

      .title {
        margin-left: 10px;
      }
    }

    .login-form-content {
      text-align: center;
      margin: 20px auto;
      margin-top: 15%;
      width: 80%;

      :deep(.input-item) {
        margin: 20px auto;
        background-color: #f5f6f7;
        height: 45px;
        border-radius: 20px;
        padding: 0 0 0 10px;
        box-sizing: border-box;

        .wd-input__prefix {
          margin-right: 15px;
        }

        .wd-input__icon {
          font-size: 38rpx;
          color: #999;
        }

        .wd-input__inner {
          width: 100%;
          font-size: 14px;
          line-height: 20px;
          text-align: left;
          height: 100%;
        }

        .wd-input__placeholder {
          font-size: 14px;
        }
      }

      :deep(.captcha-input) {
        width: 60%;
        margin: 0;
      }

      .login-code {
        display: flex;
        align-items: center;

        .login-code-img {
          height: 38px;
          margin-left: 10px;
          width: 200rpx;
        }
      }

      :deep(.wd-button.register-btn) {
        margin-top: 40px;
        height: 45px;
        padding: 0;
        border: none;
        border-radius: 20px;
        background-color: #0081ff !important;
        box-shadow: none;

        &::after {
          border: none;
        }

        .wd-button__text {
          font-size: 32rpx;
          font-weight: 500;
          color: #ffffff;
        }
      }
    }

    .xieyi {
      color: #333;
      margin-top: 20px;
      text-align: center;

      .login-link {
        color: #0081ff;
      }
    }
  }

</style>
