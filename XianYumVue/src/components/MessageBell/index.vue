<template>
  <el-popover
    v-model:visible="visible"
    placement="bottom-end"
    :width="380"
    trigger="click"
    popper-class="message-bell-popper"
    :show-arrow="false"
  >
    <template #reference>
      <div class="message-bell-trigger" title="消息">
        <el-badge :value="unreadTotal" :max="99" :hidden="unreadTotal === 0" class="message-bell-badge">
          <svg-icon icon-class="bell" />
        </el-badge>
      </div>
    </template>

    <div class="mb-panel">
      <div class="mb-header">
        <div class="mb-title">
          消息
          <span v-if="unreadTotal > 0" class="mb-unread">{{ unreadTotal }} 条未读</span>
        </div>
        <el-button
          link
          type="primary"
          size="small"
          :disabled="unreadTotal === 0"
          :loading="marking"
          @click="handleMarkAllRead"
        >全部已读</el-button>
      </div>

      <el-tabs v-model="activeTab" class="mb-tabs">
        <el-tab-pane name="all" label="全部" />
        <el-tab-pane name="unread">
          <template #label>
            未读<span v-if="unreadTotal > 0" class="mb-tab-count">{{ unreadTotal }}</span>
          </template>
        </el-tab-pane>
      </el-tabs>

      <div v-loading="loading" class="mb-list">
        <div
          v-for="item in displayMessages"
          :key="`${item.msgType}-${item.messageId}`"
          class="mb-item"
          :class="{ 'is-unread': item.readFlag === 0 }"
          @click="openDetail(item)"
        >
          <div class="mb-item-head">
            <span v-if="item.readFlag === 0" class="mb-dot" />
            <span class="mb-item-title" :title="item.title">{{ item.title }}</span>
            <span class="mb-item-time">{{ shortTime(item.createTime) }}</span>
          </div>
          <div class="mb-item-summary" :title="item.summary">{{ item.summary || '暂无摘要' }}</div>
          <div class="mb-item-meta">
            <span>{{ typeLabel(item.msgType) }}</span>
            <span v-if="item.recalled" class="mb-item-recalled">已撤回</span>
          </div>
        </div>

        <el-empty
          v-if="!loading && displayMessages.length === 0 && !hasMore"
          :image-size="56"
          :description="activeTab === 'unread' ? '暂无未读消息' : '暂无消息'"
        />
        <div v-else-if="!loading && displayMessages.length === 0" class="mb-empty-more">
          <span>最近的消息中没有未读</span>
          <el-button link type="primary" size="small" @click="loadMore">继续查找</el-button>
        </div>

        <div v-if="displayMessages.length > 0" class="mb-more">
          <el-button v-if="hasMore" link type="primary" size="small" :loading="loadingMore" @click="loadMore">加载更多</el-button>
          <span v-else class="mb-more-end">没有更多了</span>
        </div>
      </div>
    </div>
  </el-popover>

  <el-dialog v-model="detailVisible" title="消息详情" width="560px" append-to-body destroy-on-close>
    <div v-loading="detailLoading" class="mb-detail">
      <template v-if="detail">
        <h3 class="mb-detail-title">{{ detail.title }}</h3>
        <div class="mb-detail-meta">
          <span>{{ typeLabel(detail.msgType) }}</span>
          <span>{{ formatDateTime(detail.createTime) }}</span>
          <el-tag v-if="detail.recalled" size="small" type="info">已撤回</el-tag>
          <el-tag v-else-if="detail.readFlag === 0" size="small" type="warning">未读</el-tag>
          <el-tag v-else size="small" type="success">已读</el-tag>
        </div>
        <el-alert
          v-if="detail.recalled"
          class="mb-detail-alert"
          type="warning"
          :closable="false"
          show-icon
          title="该消息已撤回，内容仅供参考"
        />
        <div class="mb-detail-content">{{ detail.content || '暂无正文' }}</div>
        <dl v-if="detail.summary" class="mb-detail-line">
          <dt>摘要</dt>
          <dd>{{ detail.summary }}</dd>
        </dl>
        <dl v-if="detail.bizType" class="mb-detail-line">
          <dt>业务域</dt>
          <dd>{{ bizTypeLabel }}</dd>
        </dl>
        <dl v-if="detail.bizId" class="mb-detail-line">
          <dt>业务ID</dt>
          <dd>{{ detail.bizId }}</dd>
        </dl>
      </template>
      <el-empty v-else-if="!detailLoading" :image-size="56" description="消息不存在或无权查看" />
    </div>
    <template #footer>
      <el-button @click="detailVisible = false">关闭</el-button>
      <el-button v-if="canJump" type="primary" @click="handleJump">前往查看</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  getMyMessageBroadcast,
  getMyMessageDetail,
  getMyMessageInbox,
  getMyMessageSummary,
  markMyMessageRead
} from '@/api/message/center'
import { formatDateTime, isAbsoluteUrl } from '@/utils/messageCenter'
import useDict from '@/utils/dict/useDict'

