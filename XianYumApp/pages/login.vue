<template>
  <view class="page">
    <!-- 背景光晕 -->
    <view class="aurora aurora-1"></view>
    <view class="aurora aurora-2"></view>
    <view class="aurora aurora-3"></view>

    <view class="status-bar"></view>

    <view class="content">
      <!-- 品牌标识 -->
      <view class="brand">
        <view class="brand-logo"></view>
        <text class="brand-name">XianYum</text>
      </view>

      <!-- 主标题 -->
      <view class="hero">
        <text class="hero-title">欢迎回来</text>
        <text class="hero-subtitle">很高兴再次见到你</text>
      </view>

      <!-- 登录方式切换 -->
      <view class="segmented">
        <view
            class="segmented-item"
            :class="{ 'is-active': loginType === 'password' }"
            @tap="switchLoginType('password')"
        >
          密码登录
        </view>
        <view
            class="segmented-item"
            :class="{ 'is-active': loginType === 'email' }"
            @tap="switchLoginType('email')"
        >
          邮箱登录
        </view>
      </view>

      <!-- 表单卡片 -->
      <view class="card">
        <!-- 密码登录 -->
        <view v-if="loginType === 'password'" class="fields">
          <wd-input
              v-model="passwordForm.username"
              prefix-icon="user"
              placeholder="账号 / 手机号 / 邮箱"
              :class="['login-field', focusKey === 'username' ? 'is-focus' : '']"
              @focus="focusKey = 'username'"
              @blur="focusKey = ''"
          />
          <wd-input
              v-model="passwordForm.password"
              prefix-icon="lock"
              placeholder="请输入密码"
              show-password
              confirm-type="done"
              :class="['login-field', focusKey === 'password' ? 'is-focus' : '']"
              @focus="focusKey = 'password'"
              @blur="focusKey = ''"
          />
        </view>

        <!-- 手机验证码登录 -->
        <view v-if="loginType === 'phone'" class="fields">
          <wd-input
              v-model="phoneForm.phone"
              type="number"
              prefix-icon="phone"
              placeholder="请输入手机号"
              :maxlength="11"
              :class="['login-field', focusKey === 'phone' ? 'is-focus' : '']"
              @focus="focusKey = 'phone'"
              @blur="focusKey = ''"
          >
            <template #suffix>
              <wd-button
                  size="small"
                  variant="soft"
                  :disabled="countdown > 0"
                  custom-class="code-btn"
                  @click="sendPhoneCode"
              >
                {{ countdown > 0 ? countdown + 's' : '获取验证码' }}
              </wd-button>
            </template>
          </wd-input>
        </view>

        <!-- 邮箱验证码登录 -->
        <view v-if="loginType === 'email'" class="fields">
          <wd-input
              v-model="emailForm.username"
              prefix-icon="email"
              placeholder="请输入邮箱"
              :class="['login-field', focusKey === 'email' ? 'is-focus' : '']"
              @focus="focusKey = 'email'"
              @blur="focusKey = ''"
          />
          <wd-input
              v-model="emailForm.code"
              prefix-icon="message"
              placeholder="验证码"
              :class="['login-field', focusKey === 'emailCode' ? 'is-focus' : '']"
              @focus="focusKey = 'emailCode'"
              @blur="focusKey = ''"
          >
            <template #suffix>
              <wd-button
                  size="small"
                  variant="soft"
                  :disabled="emailCountdown > 0"
                  custom-class="code-btn"
                  @click="sendEmailCode"
              >
                {{ emailCountdown > 0 ? emailCountdown + 's' : '获取验证码' }}
              </wd-button>
            </template>
          </wd-input>
        </view>
      </view>

      <!-- 操作区域 -->
      <view class="action-section">
        <wd-checkbox v-model="agree" type="circle" custom-class="agreement-check">
          <text class="agreement-text">
            我已阅读并同意
            <text class="agreement-link" @click.stop="handleUserAgreement">《用户协议》</text>
            和
            <text class="agreement-link" @click.stop="handlePrivacy">《隐私政策》</text>
          </text>
        </wd-checkbox>

        <wd-button block custom-class="login-btn" @click="handleLogin">登录</wd-button>

        <view v-if="loginType === 'password'" class="helper-row">
          <text class="aux-link" @tap="goToForgotPassword">忘记密码？</text>
        </view>
      </view>

      <!-- 第三方登录 -->
      <view class="third-party-section">
        <view class="divider">
          <view class="divider-line"></view>
          <text class="divider-text">其他登录方式</text>
          <view class="divider-line"></view>
        </view>
        <view class="third-party-icons">
          <view class="third-party-item qq" @tap="handleQqLogin">
            <wd-icon class-prefix="icon" name="QQ" size="44rpx" custom-class="qq-icon" />
          </view>
        </view>
      </view>

      <!-- 版本信息 -->
      <view class="footer">
        <text class="footer-text">{{ footerText }}</text>
      </view>
    </view>

    <verify-code
        ref="verifyCodeRef"
        :type="verifyType"
        :conf="verifyConf"
        @success="onVerifySuccess"
    ></verify-code>

    <wd-toast />
  </view>
