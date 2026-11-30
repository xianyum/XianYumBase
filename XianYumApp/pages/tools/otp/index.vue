<template>
  <view class="container">
    <!-- OTP列表 -->
    <view class="otp-list">
      <wd-empty
          v-if="otpList.length === 0"
          custom-class="empty-state"
          tip="暂无记录"
      >
        <template #image>
          <view class="empty-icon">🔐</view>
        </template>
        <template #bottom>
          <text class="empty-hint">点击右下角按钮扫描二维码添加</text>
        </template>
      </wd-empty>
      <template v-else>
        <view class="otp-item" v-for="(item, index) in otpList" :key="index" @click="editOTP(item)">
          <view class="otp-item-header">
            <view class="otp-issuer-info">
              <text class="otp-issuer">{{ item.systemName }}</text>
              <text v-if="item.account" class="otp-account">{{ item.account }}</text>
            </view>
            <wd-button custom-class="delete-btn" size="small" @click.stop="deleteOTP(item)">
              <text class="delete-icon">×</text>
            </wd-button>
          </view>
          <view class="otp-item-content">
            <text class="otp-code">{{ item.code }}</text>
            <view class="expiry-bar">
              <view class="expiry-progress" :style="{ width: item.progress + '%' }"></view>
            </view>
          </view>
        </view>
      </template>
    </view>

    <!-- 扫描二维码按钮 -->
    <wd-button custom-class="scan-btn" @click="scanQRCode">
      <text class="scan-icon">+</text>
      <text class="scan-text">添加</text>
    </wd-button>

    <!-- 编辑弹框 -->
    <wd-popup v-model="editVisible" position="center" :close-on-click-modal="false">
      <view class="popup-content">
        <view class="popup-title">修改系统备注</view>
        <wd-input
            v-model="editForm.systemName"
            custom-class="popup-input"
            placeholder="请输入系统备注"
            @input="handleInput"
        />
        <view class="popup-buttons">
          <wd-button custom-class="cancel-btn" @click="closePopup">取消</wd-button>
          <wd-button custom-class="save-btn" @click="saveEdit">保存</wd-button>
        </view>
      </view>
    </wd-popup>

    <wd-toast />
    <wd-dialog />
  </view>
</template>

<script setup>
import { ref, reactive, getCurrentInstance, onMounted, onBeforeUnmount } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import * as OTPAuth from "@/uni_modules/otpauth/index.js";
import { saveOtpNetworkAuth, getOtpNetworkAuthList, deleteOtpNetworkAuthList, updateOtpNetworkAuth } from '@/api/tools/otp/otpApi.js';
import { useToast } from '@/uni_modules/wot-ui/components/wd-toast'
import { useDialog } from '@/uni_modules/wot-ui/components/wd-dialog'

const { proxy } = getCurrentInstance()
const toast = useToast()
const dialog = useDialog()

const otpList = ref([])
const editVisible = ref(false)
const editForm = reactive({
  systemName: '',
  id: ''
})
let otpTimer = null // 保存定时器 ID

onMounted(() => {
  // 加载 OTP 列表
  loadOTPList();
  // 启动定时器更新OTP
  startOTPTimer();
})

onBeforeUnmount(() => {
  // 清除定时器，避免内存泄漏
  if (otpTimer) {
    clearInterval(otpTimer);
    otpTimer = null;
  }
})

onLoad((options) => {
  proxy.$setPageTitle(options.pageTitle)
})

// 加载 OTP 列表
async function loadOTPList() {
  const res = await getOtpNetworkAuthList();
  if (res.code === 200 && res.data) {
    otpList.value = res.data.map(item => {
      try {
        // 解析 otpAuthUri
        const otpInfo = OTPAuth.URI.parse(item.otpAuthUri);
        return {
          id: item.id,
          issuer: otpInfo.issuer,
          account: otpInfo.label,
          code: otpInfo.generate(),
          expiryTime: otpInfo.remaining() / 1000,
          progress: (otpInfo.remaining() / 1000 / otpInfo.period) * 100,
          totp: otpInfo,
          secret: otpInfo.secret,
          algorithm: otpInfo.algorithm,
          period: otpInfo.period,
          digits: otpInfo.digits,
          systemName: item.systemName || otpInfo.issuer
        };
      } catch (parseError) {
        return null;
      }
    }).filter(Boolean);
  }
}