defineOptions({ name: 'MessageBell' })

/** 每页消息条数（定向与广播各自计算） */
const PAGE_SIZE = 10
/** 未读汇总轮询间隔（毫秒） */
const SUMMARY_POLL_INTERVAL = 60 * 1000
/** 消息类型展示文案 */
const MSG_TYPE_LABELS = {
  DIRECT: '个人消息',
  BROADCAST: '全体公告'
}

const router = useRouter()

const dict = useDict('msg_biz_type')

const visible = ref(false)
const loading = ref(false)
const loadingMore = ref(false)
const marking = ref(false)
const activeTab = ref('all')
const summary = ref({ directUnread: 0, broadcastUnread: 0, total: 0 })

const directItems = ref([])
const broadcastItems = ref([])
const directCursor = ref(null)
const broadcastCursor = ref(null)
const directHasMore = ref(false)
const broadcastHasMore = ref(false)

const detailVisible = ref(false)
const detailLoading = ref(false)
const detail = ref(null)

let summaryTimer = null

/** 未读总数，用于铃铛角标 */
const unreadTotal = computed(() => Number(summary.value.total || 0))

/** 定向与广播消息合并后按时间倒序展示 */
const messages = computed(() => {
  const list = [...directItems.value, ...broadcastItems.value]
  return list.sort((a, b) => String(b.createTime || '').localeCompare(String(a.createTime || '')))
})

/** 当前页签下展示的消息，未读页签仅过滤已加载数据 */
const displayMessages = computed(() =>
  activeTab.value === 'unread' ? messages.value.filter(item => item.readFlag === 0) : messages.value
)

/** 业务域字典译文，未匹配时回退原始编码 */
const bizTypeLabel = computed(() => {
  const code = detail.value?.bizType
  if (!code) return '-'
  return dict.label.msg_biz_type[code] || code
})

/** 是否还有更早的消息可加载 */
const hasMore = computed(() => directHasMore.value || broadcastHasMore.value)

/** 详情中的跳转地址是否可在管理端打开 */
const canJump = computed(() => {
  const path = detail.value?.jumpPath
  if (!path) return false
  if (isAbsoluteUrl(path)) return true
  if (!String(path).startsWith('/')) return false
  return router.resolve(path).matched.length > 0
})

/** 消息类型展示文案 */
function typeLabel(type) {
  return MSG_TYPE_LABELS[type] || '消息'
}

/** 列表中的时间仅展示月日时分 */
function shortTime(value) {
  const text = formatDateTime(value)
  return text === '-' ? '' : text.slice(5, 16)
}

/** 查询未读汇总，失败时停止轮询避免重复提示 */
async function loadSummary() {
  try {
    const res = await getMyMessageSummary()
    summary.value = res.data || { directUnread: 0, broadcastUnread: 0, total: 0 }
  } catch {
    stopSummaryPolling()
  }
}

/** 启动未读汇总轮询 */
function startSummaryPolling() {
  if (summaryTimer) return
  summaryTimer = window.setInterval(() => {
    if (document.visibilityState === 'visible') {
      loadSummary()
    }
  }, SUMMARY_POLL_INTERVAL)
}

/** 停止未读汇总轮询 */
function stopSummaryPolling() {
  if (!summaryTimer) return
  window.clearInterval(summaryTimer)
  summaryTimer = null
}

/** 拉取一页定向消息并转换为统一结构 */
async function fetchDirectPage(cursor) {
  const res = await getMyMessageInbox({ size: PAGE_SIZE, ...(cursor ? { cursor } : {}) })
  const data = res.data || {}
  return {
    list: (data.list || []).map(item => ({
      messageId: item.messageId,
      title: item.title,
      summary: item.summary,
      readFlag: item.readFlag,
      readTime: item.readTime,
      jumpPath: item.jumpPath,
      recalled: !!item.recalled,
      createTime: item.createTime,
      msgType: 'DIRECT'
    })),
    nextCursor: data.nextCursor || null,
    hasMore: !!data.hasMore
  }
}