</template>

<script setup>
import { ref, reactive, computed } from 'vue'
import { onLoad, onShow, onUnload } from '@dcloudio/uni-app'
import { useStore } from 'vuex'
import { useToast } from '@/uni_modules/wot-ui/components/wd-toast'
import { getCaptchaType as fetchCaptchaType, qqLogin, sendLoginCredentials } from '@/api/login'
import { getToken } from '@/utils/auth'
import tab from '@/plugins/tab'
import verifyCode from '@/uni_modules/tianai-mini-captcha/components/tianai-mini-captcha'

const store = useStore()
const toast = useToast()

const verifyCodeRef = ref(null)
const verifyType = ref('SLIDER')
const verifyConf = {
  // 生成验证码接口
  gen: getApp().globalData.config.baseUrl + '/captcha/genCaptcha',
  // 验证接口
  validate: getApp().globalData.config.baseUrl + '/captcha/check'
}

const loginType = ref('password')
const focusKey = ref('')
const agree = ref(true)
const appVersion = ref('')
const currentYear = new Date().getFullYear()
const countdown = ref(0)
const emailCountdown = ref(0)
let timer = null
let emailTimer = null

const passwordForm = reactive({
  username: '',
  password: '',
  verifyCode: ''
})
const phoneForm = reactive({
  phone: '',
  code: ''
})
const emailForm = reactive({
  username: '',
  code: '',
  verifyCode: '',
  loginType: 'EMAIL'
})

// 页脚版权信息：版本号按运行环境动态获取
const footerText = computed(() => {
  const version = appVersion.value ? `v${appVersion.value} · ` : ''
  return `${version}© ${currentYear} XianYum`
})

// 验证成功回调
function onVerifySuccess(code) {
  if (loginType.value === 'password') {
    loginUsernameAndPassword(code)
  } else if (loginType.value === 'phone') {
    // todo 发送验证码要花钱，以后再说
  } else if (loginType.value === 'email') {
    preLoginEmail(code)
  }
}

function preLoginEmail(code) {
  emailForm.verifyCode = code
  sendLoginCredentials(emailForm).then(res => {
    if (res.code === 200) {
      startEmailCountdown()
    }
  })
}

function loginUsernameAndPassword(code) {
  passwordForm.verifyCode = code
  store.dispatch('Login', passwordForm).then(() => {
    saveRememberedInfo('password')
    loginSuccess()
  })
}

// 登录成功后，处理函数
function loginSuccess() {
  // 设置用户信息
  store.dispatch('GetInfo').then(() => {
    tab.reLaunch('/pages/index')
  })
}

function switchLoginType(type) {
  loginType.value = type
}

// 保存账号密码到缓存
function saveRememberedInfo(type) {
  try {
    uni.removeStorageSync('loginInfo')
    if (type === 'password') {
      uni.setStorageSync('loginInfo', {
        username: passwordForm.username,
        password: passwordForm.password
      })
    } else if (type === 'email') {
      uni.setStorageSync('loginInfo', {
        email: emailForm.username
      })
    }
  } catch (e) {
    console.error('保存登录缓存失败：', e)
  }
}

function loadRememberedInfo() {
  try {
    const loginCache = uni.getStorageSync('loginInfo') || {}
    passwordForm.username = loginCache.username ? loginCache.username : ''
    passwordForm.password = loginCache.password ? loginCache.password : ''
    emailForm.username = loginCache.email ? loginCache.email : ''
  } catch (e) {
    console.error('读取登录缓存失败：', e)
  }
}

function sendPhoneCode() {
  if (!phoneForm.phone) {
    toast.show('请输入手机号')
    return
  }
  if (!/^1[3-9]\d{9}$/.test(phoneForm.phone)) {
    toast.show('手机号格式不正确')
    return
  }
  toast.success('验证码已发送')
  startCountdown()
}

