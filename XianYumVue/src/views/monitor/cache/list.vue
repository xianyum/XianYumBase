<template>
  <div class="cache-list-page">
    <header class="page-header">
      <div class="page-title">
        <h2>缓存列表</h2>
        <p>浏览 Redis 缓存空间、键名与存储内容，并支持按项清理</p>
      </div>
      <div class="header-actions">
        <el-button :icon="Refresh" :loading="loading" @click="refreshCacheNames">刷新</el-button>
        <el-button type="danger" plain :icon="Delete" @click="handleClearCacheAll">清理全部</el-button>
      </div>
    </header>

    <div class="cache-panels">
      <section class="cache-panel">
        <header class="panel-header">
          <div class="panel-title">
            <el-icon><Collection /></el-icon>
            <span>缓存空间</span>
            <span class="count-badge">{{ cacheNames.length }}</span>
          </div>
          <div class="panel-actions">
            <el-button link type="primary" :icon="Refresh" :loading="loading" @click="refreshCacheNames" />
          </div>
        </header>
        <div class="panel-body" v-loading="loading">
          <div class="list-scroll">
            <div
              v-for="row in cacheNames"
              :key="row.cacheName"
              class="cache-row"
              :class="{ active: row.cacheName === nowCacheName }"
              @click="getCacheKeys(row)"
            >
              <div class="row-main">
                <span class="row-name" :title="nameFormatter(row)">{{ nameFormatter(row) }}</span>
                <span class="row-sub" :title="row.remark">{{ row.remark || '未填写备注' }}</span>
              </div>
              <el-button
                class="row-delete"
                link
                type="danger"
                :icon="Delete"
                title="清理该缓存"
                @click.stop="handleClearCacheName(row)"
              />
            </div>
            <div v-if="!loading && !cacheNames.length" class="empty-state">
              <el-icon><Box /></el-icon>
              <span>暂无缓存空间</span>
            </div>
          </div>
        </div>
      </section>

      <section class="cache-panel">
        <header class="panel-header">
          <div class="panel-title">
            <el-icon><Key /></el-icon>
            <span>键名列表</span>
            <span class="count-badge">{{ cacheKeys.length }}</span>
            <span v-if="nowCacheName" class="panel-sub" :title="displayCacheName">{{ displayCacheName }}</span>
          </div>
          <div class="panel-actions">
            <el-button link type="primary" :icon="Refresh" :loading="subLoading" @click="refreshCacheKeys" />
          </div>
        </header>
        <div class="panel-body" v-loading="subLoading">
          <div class="list-scroll">
            <div
              v-for="key in cacheKeys"
              :key="key"
              class="key-row"
              :class="{ active: cacheForm.cacheKey === key }"
              @click="handleCacheValue(key)"
            >
              <span class="key-name" :title="key">{{ keyFormatter(key) }}</span>
              <el-button
                class="row-delete"
                link
                type="danger"
                :icon="Delete"
                title="清理该键名"
                @click.stop="handleClearCacheKey(key)"
              />
            </div>
            <div v-if="!subLoading && !cacheKeys.length" class="empty-state">
              <el-icon><Files /></el-icon>
              <span>{{ nowCacheName ? '该缓存暂无键名' : '请选择左侧缓存空间' }}</span>
            </div>
          </div>
        </div>
      </section>

      <section class="cache-panel value-panel">
        <header class="panel-header">
          <div class="panel-title">
            <el-icon><Document /></el-icon>
            <span>缓存内容</span>
            <span v-if="cacheForm.cacheKey" class="panel-sub" :title="cacheForm.cacheKey">{{ keyFormatter(cacheForm.cacheKey) }}</span>
          </div>
          <div class="panel-actions">
            <el-button
              v-if="cacheValueText"
              link
              type="primary"
              :icon="CopyDocument"
              v-clipboard:copy="cacheValueText"
              v-clipboard:success="handleCopySuccess"
            >复制</el-button>
          </div>
        </header>
        <div class="panel-body value-body" v-loading="valueLoading">
          <template v-if="cacheForm.cacheKey">
            <div class="value-meta">
              <div class="meta-row">
                <span class="meta-label">缓存名称</span>
                <span class="meta-value">{{ cacheForm.cacheName || '--' }}</span>
              </div>
              <div class="meta-row">
                <span class="meta-label">缓存键名</span>
                <span class="meta-value mono">{{ cacheForm.cacheKey || '--' }}</span>
              </div>
            </div>
            <div class="value-viewer">
              <div class="viewer-toolbar">
                <span class="viewer-title">缓存值</span>
                <span class="viewer-size" v-if="cacheValueText">{{ cacheValueText.length }} 字符</span>
              </div>
              <pre v-if="cacheValueText" class="viewer-code">{{ cacheValueText }}</pre>
              <div v-else class="empty-state">
                <el-icon><Box /></el-icon>
                <span>暂无缓存内容</span>
              </div>
            </div>
          </template>
          <div v-else class="empty-state empty-state--full">
            <el-icon><Document /></el-icon>
            <span>请选择左侧键名查看缓存内容</span>
          </div>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import {
  listCacheName,
  listCacheKey,
  getCacheValue,
  clearCacheName,
  clearCacheKey,
  clearCacheAll
} from '@/api/monitor/cache'
import modal from '@/plugins/modal'
import {
  Collection,
  Key,
  Document,
  Refresh,
  Delete,
  CopyDocument,
  Box,
  Files
} from '@element-plus/icons-vue'