/** 拉取一页广播消息并转换为统一结构 */
async function fetchBroadcastPage(cursor) {
  const res = await getMyMessageBroadcast({ size: PAGE_SIZE, ...(cursor ? { cursor } : {}) })
  const data = res.data || {}
  return {
    list: (data.list || []).map(item => ({
      messageId: item.id,
      title: item.title,
      summary: item.summary,
      readFlag: item.readFlag,
      readTime: null,
      jumpPath: item.jumpPath,
      recalled: !!item.recalled,
      createTime: item.createTime,
      msgType: 'BROADCAST'
    })),
    nextCursor: data.nextCursor || null,
    hasMore: !!data.hasMore
  }
}

/** 重新加载首屏消息列表（游标归零，避免打开面板时从上次位置继续翻页） */
async function loadMessages() {
  loading.value = true
  try {
    const [directPage, broadcastPage] = await Promise.all([
      fetchDirectPage(null),
      fetchBroadcastPage(null)
    ])
    directItems.value = directPage.list
    directCursor.value = directPage.nextCursor
    directHasMore.value = directPage.hasMore
    broadcastItems.value = broadcastPage.list
    broadcastCursor.value = broadcastPage.nextCursor
    broadcastHasMore.value = broadcastPage.hasMore
  } catch {
    // 请求拦截器已统一提示
  } finally {
    loading.value = false
  }
}

/** 继续加载更早的定向与广播消息 */
async function loadMore() {
  if (loadingMore.value) return
  loadingMore.value = true
  try {
    const tasks = []
    if (directHasMore.value) {
      tasks.push(fetchDirectPage(directCursor.value).then(page => {
        directItems.value.push(...page.list)
        directCursor.value = page.nextCursor
        directHasMore.value = page.hasMore
      }))
    }
    if (broadcastHasMore.value) {
      tasks.push(fetchBroadcastPage(broadcastCursor.value).then(page => {
        broadcastItems.value.push(...page.list)
        broadcastCursor.value = page.nextCursor
        broadcastHasMore.value = page.hasMore
      }))
    }
    await Promise.all(tasks)
  } catch {
    // 请求拦截器已统一提示
  } finally {
    loadingMore.value = false
  }
}

/** 打开面板时刷新未读数与消息列表 */
function handleShow() {
  loadSummary()
  startSummaryPolling()
  loadMessages()
}

/** 打开详情，未读消息自动标记已读 */
async function openDetail(item) {
  visible.value = false
  detailVisible.value = true
  detailLoading.value = true
  detail.value = null
  try {
    const res = await getMyMessageDetail(item.messageId)
    detail.value = res.data || null
    if (detail.value && item.readFlag === 0) {
      await markRead([item.messageId], item.msgType)
      detail.value.readFlag = 1
    }
  } catch {
    detail.value = null
  } finally {
    detailLoading.value = false
  }
}

/** 标记指定消息已读，并同步本地状态与角标 */
async function markRead(messageIds, type) {
  try {
    await markMyMessageRead({ type, messageIds })
    const idSet = new Set(messageIds)
    ;[directItems, broadcastItems].forEach(listRef => {
      listRef.value.forEach(item => {
        if (idSet.has(item.messageId)) {
          item.readFlag = 1
        }
      })
    })
    loadSummary()
  } catch {
    // 请求拦截器已统一提示
  }
}

/** 将当前用户全部消息标记为已读 */
async function handleMarkAllRead() {
  if (marking.value || unreadTotal.value === 0) return
  marking.value = true
  try {
    await markMyMessageRead({ type: 'ALL' })
    ;[...directItems.value, ...broadcastItems.value].forEach(item => {
      item.readFlag = 1
    })
    summary.value = { directUnread: 0, broadcastUnread: 0, total: 0 }
    ElMessage.success('已全部标为已读')
  } catch {
    // 请求拦截器已统一提示
  } finally {
    marking.value = false
  }
}

/** 打开消息关联的跳转地址 */
function handleJump() {
  const path = detail.value?.jumpPath
  if (!path) return
  if (isAbsoluteUrl(path)) {
    window.open(path, '_blank', 'noopener')
  } else {
    router.push(path)
  }
  detailVisible.value = false
}

/** 页面重新可见时刷新角标并恢复轮询 */
function handleVisibilityChange() {
  if (document.visibilityState !== 'visible') return
  loadSummary()
  startSummaryPolling()
}

watch(visible, value => {
  if (value) {
    handleShow()
  }
})

onMounted(() => {
  loadSummary()
  startSummaryPolling()
  document.addEventListener('visibilitychange', handleVisibilityChange)
})

onBeforeUnmount(() => {
  stopSummaryPolling()
  document.removeEventListener('visibilitychange', handleVisibilityChange)
})
</script>