// 扫描二维码
function scanQRCode() {
  uni.scanCode({
    scanType: ['qrCode'],
    success: (res) => {
      const scanResult = res.result || '';
      // 解析otpauth URL
      try {
        const otpInfo = OTPAuth.URI.parse(scanResult);
        // 显示确认保存弹窗
        dialog.confirm({ msg: `是否保存【${otpInfo.issuer}】信息？` }).then(() => {
          saveOTP(otpInfo);
        }).catch(() => {});
      }catch (error) {
        toast.show('请扫描有效的二维码');
        return;
      }
    },
    fail: (err) => {
      // 区分取消扫码和扫码失败
      if (err.errMsg !== 'scanCode:fail cancel') {
        toast.show('扫码失败，请重试');
      }
    }
  });
}

// 保存OTP
async function saveOTP(otpInfo) {
  // 生成 otpAuthUri
  const otpAuthUri = OTPAuth.URI.stringify(otpInfo);

  // 准备保存数据
  const saveData = {
    otpAuthUri: otpAuthUri,
    systemName: otpInfo.issuer
  };

  // 调用后端 API 保存
  const res = await saveOtpNetworkAuth(saveData);
  if (res.code === 200) {
    toast.success('保存成功');
    await loadOTPList();
  }
}

// 删除OTP
async function deleteOTP(item) {
  dialog.confirm({ msg: `确定要删除【${item.issuer}】吗？` }).then(async () => {
    const result = await deleteOtpNetworkAuthList(item.id);
    if (result.code === 200) {
      await loadOTPList();
      toast.success('删除成功');
    }
  }).catch(() => {});
}

// 处理输入
function handleInput() {
  if (editForm.systemName) {
    editForm.systemName = String(editForm.systemName).trim();
  }
}

// 编辑OTP
function editOTP(item) {
  editForm.id = item.id;
  editForm.systemName = item.systemName;
  editVisible.value = true;
}

// 关闭弹框
function closePopup() {
  editVisible.value = false;
}

// 保存编辑
function saveEdit() {
  const systemName = editForm.systemName.trim();
  if (systemName) {
    updateOTP(editForm.id, systemName);
    editVisible.value = false;
  } else {
    toast.show("系统备注不能为空");
  }
}

// 更新OTP
async function updateOTP(id, systemName) {
  const updateData = {
    id: id,
    systemName: systemName
  };
  const res = await updateOtpNetworkAuth(updateData);
  if (res.code === 200) {
    toast.success("修改成功");
    await loadOTPList();
  }
}

// 启动OTP定时器
function startOTPTimer() {
  // 清除之前的定时器，避免重复创建
  if (otpTimer) {
    clearInterval(otpTimer);
    otpTimer = null;
  }
  // 立即更新一次
  refreshOTPCodes();
  // 每秒更新一次
  otpTimer = setInterval(() => {
    refreshOTPCodes();
  }, 1000);
}

// 刷新OTP验证码和倒计时
function refreshOTPCodes() {
  // 只在有 OTP 项时更新
  if (otpList.value.length === 0) return;

  otpList.value.forEach(item => {
    // 使用保存的 TOTP 对象更新信息
    if (item.totp) {
      try {
        item.code = item.totp.generate();
        item.expiryTime = item.totp.remaining() / 1000;
        item.progress = (item.totp.remaining() / 1000 / item.period) * 100;
      } catch (error) {
        console.error('刷新 OTP 验证码失败:', error);
      }
    }
  });
}
</script>

<style lang="scss" scoped>
.container {
  padding: 0;
  min-height: 100vh;
  background-color: #f8f9fa;
  position: relative;
  overflow-x: hidden;
}

