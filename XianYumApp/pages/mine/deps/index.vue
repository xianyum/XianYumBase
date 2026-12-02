<template>
  <view class="page">
    <!-- 运行环境 -->
    <view class="section">
      <view class="section-title">运行环境</view>
      <view class="card">
        <view class="env-grid">
          <view class="env-item" v-for="item in envList" :key="item.label">
            <text class="env-label">{{ item.label }}</text>
            <text class="env-value">{{ item.value }}</text>
          </view>
        </view>
      </view>
    </view>

    <!-- 搜索依赖 -->
    <view class="search-wrap">
      <wd-search
        v-model="keyword"
        variant="filled"
        hide-cancel
        placeholder="搜索依赖名称或简介"
        custom-class="deps-search"
      />
    </view>

    <!-- 搜索结果 -->
    <view class="section" v-if="isSearching">
      <view class="section-title">
        <text>搜索结果</text>
        <text class="section-count">{{ searchResults.length }}</text>
      </view>
      <view class="card">
        <view class="dep-item" v-for="item in searchResults" :key="item.key">
          <view class="dep-head">
            <text class="dep-name">{{ item.name }}</text>
            <text class="dep-version">v{{ item.version }}</text>
          </view>
          <view class="dep-sub">
            <text class="dep-tag">{{ item.category }}</text>
            <text class="dep-desc" v-if="item.desc">{{ item.desc }}</text>
          </view>
        </view>
        <view class="search-empty" v-if="searchResults.length === 0">未找到匹配的依赖</view>
      </view>
    </view>

    <!-- 分类依赖 -->
    <view class="tabs-card" v-else>
      <wd-tabs v-model="activeTab" :animated="true" line-theme="text" custom-class="deps-tabs">
        <wd-tab v-for="tab in tabs" :key="tab.name" :name="tab.name" :title="tab.title">
          <view class="tab-body">
            <!-- npm 构建依赖 -->
            <template v-if="tab.type === 'npm'">
              <view class="tab-summary">共 {{ buildDeps.length }} 个</view>
              <view class="env-row" v-for="item in buildDeps" :key="item.name">
                <text class="env-label">{{ item.name }}</text>
                <text class="env-value">{{ item.version }}</text>
              </view>
            </template>

            <!-- uni_modules 依赖 -->
            <template v-else>
              <view class="tab-summary">共 {{ tab.items.length }} 个</view>
              <view class="dep-item" v-for="item in tab.items" :key="item.id">
                <view class="dep-head">
                  <text class="dep-name">{{ item.name }}</text>
                  <text class="dep-version">v{{ item.version }}</text>
                </view>
                <text class="dep-desc" v-if="item.desc">{{ item.desc }}</text>
              </view>
            </template>
          </view>
        </wd-tab>
      </wd-tabs>
    </view>
  </view>
</template>

<script setup>
  import { ref, computed, getCurrentInstance, version as vueVersion } from 'vue'
  import { onLoad } from '@dcloudio/uni-app'
  import { UNI_MODULES, BUILD_DEPS } from './deps'

  const { proxy } = getCurrentInstance()

  const PLATFORM_MAP = {
    app: 'App',
    web: 'H5',
    'mp-weixin': '微信小程序',
    'mp-alipay': '支付宝小程序',
    'mp-baidu': '百度小程序',
    'mp-toutiao': '抖音小程序',
    'mp-qq': 'QQ小程序'
  }

  const activeTab = ref('uni')
  const keyword = ref('')

  const categoryOf = (id) => {
    if (id === 'wot-ui') return 'wot-ui'
    if (id.startsWith('uni-')) return 'uni-ui'
    return '其他'
  }

  const wotModules = UNI_MODULES.filter((item) => categoryOf(item.id) === 'wot-ui')
  const uniUiModules = UNI_MODULES.filter((item) => categoryOf(item.id) === 'uni-ui')
  const otherModules = UNI_MODULES.filter((item) => categoryOf(item.id) === '其他')

  const tabs = [
    { name: 'uni', title: 'uni-ui', type: 'module', items: uniUiModules },
    { name: 'wot', title: 'wot-ui', type: 'module', items: wotModules },
    { name: 'other', title: '其他', type: 'module', items: otherModules },
    { name: 'npm', title: 'npm', type: 'npm' }
  ]

  const buildDeps = BUILD_DEPS

  const isSearching = computed(() => keyword.value.trim().length > 0)

  // 搜索范围包含 uni_modules 与 npm 依赖，按名称、包名、简介匹配
  const searchResults = computed(() => {
    const kw = keyword.value.trim().toLowerCase()
    if (!kw) return []
    const match = (...fields) =>
      fields.some((field) => String(field || '').toLowerCase().includes(kw))
    const modules = UNI_MODULES.filter((item) =>
      match(item.name, item.id, item.desc)
    ).map((item) => ({
      key: `module-${item.id}`,
      name: item.name,
      version: item.version,
      desc: item.desc,
      category: categoryOf(item.id)
    }))
    const deps = BUILD_DEPS.filter((item) => match(item.name)).map((item) => ({
      key: `npm-${item.name}`,
      name: item.name,
      version: item.version,
      desc: '',
      category: 'npm'
    }))
    return [...modules, ...deps]
  })

  const envList = computed(() => {
    let appBaseInfo = {}
    let systemInfo = {}
    try {
      appBaseInfo = uni.getAppBaseInfo ? uni.getAppBaseInfo() : {}
      systemInfo = uni.getSystemInfoSync ? uni.getSystemInfoSync() : {}
    } catch (e) {
      // 部分平台不支持对应 API，忽略并展示占位
    }
    const platform = systemInfo.uniPlatform || ''
    // IDE 会误标 appVersion 为废弃字段，用中括号取值规避提示
    const appVersion = appBaseInfo['appVersion'] || '-'
    const wgtVersion = appBaseInfo['appWgtVersion'] || ''
    return [
      { label: 'Vue 版本', value: vueVersion || '-' },
      { label: 'uni-app 运行时', value: appBaseInfo.uniRuntimeVersion || '-' },
      { label: 'uni-app 编译器', value: appBaseInfo.uniCompilerVersion || '-' },
      { label: '运行平台', value: PLATFORM_MAP[platform] || platform || '-' },
      { label: '应用版本', value: wgtVersion ? `${appVersion}（wgt ${wgtVersion}）` : appVersion },
      { label: '应用 ID', value: appBaseInfo.appId || '-' }
    ]
  })

  onLoad(() => {
    proxy.$setPageTitle('依赖查看')
  })
