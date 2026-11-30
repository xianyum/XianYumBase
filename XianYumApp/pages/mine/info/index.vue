<template>
  <view class="container">
    <view class="avatar-container">
      <image
          class="user-avatar"
          :src="avatarSrc"
          mode="aspectFill"
          @click="previewAvatar"
      ></image>
      <view class="avatar-tips">点击头像可预览</view>
    </view>

    <!-- 原有信息列表 -->
    <wd-cell-group custom-class="info-group" center>
      <wd-cell title="登录账号" :value="user.username" prefix-icon="user" icon-size="20" />
      <wd-cell title="用户昵称" :value="user.nickName" prefix-icon="user" icon-size="20" border />
      <wd-cell title="用户角色" :value="user.groupRoleName" prefix-icon="user" icon-size="20" border />
      <wd-cell title="手机号码" :value="user.mobile" prefix-icon="phone" icon-size="20" border />
      <wd-cell title="用户邮箱" :value="user.email" prefix-icon="email" icon-size="20" border />
      <wd-cell title="注册日期" :value="formatTime(user.createTime)" prefix-icon="calendar-line" icon-size="20" border />
    </wd-cell-group>

    <wd-toast />
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { useToast } from '@/uni_modules/wot-ui/components/wd-toast'
import defaultAvatar from '@/static/images/profile.jpg'
import { getUserProfile } from "@/api/system/user"
import { formatTime as formatDate } from '@/utils/dateFormat.js'

const toast = useToast()

const avatarSrc = ref('')
const user = ref({})

function formatTime(time) {
  return formatDate(time)
}

// 获取用户信息
function getUser() {
  getUserProfile().then(response => {
    user.value = response.data
    if (user.value.avatar) {
      uni.getImageInfo({
        src: user.value.avatar,
        success: (res) => {
          avatarSrc.value = user.value.avatar;
        },
        fail: (err) => {
          avatarSrc.value = defaultAvatar;
        }
      });
    } else {
      avatarSrc.value = defaultAvatar;
    }
  }).catch(error => {
    console.error('获取用户信息失败:', error);
    toast.show('获取信息失败');
  });
}

// 预览头像
function previewAvatar() {
  // 校验头像是否存在
  if (!user.value.avatar) {
    toast.show('暂无头像可预览');
    return;
  }
  // 调用uni-app预览图片API
  uni.previewImage({
    urls: [user.value.avatar], // 需要预览的图片链接列表（数组形式）
    current: user.value.avatar, // 当前显示图片的链接
    longPressActions: { // 可选：长按图片的操作菜单
      itemList: ['保存图片'],
      success: (res) => {
        if (res.tapIndex === 0) {
          saveAvatar()
        }
      }
    }
  })
}

// 可选：保存头像到本地
function saveAvatar() {
  toast.loading('保存中...')
  uni.downloadFile({
    url: user.value.avatar,
    success: (res) => {
      if (res.statusCode === 200) {
        uni.saveImageToPhotosAlbum({
          filePath: res.tempFilePath,
          success: () => {
            toast.close()
            toast.success('保存成功');
          },
          fail: () => {
            toast.close()
            toast.show('保存失败，请授权相册权限');
          }
        })
      }
    },
    fail: () => {
      toast.close()
      toast.show('下载图片失败');
    }
  })
}

onLoad((options) => {
  getUser()
})
</script>

<style lang="scss">
page {
  background-color: #ffffff;
}
</style>

<style lang="scss" scoped>
.container {
  padding: 20rpx;
}

// 头像样式
.avatar-container {
  display: flex;
  flex-direction: column;
  align-items: center;
  margin-bottom: 30rpx;
  padding: 20rpx 0;
  border-bottom: 1px solid #f5f5f5;

  .user-avatar {
    width: 160rpx;
    height: 160rpx;
    border-radius: 50%; // 圆形头像
    border: 2px solid #eee;
    margin-bottom: 10rpx;
    will-change: transform; // 提前告知浏览器该元素要变换
    transform: translateZ(0); // 开启硬件加速
    // 点击反馈
    &:active {
      opacity: 0.8;
    }
  }

  .avatar-tips {
    font-size: 24rpx;
    color: #999;
  }
}

// 列表样式优化
:deep(.info-group) {
  --wot-cell-border-color: #f5f5f5;
  --wot-cell-border-margin-horizontal: 0;
}
</style>
