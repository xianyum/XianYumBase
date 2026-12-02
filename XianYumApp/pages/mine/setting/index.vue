<template>
  <view class="page">
    <view class="menu-list">
      <wd-cell-group custom-class="setting-group">
        <wd-cell title="检查更新" is-link center @click="handleToUpgrade">
          <template #prefix>
            <view class="menu-icon-box icon-blue">
              <wd-icon name="refresh" size="20" color="#ffffff" />
            </view>
          </template>
        </wd-cell>
        <wd-cell title="强制更新" is-link center border @click="handleForceUpgrade">
          <template #prefix>
            <view class="menu-icon-box icon-orange">
              <wd-icon name="download" size="20" color="#ffffff" />
            </view>
          </template>
        </wd-cell>
        <wd-cell title="依赖查看" is-link center border @click="handleToDeps">
          <template #prefix>
            <view class="menu-icon-box icon-purple">
              <wd-icon name="code-square" size="20" color="#ffffff" />
            </view>
          </template>
        </wd-cell>
        <wd-cell title="清理缓存" is-link center border @click="handleCleanTmp">
          <template #prefix>
            <view class="menu-icon-box icon-red">
              <wd-icon name="deleteall" size="20" color="#ffffff" />
            </view>
          </template>
        </wd-cell>
        <wd-cell title="分享APP" is-link center border @click="shareApp">
          <template #prefix>
            <view class="menu-icon-box icon-cyan">
              <wd-icon name="share-alt" size="20" color="#ffffff" />
            </view>
          </template>
        </wd-cell>
      </wd-cell-group>
    </view>

    <view class="logout-card" @click="handleLogout">
      <text class="logout-text">退出登录</text>
    </view>

    <UpdatePopup
        :updateInfo="updateInfo"
        :showPopup="showUpdatePopup"
        :forceInstall="forceInstall"
        @close="showUpdatePopup = false"
    />

    <wd-toast />
    <wd-dialog />
  </view>
</template>