function sendEmailCode() {
  if (!emailForm.username) {
    toast.show('请输入邮箱')
    return
  }
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(emailForm.username)) {
    toast.show('邮箱格式不正确')
    return
  }
  toast.success('验证码已发送')
  showVerify()
}

function startCountdown() {
  countdown.value = 60
  timer = setInterval(() => {
    countdown.value--
    if (countdown.value <= 0) {
      clearTimer()
    }
  }, 1000)
}

function clearTimer() {
  if (timer) {
    clearInterval(timer)
    timer = null
  }
}

function startEmailCountdown() {
  emailCountdown.value = 60
  emailTimer = setInterval(() => {
    emailCountdown.value--
    if (emailCountdown.value <= 0) {
      clearEmailTimer()
    }
  }, 1000)
}

function clearEmailTimer() {
  if (emailTimer) {
    clearInterval(emailTimer)
    emailTimer = null
  }
}

function handleLogin() {
  // 检查协议勾选
  if (!agree.value) {
    toast.show('请先阅读并同意用户协议和隐私政策')
    return
  }
  if (loginType.value === 'password') {
    if (!passwordForm.username) {
      toast.show('请输入账号/手机号/邮箱号')
      return
    }
    if (!passwordForm.password) {
      toast.show('请输入密码')
      return
    }
    showVerify()
  } else if (loginType.value === 'phone') {
    if (!phoneForm.phone || !phoneForm.code) {
      toast.show('请输入完整信息')
      return
    }
  } else if (loginType.value === 'email') {
    if (!emailForm.username) {
      toast.show('请输入邮箱号')
      return
    }
    if (!emailForm.code) {
      toast.show('请输入验证码')
      return
    }
    // 邮箱账号登录
    store.dispatch('Login', emailForm).then(() => {
      saveRememberedInfo('email')
      loginSuccess()
    })
  }
}

// 打开验证码
function showVerify() {
  verifyCodeRef.value && verifyCodeRef.value.open()
}

// 按运行环境获取应用版本号
function getAppVersion() {
  const appBaseInfo = uni.getAppBaseInfo()
  let version = ''
  // App端：优先使用应用资源版本号
  // #ifdef APP-PLUS
  if (appBaseInfo.appWgtVersion) {
    version = appBaseInfo.appWgtVersion
  }
  // #endif
  // H5端：使用应用版本号兜底
  // #ifdef H5
  version = appBaseInfo['appVersion'] || version
  // #endif
  return version
}

function getCaptchaType() {
  fetchCaptchaType().then(res => {
    verifyType.value = res.msg
  })
}

function handleQqLogin() {
  uni.login({
    provider: 'qq',
    success: (loginRes) => {
      uni.getUserInfo({
        provider: 'qq',
        success: (info) => {
          // 获取用户信息成功, info.authResult保存用户信息
          if (!info.userInfo || info.userInfo.ret != 0) {
            toast.show('获取用户信息异常')
            return
          }
          const loginParams = {
            accessToken: loginRes.authResult.access_token,
            openId: loginRes.authResult.openid,
            qqUserInfo: info.userInfo
          }
          toast.loading('正在登录...')
          qqLogin(loginParams)
              .then(res => {
                store.dispatch('ThirdLogin', res).then(() => {
                  loginSuccess()
                })
              })
              .finally(() => {
                toast.close()
              })
        }
      })
    },
    fail: () => {
      toast.close()
      toast.show('QQ授权异常')
    }
  })
}

function goToForgotPassword() {
  toast.show('请联系管理员找回，Wechat：80616059')
}

// 隐私协议
function handlePrivacy() {
  tab.navigateTo('/pages/common/protocol/index?type=privacy')
}

// 用户协议
function handleUserAgreement() {
  tab.navigateTo('/pages/common/protocol/index?type=user')
}

onLoad(() => {
  appVersion.value = getAppVersion()
  loadRememberedInfo()
  if (getToken()) {
    tab.reLaunch('/pages/index')
  }
})

onShow(() => {
  getCaptchaType()
})

onUnload(() => {
  clearTimer()
  clearEmailTimer()
})
</script>

<style lang="scss" scoped>
/* ============ 基础布局 ============ */
.page {
  position: relative;
  display: flex;
  flex-direction: column;
  min-height: 100vh;
  background: #f7f8fc;
  overflow: hidden;
  box-sizing: border-box;
}

