<template>
  <view class="auth-manager-page">
    <!-- 授权列表 -->
    <view class="auth-list">
      <!-- QQ 授权项 -->
      <view class="auth-item">
        <view class="auth-info">
          <view class="auth-icon qq-icon">
            <wd-icon class-prefix="icon" name="QQ" :size="32" color="#12B7F5" custom-class="auth-iconfont" />
          </view>
          <view class="auth-desc">
            <text class="auth-name">QQ</text>
            <text class="auth-status">{{ isQQBound ? `已绑定 (${qqNickname || 'QQ账号'})` : '未绑定' }}</text>
          </view>
        </view>
        <wd-button
            custom-class="auth-btn"
            :class="isQQBound ? 'unbind-btn' : 'bind-btn'"
            :loading="loading.qq"
            :loading-color="isQQBound ? '#ff3b30' : '#ffffff'"
            @click="handleQQAuth"
        >
          {{ isQQBound ? '解绑' : '绑定' }}
        </wd-button>
      </view>

      <view class="auth-item">
        <view class="auth-info">
          <view class="auth-icon alipay-icon">
            <wd-icon class-prefix="icon" name="zhifubao" :size="32" color="#108EE9" custom-class="auth-iconfont" />
          </view>
          <view class="auth-desc">
            <text class="auth-name">支付宝</text>
            <text class="auth-status">{{ isAlipayBound ? `已绑定 (${alipayNickname || '支付宝账号'})` : '未绑定' }}</text>
          </view>
        </view>
        <wd-button
            custom-class="auth-btn"
            :class="isAlipayBound ? 'unbind-btn' : 'bind-btn'"
            :loading="loading.alipay"
            :loading-color="isAlipayBound ? '#ff3b30' : '#ffffff'"
            @click="handleAlipayAuth"
        >
          {{ isAlipayBound ? '解绑' : '绑定' }}
        </wd-button>
      </view>
    </view>

    <wd-toast />
    <wd-dialog />
  </view>
</template>

<script setup>
  import { reactive, ref } from 'vue'
  import { onShow } from '@dcloudio/uni-app'
  import { getCurrentUserThirdRelation } from '@/api/system/user'
  import { useToast } from '@/uni_modules/wot-ui/components/wd-toast'
  import { useDialog } from '@/uni_modules/wot-ui/components/wd-dialog'

  const toast = useToast()
  const dialog = useDialog()

  // 绑定状态
  const isQQBound = ref(false)
  const isAlipayBound = ref(false)
  // 账号昵称
  const qqNickname = ref('')
  const alipayNickname = ref('')
  // 第三方账号ID（解绑时需要）
  const qqOpenId = ref('')
  const alipayOpenId = ref('')
  // 加载状态
  const loading = reactive({
    qq: false,
    alipay: false
  })

  function getAuthStatus() {
    getCurrentUserThirdRelation().then(res => {
      if (res.code === 200) {
        isQQBound.value = false
        isAlipayBound.value = false
        qqNickname.value = ''
        alipayNickname.value = ''
        qqOpenId.value = ''
        alipayOpenId.value = ''
        const authList = res.data || []
        authList.forEach(item => {
          switch (item.thirdType) {
            case 0: // QQ
              isQQBound.value = true
              qqNickname.value = item.openUserName
              qqOpenId.value = item.openUserId
              break
            case 1: // 支付宝
              isAlipayBound.value = true
              alipayNickname.value = item.openUserName
              alipayOpenId.value = item.openUserId
              break
          }
        })
      }
      // 无论接口返回成功与否，都关闭加载提示
      toast.close()
    }).catch(() => {
      toast.close()
    })
  }

  /**
   * 处理 QQ 授权
   */
  function handleQQAuth() {
    if (isQQBound.value) {
      dialog.confirm({ title: '系统提示', msg: '确定要解绑QQ账号吗？' }).then(() => {
        unbindQQ()
      })
    } else {
      // 绑定逻辑
      bindQQ()
    }
  }

  /**
   * 处理支付宝授权
   */
  function handleAlipayAuth() {
    if (isAlipayBound.value) {
      dialog.confirm({ title: '系统提示', msg: '确定要解绑支付宝账号吗？' }).then(() => {
        unbindAlipay()
      })
    } else {
      // 绑定逻辑
      bindAlipay()
    }
  }

  /**
   * 绑定 QQ
   */
  function bindQQ() {
    toast.show('功能正在开发中')
  }

  /**
   * 解绑 QQ
   */
  function unbindQQ() {
    toast.show('功能正在开发中')
  }

  /**
   * 绑定支付宝
   */
  function bindAlipay() {
    toast.show('移动端暂不支持，请去PC端操作')
  }

  /**
   * 解绑支付宝
   */
  function unbindAlipay() {
    toast.show('移动端暂不支持，请去PC端操作')
  }

  onShow(() => {
    // 页面显示时获取最新绑定状态
    getAuthStatus()
  })
</script>

<style scoped>
.auth-manager-page {
  background-color: #f5f5f5;
  min-height: 100vh;
  padding-bottom: 20rpx;
}

.auth-list {
  margin: 20rpx;
}

.auth-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background-color: #fff;
  padding: 30rpx;
  border-radius: 12rpx;
  margin-bottom: 20rpx;
}

.auth-info {
  display: flex;
  align-items: center;
}

/* 调整图标容器样式，适配字体图标 */
.auth-icon {
  width: 80rpx;
  height: 80rpx;
  margin-right: 20rpx;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
}

/* 项目 iconfont 的类名为 icon-QQ / icon-zhifubao，需要覆盖字体族 */
:deep(.auth-iconfont) {
  font-family: 'iconfont' !important;
}

/* QQ图标背景色 */
.qq-icon {
  background-color: #E8F3FF;
}

/* 支付宝图标背景色 */
.alipay-icon {
  background-color: #E5F0FF;
}

.auth-desc {
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.auth-name {
  font-size: 32rpx;
  color: #333;
  margin-bottom: 8rpx;
}

.auth-status {
  font-size: 24rpx;
  color: #999;
}

:deep(.wd-button.auth-btn) {
  width: 160rpx;
  height: 70rpx;
  padding: 0;
  border: none;
  border-radius: 35rpx;
  font-size: 28rpx;
  line-height: 1;
  box-sizing: border-box;

  &::after {
    border: none;
  }

  .wd-button__text {
    font-size: 28rpx;
    line-height: 1;
  }
}

:deep(.wd-button.bind-btn) {
  background-color: #007aff !important;
  color: #fff;
}

:deep(.wd-button.unbind-btn) {
  background-color: #fff !important;
  color: #ff3b30;
  border: 1rpx solid #ff3b30;
}
</style>