<style lang="scss" scoped>
.message-bell-trigger {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  height: 100%;
  padding: 0 8px;
  color: #5a5e66;
  font-size: 18px;
  line-height: 1;
  vertical-align: top;
  cursor: pointer;
  transition: background .3s;

  &:hover {
    background: rgba(0, 0, 0, .025);
  }
}

.message-bell-badge {
  --el-badge-size: 16px;
  display: flex;
  align-items: center;

  :deep(.el-badge__content) {
    padding: 0 4px;
    border: none;
    font-size: 10px;
  }
}

.mb-detail {
  min-height: 120px;
}

.mb-detail-title {
  margin: 0 0 8px;
  color: #1f2329;
  font-size: 16px;
  font-weight: 600;
  word-break: break-word;
}

.mb-detail-meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
  color: #8f959e;
  font-size: 12px;
}

.mb-detail-alert {
  margin-top: 12px;
}

.mb-detail-content {
  margin-top: 12px;
  color: #1f2329;
  font-size: 13px;
  line-height: 1.9;
  white-space: pre-wrap;
  word-break: break-word;
}

.mb-detail-line {
  display: flex;
  margin: 10px 0 0;
  font-size: 12px;

  dt {
    flex-shrink: 0;
    width: 42px;
    color: #8f959e;
  }

  dd {
    margin: 0;
    color: #646a73;
    word-break: break-all;
  }
}
</style>

<style lang="scss">
.message-bell-popper.el-popover.el-popper {
  padding: 0;
  border: 1px solid #e6e8eb;
  border-radius: 6px;
  box-shadow: 0 8px 24px rgba(31, 35, 41, .08);
}

.message-bell-popper {
  .mb-panel {
    color: #1f2329;
    font-size: 13px;
    line-height: 1.5;
  }

  .mb-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 12px 14px 8px;
  }

  .mb-title {
    display: flex;
    align-items: baseline;
    gap: 8px;
    font-size: 14px;
    font-weight: 600;
  }

  .mb-unread {
    color: #8f959e;
    font-size: 12px;
    font-weight: 400;
  }

  .mb-tabs {
    margin: 0 6px;

    .el-tabs__header {
      margin: 0;
    }

    .el-tabs__nav-wrap::after {
      height: 1px;
      background-color: #f0f1f3;
    }

    .el-tabs__item {
      height: 34px;
      padding: 0 10px;
      font-size: 13px;
      line-height: 34px;
    }

    .el-tabs__active-bar {
      height: 2px;
    }
  }

  .mb-tab-count {
    margin-left: 4px;
    padding: 0 5px;
    border-radius: 8px;
    background: #f1f3f5;
    color: #646a73;
    font-size: 11px;
    line-height: 16px;
  }

  .mb-list {
    max-height: 360px;
    min-height: 80px;
    overflow-y: auto;

    &::-webkit-scrollbar {
      width: 6px;
    }

    &::-webkit-scrollbar-thumb {
      border-radius: 3px;
      background: #dcdfe6;
    }
  }

  .mb-item {
    padding: 10px 14px;
    border-bottom: 1px solid #f4f5f7;
    cursor: pointer;
    transition: background .2s;

    &:hover {
      background: #f7f9fc;
    }
  }

  .mb-item-head {
    display: flex;
    align-items: center;
    gap: 6px;
  }

  .mb-dot {
    flex-shrink: 0;
    width: 6px;
    height: 6px;
    border-radius: 50%;
    background: var(--el-color-primary);
  }

  .mb-item-title {
    flex: 1;
    min-width: 0;
    overflow: hidden;
    color: #1f2329;
    font-size: 13px;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .mb-item.is-unread .mb-item-title {
    font-weight: 600;
  }

  .mb-item-time {
    flex-shrink: 0;
    margin-left: 8px;
    color: #8f959e;
    font-size: 11px;
  }

  .mb-item-summary {
    margin-top: 3px;
    overflow: hidden;
    color: #646a73;
    font-size: 12px;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .mb-item-meta {
    display: flex;
    align-items: center;
    gap: 8px;
    margin-top: 5px;
    color: #8f959e;
    font-size: 11px;
  }

  .mb-item-recalled {
    color: #c45656;
  }

  .mb-empty-more {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 4px;
    padding: 24px 0;
    color: #8f959e;
    font-size: 12px;
  }

  .mb-more {
    display: flex;
    align-items: center;
    justify-content: center;
    padding: 8px 0;
    background: #fafbfc;
  }

  .mb-more-end {
    color: #b3b8c2;
    font-size: 11px;
  }
}
</style>