/* 背景光晕：柔和的品牌色弥散 */
.aurora {
  position: absolute;
  border-radius: 50%;
  pointer-events: none;
  z-index: 0;
}
.aurora-1 {
  width: 760rpx;
  height: 760rpx;
  top: -320rpx;
  right: -260rpx;
  background: radial-gradient(circle at center, rgba(102, 126, 234, 0.22) 0%, rgba(102, 126, 234, 0) 68%);
}
.aurora-2 {
  width: 620rpx;
  height: 620rpx;
  top: 260rpx;
  left: -300rpx;
  background: radial-gradient(circle at center, rgba(118, 75, 162, 0.16) 0%, rgba(118, 75, 162, 0) 70%);
}
.aurora-3 {
  width: 700rpx;
  height: 700rpx;
  bottom: -360rpx;
  right: -180rpx;
  background: radial-gradient(circle at center, rgba(102, 126, 234, 0.14) 0%, rgba(102, 126, 234, 0) 70%);
}

.status-bar {
  flex: none;
  height: var(--status-bar-height);
  width: 100%;
}

.content {
  position: relative;
  z-index: 1;
  display: flex;
  flex-direction: column;
  justify-content: center;
  flex: 1;
  padding: 32rpx 48rpx calc(40rpx + env(safe-area-inset-bottom));
  box-sizing: border-box;
}

/* ============ 品牌 ============ */
.brand {
  display: flex;
  align-items: center;
  animation: rise 0.55s cubic-bezier(0.22, 0.68, 0, 1) both;
}
.brand-logo {
  width: 76rpx;
  height: 76rpx;
  border-radius: 24rpx;
  background: url('/static/logo.png') no-repeat center / cover,
  linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  box-shadow: 0 10rpx 24rpx rgba(102, 126, 234, 0.28);
}
.brand-name {
  margin-left: 20rpx;
  font-size: 36rpx;
  font-weight: 600;
  color: #2b2f4a;
  letter-spacing: 1rpx;
}

/* ============ 标题 ============ */
.hero {
  display: flex;
  flex-direction: column;
  padding: 64rpx 0 48rpx;
  animation: rise 0.55s cubic-bezier(0.22, 0.68, 0, 1) 0.06s both;
}
.hero-title {
  font-size: 60rpx;
  line-height: 1.2;
  font-weight: 700;
  color: #1c2039;
  letter-spacing: 1rpx;
}
.hero-subtitle {
  margin-top: 16rpx;
  font-size: 27rpx;
  color: #8f95ad;
  letter-spacing: 0.5rpx;
}

/* ============ 分段切换 ============ */
.segmented {
  display: flex;
  padding: 8rpx;
  background: #eef0f7;
  border-radius: 999rpx;
  animation: rise 0.55s cubic-bezier(0.22, 0.68, 0, 1) 0.12s both;
}
.segmented-item {
  flex: 1;
  height: 76rpx;
  line-height: 76rpx;
  text-align: center;
  font-size: 27rpx;
  font-weight: 500;
  color: #9aa0b6;
  border-radius: 999rpx;
  transition: all 0.3s cubic-bezier(0.22, 0.68, 0, 1);
}
.segmented-item.is-active {
  background: #ffffff;
  color: #3d4470;
  font-weight: 600;
  box-shadow: 0 4rpx 14rpx rgba(38, 48, 92, 0.1);
}

/* ============ 表单卡片 ============ */
.card {
  margin-top: 36rpx;
  padding: 40rpx 32rpx;
  background: #ffffff;
  border-radius: 40rpx;
  border: 1rpx solid rgba(255, 255, 255, 0.9);
  box-shadow: 0 20rpx 60rpx rgba(38, 48, 92, 0.07), 0 2rpx 8rpx rgba(38, 48, 92, 0.03);
  animation: rise 0.55s cubic-bezier(0.22, 0.68, 0, 1) 0.18s both;
  box-sizing: border-box;
}
.fields {
  display: flex;
  flex-direction: column;
}
.fields .login-field + .login-field {
  margin-top: 24rpx;
}

/* wd-input 外观对齐原设计 */
:deep(.login-field) {
  height: 104rpx;
  padding: 0 26rpx;
  background: #f6f7fb;
  border: 2rpx solid transparent;
  border-radius: 26rpx;
  box-sizing: border-box;
  transition: all 0.25s ease;

  &.is-focus {
    background: #ffffff;
    border-color: #667eea;
    box-shadow: 0 0 0 6rpx rgba(102, 126, 234, 0.1);
  }

  .wd-input__inner {
    height: 100%;
    font-size: 29rpx;
    color: #1c2039;
  }

  .wd-input__placeholder {
    color: #b0b5c9;
    font-size: 29rpx;
  }

  .wd-input__prefix {
    margin-right: 18rpx;
  }

  .wd-input__icon {
    font-size: 34rpx;
    color: #a3a9c4;
  }

  .wd-input__clear {
    font-size: 30rpx;
    color: #c0c4cc;
  }
}