defineOptions({ name: 'CacheList' })

const cacheNames = ref([])
const cacheKeys = ref([])
const cacheForm = ref({})
const loading = ref(true)
const subLoading = ref(false)
const valueLoading = ref(false)
const nowCacheName = ref('')

const displayCacheName = computed(() => nowCacheName.value.replace(':', '') || '未选择')

const cacheValueText = computed(() => {
  const raw = cacheForm.value.cacheValue
  if (raw === undefined || raw === null || raw === '') {
    return ''
  }
  if (typeof raw === 'object') {
    return JSON.stringify(raw, null, 2)
  }
  const text = String(raw)
  try {
    return JSON.stringify(JSON.parse(text), null, 2)
  } catch {
    return text
  }
})

/** 查询缓存名称列表 */
function getCacheNames() {
  loading.value = true
  listCacheName()
    .then(response => {
      cacheNames.value = response.data || []
      const current = cacheNames.value.find(item => item.cacheName === nowCacheName.value)
      const target = current || cacheNames.value[0]
      if (target) {
        getCacheKeys(target)
      }
    })
    .catch(() => {})
    .finally(() => {
      loading.value = false
    })
}

/** 刷新缓存名称列表 */
function refreshCacheNames() {
  getCacheNames()
  modal.msgSuccess('刷新缓存列表成功')
}

/** 清理指定名称缓存 */
function handleClearCacheName(row) {
  clearCacheName(row.cacheName).then(() => {
    modal.msgSuccess(`清理缓存名称[${row.cacheName}]成功`)
    getCacheKeys()
  })
}

/** 查询缓存键名列表 */
function getCacheKeys(row) {
  const cacheName = row !== undefined ? row.cacheName : nowCacheName.value
  if (!cacheName) {
    return
  }
  subLoading.value = true
  listCacheKey(cacheName)
    .then(response => {
      cacheKeys.value = response.data || []
      nowCacheName.value = cacheName
    })
    .catch(() => {})
    .finally(() => {
      subLoading.value = false
    })
}

/** 刷新键名列表 */
function refreshCacheKeys() {
  getCacheKeys()
  modal.msgSuccess('刷新键名列表成功')
}

/** 清理指定键名缓存 */
function handleClearCacheKey(cacheKey) {
  clearCacheKey(cacheKey).then(() => {
    modal.msgSuccess(`清理缓存键名[${cacheKey}]成功`)
    if (cacheForm.value.cacheKey === cacheKey) {
      cacheForm.value = {}
    }
    getCacheKeys()
  })
}

/** 缓存名称前缀去除 */
function nameFormatter(row) {
  return row.cacheName.replace(':', '')
}

/** 键名前缀去除 */
function keyFormatter(cacheKey) {
  const suffix = cacheKey.replace(nowCacheName.value, '')
  return suffix || cacheKey
}

/** 查询缓存内容详细 */
function handleCacheValue(cacheKey) {
  valueLoading.value = true
  getCacheValue(nowCacheName.value, cacheKey)
    .then(response => {
      cacheForm.value = response.data || {}
    })
    .catch(() => {})
    .finally(() => {
      valueLoading.value = false
    })
}

/** 清理全部缓存 */
function handleClearCacheAll() {
  clearCacheAll().then(() => {
    modal.msgSuccess('清理全部缓存成功')
    cacheForm.value = {}
    getCacheNames()
  })
}

/** 复制成功回调 */
function handleCopySuccess() {
  modal.msgSuccess('已复制到剪贴板')
}

getCacheNames()
</script>

<style lang="scss" scoped>
.cache-list-page {
  display: flex;
  flex-direction: column;
  height: calc(100vh - 84px);
  padding: 20px;
  background-color: #f5f7fa;
  box-sizing: border-box;
}

.page-header {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  margin-bottom: 16px;

  h2 {
    margin: 0;
    font-size: 20px;
    line-height: 28px;
    font-weight: 600;
    color: #1f2329;
  }

  p {
    margin: 4px 0 0;
    font-size: 12px;
    color: #8a919f;
  }
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.cache-panels {
  flex: 1;
  min-height: 0;
  display: grid;
  grid-template-columns: minmax(0, 0.9fr) minmax(0, 1.05fr) minmax(0, 1.35fr);
  gap: 16px;
}

.cache-panel {
  display: flex;
  flex-direction: column;
  min-height: 0;
  background: #fff;
  border: 1px solid #edf0f5;
  border-radius: 8px;
}

.panel-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: 14px 16px 12px;
  border-bottom: 1px solid #f0f2f5;
}