<script setup>
  import { ref } from 'vue'
  import { useStore } from 'vuex'
  import { useToast } from '@/uni_modules/wot-ui/components/wd-toast'
  import { useDialog } from '@/uni_modules/wot-ui/components/wd-dialog'
  import tab from '@/plugins/tab'
  import UpdatePopup from '@/components/update-popup/update-popup.vue';
  import {getLastAppVersion} from "@/api/app/appVersionControl";

  const store = useStore()
  const toast = useToast()
  const dialog = useDialog()

  const showUpdatePopup = ref(false)
  const windowHeight = ref(uni.getWindowInfo().windowHeight)
  const updateInfo = ref({})
  const forceInstall = ref(false)

  function shareApp(){
    tab.navigateTo('/pages/mine/share/index')
  }

  function handleToDeps() {
    tab.navigateTo('/pages/mine/deps/index')
  }

  function handleToUpgrade() {
    // #ifdef APP-PLUS
    toast.loading('检查更新中...');
    const appBaseInfo = uni.getAppBaseInfo();
    const requestObject = {
      appId: appBaseInfo.appId,
      version: appBaseInfo.appWgtVersion
    };
    try{
      getLastAppVersion(requestObject).then(response => {
        toast.close();
        if (response && response.data) {
          updateInfo.value = response.data;
          forceInstall.value = false;
          showUpdatePopup.value = true
        }else{
          toast.show('当前是最新版本，无需更新')
        }
      })
    }catch(error){
      toast.close();
    }

    // #endif

    // #ifndef APP-PLUS
      toast.show('当前是最新版本，无需更新');
    // #endif
  }

  function handleForceUpgrade() {
    // #ifdef APP-PLUS
    doForceUpgrade();
    // #endif

    // #ifndef APP-PLUS
    toast.show('仅支持App端强制更新');
    // #endif
  }

  function doForceUpgrade() {
    toast.loading('获取最新版本信息...');
    const appBaseInfo = uni.getAppBaseInfo();
    getLastAppVersion({
      appId: appBaseInfo.appId,
      version: '0'
    }).then(response => {
      toast.close();
      if (!response || !response.data) {
        toast.show('未获取到更新包');
        return;
      }
      updateInfo.value = response.data;
      forceInstall.value = true;
      showUpdatePopup.value = true;
    }).catch(() => {
      toast.close();
      toast.show('获取更新失败');
    });
  }

  function formatSize(size) {
    if (size < 1024) {
      return size + "B";
    } else if (size < 1024 * 1024) {
      return (size / 1024).toFixed(2) + "KB";
    } else if (size < 1024 * 1024 * 1024) {
      return (size / (1024 * 1024)).toFixed(2) + "MB";
    } else {
      return (size / (1024 * 1024 * 1024)).toFixed(2) + "GB";
    }
  }

  function handleCleanTmp() {
    if (uni.getDeviceInfo().platform !== 'android') {
      toast.show('仅支持App端清理缓存');
      return;
    }

    // #ifdef APP-PLUS
    toast.loading('计算缓存大小中...');

    plus.cache.calculate((size) => {
      toast.close();
      const cacheSize = formatSize(size);

      dialog.confirm({
            title: '清理缓存',
            msg: `当前缓存大小：${cacheSize}\n确定要清除所有缓存吗？`
          })
          .then(() => {
            toast.loading('清除缓存中...');
            plus.cache.clear(() => {
              toast.close();
              toast.show('缓存清除成功');
            }, (err) => {
              toast.close();
              toast.show(`清除失败：${err.message}`);
            });
          }).catch(() => {});
    }, (err) => {
      toast.close();
      toast.show(`计算缓存失败：${err.message}`);
    });
    // #endif
  }

  function handleLogout() {
    dialog.confirm({ msg: '确定注销并退出系统吗？' }).then(() => {
      store.dispatch('LogOut').then(() => {}).finally(()=>{
        tab.reLaunch('/pages/index')
      })
    })
  }
</script>

<style lang="scss" scoped>
  .page {
    min-height: 100vh;
    background-color: #f8f8f8;
  }

  .menu-list {
    margin: 15px;

    :deep(.setting-group) {
      border-radius: 28rpx;
      overflow: hidden;
      box-shadow: 0 8rpx 30rpx rgba(23, 43, 99, 0.05);
    }

    :deep(.wd-cell) {
      padding: 24rpx 30rpx;
      background: #ffffff;
    }

    :deep(.wd-cell__left) {
      align-items: center;
    }

    :deep(.wd-cell__title) {
      font-size: 27rpx;
      color: #2b3240;
    }
  }

  .menu-icon-box {
    width: 68rpx;
    height: 68rpx;
    border-radius: 20rpx;
    margin-right: 24rpx;
    display: flex;
    align-items: center;
    justify-content: center;
  }

  .icon-blue {
    background: linear-gradient(135deg, #5b8cff, #7c5cff);
  }

  .icon-orange {
    background: linear-gradient(135deg, #ff9f43, #ffbe76);
  }

  .icon-red {
    background: linear-gradient(135deg, #ff6b6b, #ff9a8b);
  }

  .icon-cyan {
    background: linear-gradient(135deg, #22b8cf, #4dd4e8);
  }

  .icon-purple {
    background: linear-gradient(135deg, #667eea, #764ba2);
  }

  .logout-card {
    margin: 40rpx 15px 0;
    height: 104rpx;
    background-color: #fff;
    border-radius: 28rpx;
    display: flex;
    align-items: center;
    justify-content: center;
    box-shadow: 0 8rpx 30rpx rgba(23, 43, 99, 0.05);

    &:active {
      background-color: #fff5f3;
    }
  }

  .logout-text {
    font-size: 30rpx;
    font-weight: 500;
    color: #f5522d;
  }
</style>