.helper-row {
  display: flex;
  justify-content: center;
  margin-top: 30rpx;
}
.aux-link {
  font-size: 25rpx;
  color: #8f95ad;
  font-weight: 500;
  padding: 8rpx 16rpx;
}
.aux-link:active {
  color: #667eea;
}

/* 验证码按钮 */
:deep(.code-btn) {
  height: 62rpx;
  margin-left: 12rpx;
  padding: 0 26rpx;
  border-radius: 18rpx;

  .wd-button__text {
    font-size: 24rpx;
    line-height: 1;
    letter-spacing: 0;
  }
}

/* ============ 协议与主按钮 ============ */
.action-section {
  margin-top: 40rpx;
  animation: rise 0.55s cubic-bezier(0.22, 0.68, 0, 1) 0.24s both;
}

:deep(.agreement-check) {
  align-items: flex-start;
  padding: 0 4rpx 8rpx;

  .wd-checkbox__icon {
    font-size: 32rpx;
  }

  .wd-checkbox__label {
    margin-left: 10rpx;
  }
}

.agreement-text {
  font-size: 24rpx;
  line-height: 40rpx;
  color: #959bb1;
}
.agreement-link {
  color: #667eea;
  font-weight: 500;
}

:deep(.login-btn) {
  height: 100rpx;
  margin-top: 36rpx;
  padding: 0;
  border: none;
  border-radius: 30rpx;
  background: linear-gradient(135deg, #6b7cf0 0%, #7b58b4 100%) !important;
  box-shadow: 0 16rpx 32rpx rgba(102, 126, 234, 0.3);
  transition: all 0.25s ease;

  &::after {
    border: none;
  }

  &:active {
    transform: translateY(2rpx) scale(0.995);
    box-shadow: 0 8rpx 20rpx rgba(102, 126, 234, 0.24);
  }

  .wd-button__text {
    font-size: 33rpx;
    font-weight: 600;
    color: #ffffff;
    letter-spacing: 6rpx;
  }
}

/* ============ 第三方登录 ============ */
.third-party-section {
  margin-top: 44rpx;
  animation: rise 0.55s cubic-bezier(0.22, 0.68, 0, 1) 0.3s both;
}
.divider {
  display: flex;
  align-items: center;
  justify-content: center;
}
.divider-line {
  width: 120rpx;
  height: 1rpx;
  background: #e3e6f0;
}
.divider-text {
  margin: 0 22rpx;
  font-size: 23rpx;
  color: #a8adc0;
  letter-spacing: 1rpx;
}
.third-party-icons {
  display: flex;
  justify-content: center;
  margin-top: 36rpx;
}
.third-party-item {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 92rpx;
  height: 92rpx;
  border-radius: 50%;
  background: #ffffff;
  border: 1rpx solid #eef0f7;
  box-shadow: 0 8rpx 20rpx rgba(38, 48, 92, 0.08);
  transition: all 0.25s ease;
}
.third-party-item:active {
  transform: scale(0.94);
  box-shadow: 0 4rpx 12rpx rgba(38, 48, 92, 0.06);
}
.third-party-item.qq {
  background: linear-gradient(135deg, #5fb8f5 0%, #3d8ee0 100%);
  border: none;
  box-shadow: 0 10rpx 24rpx rgba(61, 142, 224, 0.28);

  /* 项目 iconfont 的类名为 icon-QQ，wd-icon 只负责拼类名，
     字体族需要用项目原有的 iconfont 覆盖掉 wd-icons */
  :deep(.qq-icon) {
    font-family: 'iconfont' !important;
    color: #ffffff;
  }
}

/* ============ 版本信息 ============ */
.footer {
  display: flex;
  justify-content: center;
  margin-top: 40rpx;
  animation: rise 0.55s cubic-bezier(0.22, 0.68, 0, 1) 0.36s both;
}
.footer-text {
  font-size: 21rpx;
  color: #b6bbcc;
  letter-spacing: 1rpx;
}

/* ============ 入场动画 ============ */
@keyframes rise {
  from {
    opacity: 0;
    transform: translateY(24rpx);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}
</style>