.panel-title {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
  font-size: 14px;
  font-weight: 600;
  color: #1f2329;

  .el-icon {
    flex: 0 0 auto;
    font-size: 16px;
    color: #1890ff;
  }
}

.count-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex: 0 0 auto;
  min-width: 20px;
  height: 18px;
  padding: 0 6px;
  border-radius: 9px;
  background: #f2f6fc;
  color: #5a6b85;
  font-size: 11px;
  font-weight: 500;
}

.panel-sub {
  min-width: 0;
  margin-left: 2px;
  font-size: 12px;
  font-weight: 400;
  color: #8a919f;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.panel-actions {
  display: flex;
  align-items: center;
  flex: 0 0 auto;
}

.panel-body {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  padding: 8px;
}

.list-scroll {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 0 2px;
}

.cache-row,
.key-row {
  position: relative;
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 12px;
  border-radius: 6px;
  cursor: pointer;
  transition: background-color 0.15s;

  &::before {
    content: '';
    position: absolute;
    left: 0;
    top: 9px;
    bottom: 9px;
    width: 3px;
    border-radius: 2px;
    background: transparent;
    transition: background-color 0.15s;
  }

  &:hover {
    background: #f5f8fc;

    .row-delete {
      opacity: 1;
    }
  }

  &.active {
    background: #eef6ff;

    &::before {
      background: #1890ff;
    }

    .row-name,
    .key-name {
      color: #1890ff;
    }

    .row-delete {
      opacity: 1;
    }
  }
}

.row-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.row-name {
  font-size: 13px;
  font-weight: 500;
  color: #1f2329;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  transition: color 0.15s;
}

.row-sub {
  font-size: 11px;
  color: #9aa3af;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.key-name {
  flex: 1;
  min-width: 0;
  font-family: Menlo, Consolas, monospace;
  font-size: 12px;
  color: #3d4a5c;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  transition: color 0.15s;
}

.row-delete {
  flex: 0 0 auto;
  opacity: 0;
  transition: opacity 0.15s;
}

.value-body {
  padding: 16px;
  gap: 14px;
  overflow: hidden;
}

.value-meta {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.meta-row {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  font-size: 12px;
  line-height: 18px;
}

.meta-label {
  flex: 0 0 64px;
  color: #9aa3af;
}

.meta-value {
  flex: 1;
  min-width: 0;
  color: #3d4a5c;
  word-break: break-all;

  &.mono {
    font-family: Menlo, Consolas, monospace;
  }
}

.value-viewer {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  background: #fafbfd;
  border: 1px solid #eef1f5;
  border-radius: 8px;
  overflow: hidden;
}

.viewer-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex: 0 0 auto;
  padding: 8px 12px;
  background: #fff;
  border-bottom: 1px solid #eef1f5;
}

.viewer-title {
  font-size: 12px;
  font-weight: 500;
  color: #5a6b85;
}

.viewer-size {
  font-size: 11px;
  color: #b0b7c3;
}

.viewer-code {
  flex: 1;
  min-height: 0;
  margin: 0;
  padding: 12px 14px;
  overflow: auto;
  font-family: 'JetBrains Mono', Menlo, Consolas, monospace;
  font-size: 12px;
  line-height: 1.7;
  color: #3d4a5c;
  white-space: pre-wrap;
  word-break: break-all;
}

.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
  min-height: 140px;
  padding: 20px;
  font-size: 12px;
  color: #b0b7c3;
  text-align: center;

  .el-icon {
    font-size: 28px;
    color: #dfe5ee;
  }
}

.empty-state--full {
  flex: 1;
}

.list-scroll::-webkit-scrollbar,
.viewer-code::-webkit-scrollbar {
  width: 6px;
  height: 6px;
}

.list-scroll::-webkit-scrollbar-thumb,
.viewer-code::-webkit-scrollbar-thumb {
  background: #dfe5ee;
  border-radius: 3px;
}

.list-scroll::-webkit-scrollbar-track,
.viewer-code::-webkit-scrollbar-track {
  background: transparent;
}

@media (max-width: 1200px) {
  .cache-list-page {
    height: auto;
    min-height: calc(100vh - 84px);
  }

  .cache-panels {
    grid-template-columns: minmax(0, 1fr);
  }

  .cache-panel {
    min-height: 380px;
  }

  .value-panel {
    min-height: 460px;
  }
}

@media (max-width: 640px) {
  .cache-list-page {
    padding: 12px;
  }

  .page-header {
    flex-direction: column;
    align-items: flex-start;
    gap: 12px;
  }
}
</style>