.otp-list {
  padding: 30rpx;
  padding-bottom: 150rpx;
}

.empty-state {
  text-align: center;
  color: #999;
}

:deep(.empty-state) {
  padding: 200rpx 0;
  animation: fadeIn 0.6s ease-in-out;
}

:deep(.empty-state .wd-empty__text) {
  font-size: 36rpx;
  font-weight: bold;
  color: #333;
  margin-bottom: 24rpx;
  font-family: 'PingFang SC', 'Helvetica Neue', Arial, sans-serif;
}

.empty-icon {
  font-size: 120rpx;
  margin-bottom: 40rpx;
  animation: pulse 2s infinite;
}

.empty-hint {
  display: block;
  font-size: 30rpx;
  color: #666;
  line-height: 1.5;
}

.otp-item {
  background-color: #fff;
  border-radius: 20rpx;
  padding: 36rpx;
  margin-bottom: 28rpx;
  box-shadow: 0 6rpx 20rpx rgba(0, 0, 0, 0.08);
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  position: relative;
  overflow: hidden;
  cursor: pointer;
}

.otp-item:hover {
  box-shadow: 0 12rpx 30rpx rgba(0, 0, 0, 0.15);
  transform: translateY(-4rpx);
  background-color: #f8f9fa;
}

.otp-item-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 28rpx;
}

.otp-issuer-info {
  flex: 1;
}

.otp-issuer {
  display: block;
  font-size: 36rpx;
  font-weight: bold;
  color: #333;
  font-family: 'PingFang SC', 'Helvetica Neue', Arial, sans-serif;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  margin-bottom: 8rpx;
}