</script>

<style lang="scss" scoped>
  .page {
    min-height: 100vh;
    padding: 20rpx 0 40rpx;
    box-sizing: border-box;
    background-color: #f8f8f8;
  }

  .section,
  .search-wrap,
  .tabs-card {
    margin: 0 15px 24rpx;
  }

  .section-title {
    display: flex;
    align-items: center;
    gap: 10rpx;
    padding: 0 8rpx 16rpx;
    font-size: 27rpx;
    font-weight: 500;
    color: #2b3240;

    .section-count {
      font-size: 22rpx;
      font-weight: 400;
      color: #8a94a6;
    }
  }

  .card {
    background-color: #fff;
    border-radius: 28rpx;
    padding: 24rpx 30rpx;
    box-shadow: 0 8rpx 30rpx rgba(23, 43, 99, 0.05);
  }

  :deep(.deps-search) {
    border-radius: 28rpx;
    overflow: hidden;
  }

  .tabs-card {
    background-color: #fff;
    border-radius: 28rpx;
    overflow: hidden;
    box-shadow: 0 8rpx 30rpx rgba(23, 43, 99, 0.05);
  }

  :deep(.deps-tabs) {
    .wd-tabs__nav-item {
      padding: 22rpx 0;
      font-size: 26rpx;
    }

    .wd-tabs__nav-item.is-active {
      font-weight: 600;
    }
  }

  .tab-body {
    padding: 8rpx 30rpx 24rpx;
  }

  .tab-summary {
    padding: 16rpx 0 4rpx;
    font-size: 22rpx;
    color: #8a94a6;
  }

  .search-empty {
    padding: 40rpx 0 24rpx;
    text-align: center;
    font-size: 24rpx;
    color: #8a94a6;
  }

  .env-grid {
    display: flex;
    flex-wrap: wrap;

    .env-item {
      width: 50%;
      padding: 14rpx 0;
      box-sizing: border-box;
      display: flex;
      flex-direction: column;
      gap: 6rpx;

      &:nth-child(odd) {
        padding-right: 24rpx;
      }
    }

    .env-label {
      font-size: 22rpx;
      color: #8a94a6;
    }

    .env-value {
      font-size: 26rpx;
      font-weight: 500;
      color: #2b3240;
      word-break: break-all;
    }
  }

  .env-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 24rpx;
    padding: 18rpx 0;

    & + .env-row {
      border-top: 1rpx solid rgba(0, 0, 0, 0.04);
    }

    .env-label {
      flex-shrink: 0;
      font-size: 26rpx;
      color: #8a94a6;
    }

    .env-value {
      font-size: 26rpx;
      font-weight: 500;
      color: #2b3240;
      text-align: right;
      word-break: break-all;
    }
  }

  .dep-item {
    padding: 18rpx 0;

    & + .dep-item {
      border-top: 1rpx solid rgba(0, 0, 0, 0.04);
    }

    .dep-head {
      display: flex;
      align-items: center;
      gap: 12rpx;
    }

    .dep-name {
      flex: 1;
      min-width: 0;
      font-size: 27rpx;
      font-weight: 500;
      color: #2b3240;
      word-break: break-all;
    }

    .dep-version {
      flex-shrink: 0;
      padding: 2rpx 12rpx;
      border-radius: 8rpx;
      font-size: 22rpx;
      color: var(--wot-primary-6, #667eea);
      background-color: rgba(102, 126, 234, 0.1);
    }

    .dep-sub {
      display: flex;
      align-items: center;
      gap: 12rpx;
      margin-top: 8rpx;
      overflow: hidden;
    }

    .dep-tag {
      flex-shrink: 0;
      padding: 2rpx 10rpx;
      border-radius: 6rpx;
      font-size: 20rpx;
      color: #8a94a6;
      background-color: #f2f3f5;
    }

    .dep-desc {
      display: block;
      margin-top: 8rpx;
      font-size: 22rpx;
      color: #8a94a6;
      overflow: hidden;
      white-space: nowrap;
      text-overflow: ellipsis;
    }

    .dep-sub .dep-desc {
      flex: 1;
      min-width: 0;
      margin-top: 0;
    }
  }
</style>
