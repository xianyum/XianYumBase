<template>
  <view class="work-container">
    <!-- 动态渲染菜单模块 -->
    <view class="module-section" v-for="(module, moduleIndex) in dynamicMenuModules" :key="moduleIndex">
      <view class="module-header">
        <text class="module-title">{{ module.moduleTitle }}</text>
      </view>
      <view class="grid-section">
        <view
            class="grid-item"
            v-for="(item, index) in module.children"
            :key="index"
            @tap="handleMenu(item)"
        >
          <view class="icon-box" :style="{ backgroundColor: item.bgColor }">
            <wd-icon class-prefix="icon" :name="toIconName(item.icon)" size="24" color="#fff" custom-class="work-icon" />
          </view>
          <text class="menu-name">{{ item.name }}</text>
        </view>
      </view>
    </view>

    <!-- 暂无菜单权限提示 -->
    <view v-if="dynamicMenuModules.length === 0" class="empty-tip">
      <text class="empty-text">暂无菜单权限</text>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { getRouters, reportMenuClick } from "@/api/system/menu/menu";
import { getToken } from '@/utils/auth'
import { syncMessageBadge } from '@/utils/messageBadge'

// 存储从后端获取的动态菜单模块
const dynamicMenuModules = ref([])
// 默认背景色（可根据需要修改）
const defaultBgColor = '#8227b0'

// 后端图标可能携带 icon- 前缀，统一转成 iconfont 的类名后缀
function toIconName(icon) {
  return icon ? String(icon).replace(/^icon-/, '') : ''
}

// 从后端获取菜单数据并格式化
async function getMenus() {
  try { // 增加错误处理
    const res = await getRouters();
    if (res.code === 200 && res.data) {
      // 格式化菜单数据
      formatMenuData(res.data);
    } else {
      dynamicMenuModules.value = []; // 接口返回异常时清空
    }
  } catch (error) {
    console.error('获取菜单数据失败:', error);
    dynamicMenuModules.value = []; // 请求失败时清空
  }
}

// 格式化后端返回的菜单数据
function formatMenuData(rawData) {
  const formattedModules = [];

  rawData.forEach((module) => {
    // 1. 过滤掉隐藏的模块
    if (module.hidden) return;

    // 2. 过滤掉没有子菜单的顶级模块
    if (!module.children || module.children.length === 0) return;

    // 3. 格式化子菜单并过滤隐藏项
    const formattedChildren = module.children?.map((child) => {
      if (child.hidden) return null;
      return {
        menuId: child.menuId,
        name: child.meta?.title || '',        // 菜单名称
        icon: child.meta?.icon || '',         // 图标类名
        path: child.component || '',          // 跳转路径
        bgColor: child.iconBgColor || defaultBgColor // 背景色
      };
    }).filter(Boolean); // 过滤掉null项

    // 4. 只保留有有效子菜单的模块
    if (formattedChildren.length > 0) {
      formattedModules.push({
        moduleTitle: module.meta?.title || '未命名模块',
        children: formattedChildren
      });
    }
  });

  dynamicMenuModules.value = formattedModules;
}

// 菜单点击跳转
async function handleMenu(item) {
  if (!item.path) {
    return;
  }
  try {
    await reportMenuClick(item);
  } catch (error) {
    console.error('菜单埋点上报失败:', error);
  }
  // 构建带标题参数的URL
  let url = item.path;
  if (item.name) {
    // 如果URL已经有参数，使用&，否则使用?
    const separator = url.includes('?') ? '&' : '?';
    url += `${separator}pageTitle=${encodeURIComponent(item.name)}`;
  }
  uni.navigateTo({
    url: url
  });
}

onShow(() => {
  // 切到工作台 Tab 时同步消息未读角标
  if (getToken()) syncMessageBadge()
  getMenus();
})
</script>

<style lang="scss" scoped>
:deep(.work-icon) {
  font-family: 'iconfont' !important;
}

.work-container {
  min-height: 100vh;
  background-color: #f5f7fa;
  padding: 20rpx;

  // 暂无菜单权限样式
  .empty-tip {
    display: flex;
    align-items: center;
    justify-content: center;
    height: 400rpx;
    .empty-text {
      font-size: 30rpx;
      color: #909399;
    }
  }

  .module-section {
    margin-bottom: 30rpx;
    background-color: #fff;
    border-radius: 16rpx;
    padding: 30rpx;
    box-shadow: 0 2rpx 12rpx rgba(0, 0, 0, 0.05);

    .module-header {
      margin-bottom: 24rpx;

      .module-title {
        font-size: 32rpx;
        font-weight: 600;
        color: #2c3e50;
        display: block;
        margin-bottom: 8rpx;
      }

      .module-desc {
        font-size: 24rpx;
        color: #909399;
      }
    }

    .grid-section {
      display: grid;
      grid-template-columns: repeat(4, 1fr);
      gap: 20rpx;

      .grid-item {
        display: flex;
        flex-direction: column;
        align-items: center;
        padding: 20rpx;

        .icon-box {
          width: 88rpx;
          height: 88rpx;
          border-radius: 22rpx;
          display: flex;
          align-items: center;
          justify-content: center;
          margin-bottom: 12rpx;
          transition: all 0.3s;
          box-shadow: 0 4rpx 12rpx rgba(0, 0, 0, 0.1);

          &:active {
            transform: scale(0.92);
            box-shadow: 0 2rpx 6rpx rgba(0, 0, 0, 0.1);
          }
        }

        .menu-name {
          font-size: 26rpx;
          color: #606266;
          text-align: center;
          width: 100%;
          overflow: hidden;
          text-overflow: ellipsis;
          white-space: nowrap;
        }
      }
    }
  }
}
</style>