.otp-account {
  display: block;
  font-size: 28rpx;
  color: #666;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}



:deep(.delete-btn) {
  width: 56rpx !important;
  height: 56rpx !important;
  min-height: 56rpx !important;
  padding: 0 !important;
  border-radius: 50% !important;
  display: flex !important;
  align-items: center !important;
  justify-content: center !important;
  border: 1rpx solid #e8e8e8 !important;
  background-color: #f5f5f5 !important;
  opacity: 0.7;
  margin-left: 20rpx;
  flex-shrink: 0;
  /* 修复app端点击效果 */
  -webkit-tap-highlight-color: transparent;
}

:deep(.delete-btn)::after {
  display: none !important;
}

.delete-icon {
  font-size: 36rpx;
  color: #999;
  line-height: 1;
  font-weight: bold;
}

.otp-item-content {
  position: relative;
}

.otp-code {
  display: block;
  font-size: 56rpx;
  font-weight: bold;
  text-align: center;
  letter-spacing: 16rpx;
  margin-bottom: 28rpx;
  color: #1890ff;
  font-family: 'SF Mono', Monaco, 'Cascadia Code', 'Roboto Mono', Consolas, 'Courier New', monospace;
  text-shadow: 0 2rpx 4rpx rgba(24, 144, 255, 0.1);
  transition: all 0.3s ease;
}

.otp-item:hover .otp-code {
  transform: scale(1.02);
}

.expiry-bar {
  height: 16rpx;
  background-color: #f0f0f0;
  border-radius: 8rpx;
  overflow: hidden;
  margin-bottom: 20rpx;
  box-shadow: inset 0 2rpx 4rpx rgba(0, 0, 0, 0.05);
}

.expiry-progress {
  height: 100%;
  background: linear-gradient(90deg, #52c41a 0%, #73d13d 100%);
  border-radius: 8rpx;
  transition: width 1s linear;
  box-shadow: 0 0 8rpx rgba(82, 196, 26, 0.3);
}

/* 扫描二维码按钮 */
:deep(.scan-btn) {
  position: fixed !important;
  bottom: 50rpx;
  right: 50rpx;
  width: 120rpx !important;
  height: 120rpx !important;
  min-height: 120rpx !important;
  padding: 0 !important;
  border-radius: 50% !important;
  background: linear-gradient(135deg, #1890ff 0%, #096dd9 100%) !important;
  color: #fff !important;
  display: flex !important;
  flex-direction: column !important;
  align-items: center !important;
  justify-content: center !important;
  box-shadow: 0 8rpx 24rpx rgba(24, 144, 255, 0.4);
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  z-index: 999;
  border: none;
}

:deep(.scan-btn)::after {
  display: none !important;
}

:deep(.scan-btn .wd-button__content) {
  flex-direction: column;
  height: auto;
}

:deep(.scan-btn .wd-button__text) {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
}

.scan-btn:hover {
  transform: scale(1.1);
  box-shadow: 0 12rpx 32rpx rgba(24, 144, 255, 0.6);
}

.scan-icon {
  font-size: 56rpx;
  font-weight: bold;
  line-height: 1;
  margin-bottom: 8rpx;
}

.scan-text {
  font-size: 24rpx;
  font-weight: 500;
  line-height: 1;
}



/* 动画效果 */
@keyframes fadeIn {
  from {
    opacity: 0;
    transform: translateY(20rpx);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@keyframes pulse {
  0% {
    transform: scale(1);
  }
  50% {
    transform: scale(1.05);
  }
  100% {
    transform: scale(1);
  }
}

@keyframes slideIn {
  from {
    opacity: 0;
    transform: scale(0.9);
  }
  to {
    opacity: 1;
    transform: scale(1);
  }
}

/* 弹框样式 */
.popup-content {
  background-color: #fff;
  border-radius: 16rpx;
  padding: 32rpx;
  width: 500rpx;
  max-width: 95%;
}

.popup-title {
  font-size: 32rpx;
  font-weight: bold;
  text-align: center;
  margin-bottom: 24rpx;
  color: #333;
}

:deep(.popup-input) {
  margin-bottom: 32rpx;
  height: 80rpx;
  padding: 0 24rpx;
  background-color: #f8f9fa;
  border-radius: 12rpx;
}

:deep(.popup-input .wd-input__inner) {
  font-size: 28rpx;
  color: #2c3e50;
}

.popup-buttons {
  display: flex;
  gap: 16rpx;
}

:deep(.popup-buttons .cancel-btn),
:deep(.popup-buttons .save-btn) {
  flex: 1;
  height: 80rpx !important;
  min-height: 80rpx !important;
  line-height: 80rpx;
  font-size: 28rpx;
  border-radius: 12rpx !important;
}

:deep(.popup-buttons .cancel-btn)::after,
:deep(.popup-buttons .save-btn)::after {
  display: none !important;
}

:deep(.popup-buttons .cancel-btn) {
  background-color: #f5f7fa !important;
  color: #606266 !important;
  border: 2rpx solid #dcdfe6;
}

:deep(.popup-buttons .save-btn) {
  background-color: #409eff !important;
  color: #fff !important;
  box-shadow: 0 4rpx 12rpx rgba(64,158,255,0.2);
}

/* 响应式设计 */
@media screen and (max-width: 375px) {
  .otp-list {
    padding: 20rpx;
  }

  .otp-item {
    padding: 28rpx;
  }

  .otp-code {
    font-size: 48rpx;
    letter-spacing: 12rpx;
  }

  :deep(.scan-btn) {
    bottom: 30rpx;
    right: 30rpx;
    width: 100rpx !important;
    height: 100rpx !important;
    min-height: 100rpx !important;
  }

  .scan-icon {
    font-size: 48rpx;
  }

  .scan-text {
    font-size: 20rpx;
  }

  .popup-content {
    width: 95%;
    padding: 24rpx;
  }

  .popup-title {
    font-size: 28rpx;
  }

  :deep(.popup-input) {
    height: 72rpx;
  }

  :deep(.popup-buttons .cancel-btn),
  :deep(.popup-buttons .save-btn) {
    height: 72rpx !important;
    min-height: 72rpx !important;
    line-height: 72rpx !important;
    font-size: 26rpx;
  }
}
</style>
