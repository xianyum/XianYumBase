<template>
  <view
    class="message-page"
    :class="{ 'page-locked': pageLocked }"
    :style="pageLocked ? { top: -pageScrollTop + 'px' } : null"
  >
    <!-- 渐变 Hero -->
    <view class="hero" :style="{ paddingTop: statusBarHeight + 6 + 'px' }">
      <view class="hero-nav">
        <view class="hero-title-wrap">
          <view class="hero-title">
            <wd-icon name="message" size="20px" color="#ffffff" />
            <text class="hero-title-text">消息中心</text>
          </view>
          <text class="hero-sub">共 {{ summary.total }} 条未读 · 更新于 {{ refreshedAt }}</text>
        </view>
        <view class="hero-actions">
          <view class="hero-btn icon-only" :class="{ spinning: refreshing }" @tap="refreshData(false)">
            <wd-icon name="refresh" size="16px" color="#ffffff" />
          </view>
          <view class="hero-btn" :class="{ disabled: summary.total <= 0 || marking }" @tap="handleReadAll">
            <wd-icon name="check-circle" size="14px" color="#ffffff" />
            <text class="hero-btn-text">全部已读</text>
          </view>
        </view>
      </view>
    </view>

    <!-- 未读概览 -->
    <view class="overview">
      <view class="overview-total">
        <text class="overview-num">{{ summary.total }}</text>
        <text class="overview-label">未读消息</text>
      </view>
      <view class="overview-divider"></view>
      <view class="overview-split">
        <view class="ov-item">
          <view class="ov-dot direct"></view>
          <view class="ov-text">
            <text class="ov-num">{{ summary.directUnread }}</text>
            <text class="ov-label">{{ getMsgTypeLabel('DIRECT') }}</text>
          </view>
        </view>
        <view class="ov-item">
          <view class="ov-dot broadcast"></view>
          <view class="ov-text">
            <text class="ov-num">{{ summary.broadcastUnread }}</text>
            <text class="ov-label">{{ getMsgTypeLabel('BROADCAST') }}</text>
          </view>
        </view>
      </view>
    </view>

    <!-- 下划线 Tab -->
    <view class="tabs-card">
      <view class="tabs">
        <view
          v-for="tab in tabs"
          :key="tab.key"
          class="tab"
          :class="{ active: activeTab === tab.key }"
          @tap="switchTab(tab.key)"
        >
          <text class="tab-label">{{ tab.label }}</text>
          <text v-if="tab.countKey" class="tab-count" :class="{ zero: !summary[tab.countKey] }">
            {{ summary[tab.countKey] }}
          </text>
          <view class="tab-underline"></view>
        </view>
      </view>
    </view>

    <!-- 筛选行 -->
    <view class="filter-bar">
      <view
        v-if="activeTab !== 'delivery'"
        class="filter-chip"
        :class="{ on: onlyUnread }"
        @tap="toggleOnlyUnread"
      >
        <wd-icon name="check-circle" size="12px" :color="onlyUnread ? '#5464dc' : '#8a90a2'" />
        <text class="filter-chip-text">只看未读</text>
      </view>
      <text class="filter-meta">{{ filterMetaText }}</text>
    </view>

    <!-- 列表区 -->
    <view class="list-wrap">
      <!-- 首屏骨架 -->
      <view v-if="firstLoading" class="skeleton-list">
        <view v-for="n in 3" :key="n" class="sk-card">
          <view class="sk-icon"></view>
          <view class="sk-lines">
            <view class="sk-line w60"></view>
            <view class="sk-line w90"></view>
            <view class="sk-line w40"></view>
          </view>
        </view>
      </view>

      <block v-else>
        <!-- 公告接口不支持服务端未读过滤，这里明确提示 -->
        <view v-if="activeTab === 'broadcast' && onlyUnread" class="list-note">
          <wd-icon name="info-circle" size="13px" color="#6b78e0" />
          <text class="list-note-text">公告接口不支持服务端未读过滤，当前为前端过滤结果</text>
        </view>

        <!-- 定向消息 / 系统公告 -->
        <block v-if="activeTab !== 'delivery'">
          <view v-for="group in groupedList" :key="group.label">
            <view class="group-label">{{ group.label }}</view>
            <view
              v-for="item in group.items"
              :key="item.id || item.messageId"
              class="msg-card"
              :class="{ unread: item.readFlag === 0 && !item.recalled, recalled: item.recalled }"
              @tap="handleMessageTap(item)"
            >
              <view class="msg-icon" :class="activeTab === 'broadcast' ? 'broadcast' : 'direct'">
                <wd-icon
                  :name="activeTab === 'broadcast' ? 'notification' : 'message'"
                  size="19px"
                  :color="activeTab === 'broadcast' ? '#8b6fe0' : '#667eea'"
                />
              </view>
              <view class="msg-main">
                <view class="msg-top">
                  <text class="msg-title">{{ item.title }}</text>
                  <text class="msg-time">{{ formatMessageListTime(item.createTime) }}</text>
                  <wd-icon v-if="!item.recalled" name="right" size="14px" color="#c3c8d6" />
                </view>
                <text class="msg-summary">{{ item.summary }}</text>
                <view class="msg-foot">
                  <text v-if="item.recalled" class="mini-tag warn">已撤回</text>
                  <text class="mini-tag" :class="{ plain: !item.jumpPath || item.recalled }">
                    {{ getMsgTypeLabel(activeTab === 'broadcast' ? 'BROADCAST' : 'DIRECT') }}
                  </text>
                  <text v-if="item.jumpPath && !item.recalled" class="mini-tag plain">可跳转</text>
                  <view class="foot-spacer"></view>
                  <view v-if="item.readFlag === 0 && !item.recalled" class="unread-dot"></view>
                </view>
              </view>
            </view>
          </view>
        </block>

        <!-- 投递记录（需 message:delivery:page 权限） -->
        <block v-else>
          <view v-for="group in groupedList" :key="group.label">
            <view class="group-label">{{ group.label }}</view>
            <view
              v-for="item in group.items"
              :key="item.id"
              class="msg-card delivery"
              @tap="openDeliveryDetail(item)"
            >
              <view class="msg-icon delivery">
                <wd-icon name="send" size="19px" color="#667eea" />
              </view>
              <view class="msg-main">
                <view class="msg-top">
                  <text class="msg-title">{{ item.eventName || item.eventCode || '未命名事件' }}</text>
                  <text class="msg-time">{{ formatMessageListTime(item.sendTime) }}</text>
                  <wd-icon name="right" size="14px" color="#c3c8d6" />
                </view>
                <!-- 事件编码以灰色小字展示，未配置事件名称时标题即编码，无需重复 -->
                <text v-if="item.eventCode && item.eventName !== item.eventCode" class="delivery-code">{{ item.eventCode }}</text>
                <text class="delivery-target">
                  <text class="delivery-target-label">{{ getTargetTypeLabel(item.targetType) }}</text>
                  <text v-if="item.targetType !== 'WEBHOOK' && item.targetType !== 'NONE'"> · {{ item.targetMask || '-' }}</text>
                </text>
                <view class="msg-foot">
                  <text class="status-tag" :class="item.status === 'SUCCESS' ? 'success' : 'failed'">
                    {{ item.status === 'SUCCESS' ? '投递成功' : '投递失败' }}
                  </text>
                  <text class="mini-tag plain">{{ getChannelLabel(item.channelType) }}</text>
                  <text class="mini-tag plain">第 {{ item.attemptNo || 1 }} 次</text>
                  <text v-if="item.status !== 'SUCCESS' && item.errorCode" class="mini-tag warn">{{ item.errorCode }}</text>
                </view>
              </view>
            </view>
          </view>
        </block>

        <!-- 空态 -->
        <view v-if="!displayList.length" class="empty-wrap">
          <wd-empty :tip="emptyText" />
        </view>

        <!-- 触底加载 -->
        <view v-if="displayList.length" class="load-more-area">
          <view v-if="loading" class="load-more-btn">
            <wd-loading size="28rpx" color="#667eea" />
            <text class="load-more-text">加载中…</text>
          </view>
          <view v-else-if="hasMoreData" class="load-more-btn" @tap="loadMore">
            <wd-icon name="refresh" size="14px" color="#6b78e0" />
            <text class="load-more-text">加载更多</text>
          </view>
          <wd-loadmore v-else state="finished" />
        </view>
      </block>
    </view>

    <!-- 消息详情弹层：进入自动标记已读，撤回消息只展示提示 -->
    <wd-popup
      v-model="messageDetailVisible"
      position="bottom"
      round
      :z-index="3000"
      custom-style="max-height: 82vh; display: flex; flex-direction: column; overflow: hidden; overscroll-behavior: contain;"
      @after-leave="unlockPageScrollIfIdle"
    >
      <view class="message-sheet">
        <view class="sheet-header">
          <text class="sheet-title">消息详情</text>
          <wd-icon name="close" size="20px" color="#909399" @click="messageDetailVisible = false" />
        </view>
        <scroll-view scroll-y class="sheet-body message-sheet-body">
          <view v-if="messageDetailLoading" class="sheet-loading">
            <wd-loading size="34rpx" color="#667eea" />
            <text class="sheet-loading-text">加载中…</text>
          </view>
          <block v-else-if="messageDetail.id">
            <view class="detail-head-card">
              <view class="detail-tags">
                <text class="dtag" :class="messageDetail.msgType === 'BROADCAST' ? 'broadcast' : 'direct'">
                  {{ getMsgTypeLabel(messageDetail.msgType) }}
                </text>
                <text v-if="messageDetail.recalled" class="dtag warn">已撤回</text>
                <text v-else class="dtag read">已读</text>
              </view>
              <text class="detail-title" :class="{ recalled: messageDetail.recalled }">{{ messageDetail.title }}</text>
              <view class="detail-meta">
                <text>{{ formatMessageFullTime(messageDetail.createTime) }}</text>
              </view>
            </view>

            <view v-if="messageDetail.recalled" class="recall-banner">
              <wd-icon name="info-circle" size="15px" color="#b3791a" />
              <text class="recall-text">该消息已被发送方撤回，正文与关联内容均不可查看。</text>
            </view>

            <view v-else class="msg-content-card">
              <rich-text v-if="isDetailHtml" class="content-rich" :nodes="messageDetail.content" />
              <text v-else class="content-text">{{ messageDetail.content || '暂无正文' }}</text>
            </view>

            <view v-if="messageDetail.jumpPath && !messageDetail.recalled" class="biz-card" @tap="handleDetailJump">
              <view class="biz-icon">
                <wd-icon name="link" size="18px" color="#667eea" />
              </view>
              <view class="biz-main">
                <text class="biz-title">关联内容</text>
                <text class="biz-path">{{ messageDetail.jumpPath }}</text>
              </view>
              <wd-icon name="right" size="15px" color="#c3c8d6" />
            </view>
          </block>
          <view v-else class="sheet-empty">
            <wd-empty tip="消息不存在或已被删除" />
          </view>
        </scroll-view>
        <view class="sheet-footer">
          <view
            v-if="messageDetail.jumpPath && !messageDetail.recalled"
            class="sheet-primary-btn"
            @tap="handleDetailJump"
          >查看关联内容</view>
          <view v-else class="sheet-btn" @tap="messageDetailVisible = false">关 闭</view>
        </view>
      </view>
    </wd-popup>

    <!-- 投递详情弹层：列表接口已返回全部字段，无需详情接口 -->
    <wd-popup
      v-model="deliveryPopupVisible"
      position="bottom"
      round
      :z-index="3000"
      custom-style="max-height: 80vh; display: flex; flex-direction: column; overflow: hidden; overscroll-behavior: contain;"
      @after-leave="unlockPageScrollIfIdle"
    >
      <view class="delivery-sheet">
        <view class="sheet-header">
          <text class="sheet-title">投递详情</text>
          <wd-icon name="close" size="20px" color="#909399" @click="deliveryPopupVisible = false" />
        </view>
        <scroll-view scroll-y class="sheet-body">
          <view class="detail-head-card">
            <view class="detail-tags">
              <text class="status-tag" :class="deliveryDetail.status === 'SUCCESS' ? 'success' : 'failed'">
                {{ deliveryDetail.status === 'SUCCESS' ? '投递成功' : '投递失败' }}
              </text>
              <text class="dtag">{{ getChannelLabel(deliveryDetail.channelType) }}</text>
            </view>
            <text class="detail-title">{{ deliveryDetail.eventName || deliveryDetail.eventCode || '未命名事件' }}</text>
            <text
              v-if="deliveryDetail.eventCode && deliveryDetail.eventName !== deliveryDetail.eventCode"
              class="detail-code"
            >{{ deliveryDetail.eventCode }}</text>
            <view class="detail-meta">
              <text>{{ formatMessageFullTime(deliveryDetail.sendTime) }}</text>
              <text>第 {{ deliveryDetail.attemptNo || 1 }} 次投递</text>
            </view>
          </view>
          <view class="kv-card">
            <view v-for="row in deliveryRows" :key="row.label" class="kv-row">
              <text class="kv-label">{{ row.label }}</text>
              <text class="kv-value" :class="{ mono: row.mono, muted: row.muted }">{{ row.value }}</text>
            </view>
          </view>

          <!-- 消息快照：与 PC 投递记录抽屉一致，按消息ID取发送时内容 -->
          <view class="snapshot-section">
            <text class="snapshot-section-title">消息快照（发送时内容）</text>
            <view v-if="snapshotLoading" class="snapshot-state">
              <wd-loading size="34rpx" color="#667eea" />
              <text class="snapshot-state-text">快照加载中…</text>
            </view>
            <view v-else-if="!canViewSnapshot" class="snapshot-state">
              <text class="snapshot-state-text">无消息查看权限，无法查看消息快照</text>
            </view>
            <view v-else-if="snapshot" class="snapshot-card">
              <text class="snapshot-heading">{{ snapshot.title || '无标题' }}</text>
              <rich-text v-if="snapshotIsHtml" class="snapshot-rich" :nodes="snapshot.content" />
              <text v-else class="snapshot-text">{{ snapshot.content || '暂无正文' }}</text>
            </view>
            <view v-else class="snapshot-state">
              <text class="snapshot-state-text">{{ deliveryDetail.messageId ? '消息不存在或已被删除' : '该记录未关联消息' }}</text>
            </view>
          </view>
        </scroll-view>
        <view class="sheet-footer">
          <view class="sheet-btn" @tap="deliveryPopupVisible = false">关 闭</view>
        </view>
      </view>
    </wd-popup>

    <wd-toast />
  </view>
</template>

<script setup>
import { ref, reactive, computed, getCurrentInstance, watch } from 'vue'
import { onLoad, onShow, onPullDownRefresh, onReachBottom, onPageScroll } from '@dcloudio/uni-app'
import {
  listInbox,
  listBroadcast,
  listDelivery,
  markMessageRead,
  getMessageDetail,
  getAdminMessageDetail
} from '@/api/message/appMessage'
import { syncMessageBadge } from '@/utils/messageBadge'
import { checkPermi } from '@/utils/permission'
import {
  parseMessageTime,
  formatMessageListTime,
  formatMessageFullTime,
  getMessageDayLabel,
  getMessageNowTime
} from '@/utils/messageTime'
import {
  getChannelLabel,
  getErrorCodeLabel,
  getTargetTypeLabel,
  getMsgTypeLabel,
  getDeliveryTargetText,
  setMessageDicts
} from '@/utils/messageDict'
import { getDictData } from '@/utils/dict'
import { useToast } from '@/uni_modules/wot-ui/components/wd-toast'

const { proxy } = getCurrentInstance()
const toast = useToast()

// 每页条数：定向 / 公告为 cursor 分页，投递记录为 pageNum 分页
const PAGE_SIZE = 10

const statusBarHeight = ref(0)
const activeTab = ref('direct')
const onlyUnread = ref(false)
const canViewDelivery = ref(false)
const summary = reactive({ directUnread: 0, broadcastUnread: 0, total: 0 })
const directList = ref([])
const broadcastList = ref([])
const deliveryList = ref([])
const cursor = reactive({ direct: '', broadcast: '' })
const hasMore = reactive({ direct: true, broadcast: true })
const deliveryQuery = reactive({ pageNum: 1, pageSize: PAGE_SIZE, total: 0 })
const loading = ref(false)
const firstLoading = ref(true)
const refreshing = ref(false)
const marking = ref(false)
const refreshedAt = ref('')
const deliveryPopupVisible = ref(false)
const deliveryDetail = ref({})
// 消息详情弹层
const messageDetailVisible = ref(false)
const messageDetail = ref({})
const messageDetailLoading = ref(false)
// 消息快照：与 PC 一致，需 message:message:query 权限
const canViewSnapshot = ref(false)
const snapshot = ref(null)
const snapshotLoading = ref(false)

// 详情/快照请求序号：切换记录时丢弃过期响应
let snapshotSeq = 0
let messageSeq = 0

// tabBar 页面：必须用 switchTab 跳转，其余页面用 navigateTo
const TAB_PAGES = ['/pages/index', '/pages/work/index', '/pages/message/index', '/pages/mine/index']

// 首次 onShow 由 onLoad 负责加载，后续 onShow 只刷新未读汇总
let pageReady = false

// 弹层滚动锁：记录锁定前的页面滚动位置，避免关闭后列表跳回顶部
const pageScrollTop = ref(0)
const pageLocked = ref(false)

/** Tab 配置：投递记录需权限，且不展示未读数量 */
const tabs = computed(() => {
  const list = [
    { key: 'direct', label: '我的消息', countKey: 'directUnread' },
    { key: 'broadcast', label: '系统公告', countKey: 'broadcastUnread' }
  ]
  if (canViewDelivery.value) {
    list.push({ key: 'delivery', label: '投递记录', countKey: '' })
  }
  return list
})

/** 当前 Tab 的原始列表 */
const currentList = computed(() => {
  if (activeTab.value === 'broadcast') return broadcastList.value
  if (activeTab.value === 'delivery') return deliveryList.value
  return directList.value
})

/** 当前 Tab 的展示列表：定向/公告支持未读筛选，投递记录不受筛选影响 */
const displayList = computed(() => {
  if (activeTab.value === 'delivery') return deliveryList.value
  if (!onlyUnread.value) return currentList.value
  return currentList.value.filter((item) => item.readFlag === 0 && !item.recalled)
})

/** 按自然日分组，投递记录使用 sendTime 分组 */
const groupedList = computed(() => {
  const timeField = activeTab.value === 'delivery' ? 'sendTime' : 'createTime'
  const groups = []
  displayList.value.forEach((item) => {
    const date = parseMessageTime(item[timeField])
    const label = date ? getMessageDayLabel(date) : '更早'
    let group = groups.find((row) => row.label === label)
    if (!group) {
      group = { label: label, items: [] }
      groups.push(group)
    }
    group.items.push(item)
  })
  return groups
})

/** 筛选行右侧文案 */
const filterMetaText = computed(() => {
  if (activeTab.value === 'delivery') {
    return '共 ' + deliveryList.value.length + ' 条 · 按发送时间倒序'
  }
  return onlyUnread.value ? '未读 ' + displayList.value.length + ' 条' : '共 ' + displayList.value.length + ' 条'
})

/** 空态文案 */
const emptyText = computed(() => {
  if (activeTab.value === 'delivery') return '暂无投递记录'
  if (onlyUnread.value) return '暂无未读消息'
  return '暂无消息'
})

/** 是否还有下一页数据 */
const hasMoreData = computed(() => {
  if (activeTab.value === 'delivery') {
    return deliveryList.value.length < deliveryQuery.total
  }
  return !!hasMore[activeTab.value]
})

/** 投递详情键值行，Webhook 目标只展示类型不展示地址 */
const deliveryRows = computed(() => {
  const item = deliveryDetail.value || {}
  const rows = [
    { label: '渠道类型', value: getChannelLabel(item.channelType) },
    { label: '投递目标', value: getDeliveryTargetText(item), muted: item.targetType === 'WEBHOOK' },
    { label: '目标类型', value: getTargetTypeLabel(item.targetType) },
    { label: '渠道账号', value: item.accountId || '-', mono: !!item.accountId },
    { label: '通知组', value: item.groupId || '-', mono: !!item.groupId },
    { label: '关联消息', value: item.messageId || '-', mono: !!item.messageId },
    { label: '投递时间', value: formatMessageFullTime(item.sendTime) },
    { label: '第几次投递', value: '第 ' + (item.attemptNo || 1) + ' 次' },
    { label: '提供商消息ID', value: item.providerMsgId || '-', mono: !!item.providerMsgId },
    { label: '记录ID', value: item.id || '-', mono: true }
  ]
  if (item.errorCode) {
    rows.push({ label: '失败原因', value: item.errorCode + ' · ' + getErrorCodeLabel(item.errorCode) })
  }
  return rows
})

/** 快照正文是否按 HTML 渲染：优先用 contentFormat 快照，缺失时按内容探测 */
const snapshotIsHtml = computed(() => {
  const item = snapshot.value
  if (!item) return false
  if (item.contentFormat === 'HTML') return true
  if (item.contentFormat) return false
  return /<[a-z][\s\S]*>/i.test(String(item.content || ''))
})

/** 加载系统字典：渠道、目标类型、失败原因、消息类型，缺失时回退原始编码 */
const loadMessageDicts = async () => {
  try {
    const dicts = await getDictData(['msg_channel_type', 'msg_target_type', 'msg_error_code', 'msg_msg_type'])
    setMessageDicts({
      channel: dicts.msg_channel_type,
      target: dicts.msg_target_type,
      error: dicts.msg_error_code,
      msgType: dicts.msg_msg_type
    })
  } catch (e) {
    // 字典加载失败不影响列表展示，标签会回退为原始编码
  }
}

/** 刷新未读汇总与 tabBar 角标，返回未读总数是否变化 */
const loadSummary = async () => {
  const previousTotal = summary.total
  const data = await syncMessageBadge()
  if (data) {
    summary.directUnread = Number(data.directUnread) || 0
    summary.broadcastUnread = Number(data.broadcastUnread) || 0
    summary.total = Number(data.total) || 0
  }
  refreshedAt.value = getMessageNowTime()
  return previousTotal !== summary.total
}

/** 加载定向消息，reset 为 true 表示重置到第一页 */
const loadDirect = async (reset) => {
  const params = { size: PAGE_SIZE }
  if (!reset && cursor.direct) params.cursor = cursor.direct
  if (onlyUnread.value) params.readFlag = 0
  const res = await listInbox(params)
  if (!res || res.code !== 200) throw new Error('定向消息加载失败')
  const page = res.data || {}
  const list = page.list || []
  directList.value = reset ? list : directList.value.concat(list)
  cursor.direct = page.nextCursor || ''
  hasMore.direct = page.hasMore !== false
}

/** 加载系统公告（接口不支持 readFlag，未读筛选在前端完成） */
const loadBroadcast = async (reset) => {
  const params = { size: PAGE_SIZE }
  if (!reset && cursor.broadcast) params.cursor = cursor.broadcast
  const res = await listBroadcast(params)
  if (!res || res.code !== 200) throw new Error('系统公告加载失败')
  const page = res.data || {}
  const list = page.list || []
  broadcastList.value = reset ? list : broadcastList.value.concat(list)
  cursor.broadcast = page.nextCursor || ''
  hasMore.broadcast = page.hasMore !== false
}

/** 加载投递记录（管理端分页接口） */
const loadDelivery = async (reset) => {
  if (reset) deliveryQuery.pageNum = 1
  const res = await listDelivery({ pageNum: deliveryQuery.pageNum, pageSize: deliveryQuery.pageSize })
  if (!res || res.code !== 200) throw new Error('投递记录加载失败')
  const list = res.data || []
  deliveryQuery.total = Number(res.total) || 0
  deliveryList.value = reset ? list : deliveryList.value.concat(list)
}

/** 加载当前 Tab 列表，请求进行中直接返回，避免重复触发 */
const loadList = async (reset = false) => {
  if (loading.value) return
  const tab = activeTab.value
  if (reset && currentList.value.length === 0) firstLoading.value = true
  loading.value = true
  try {
    if (tab === 'direct') await loadDirect(reset)
    else if (tab === 'broadcast') await loadBroadcast(reset)
    else await loadDelivery(reset)
  } catch (e) {
    // 异常提示已由 request 拦截器统一处理，这里只恢复加载状态
  } finally {
    loading.value = false
    firstLoading.value = false
    // 请求期间切换了 Tab：补一次目标 Tab 的首屏加载，避免出现空白
    if (tab !== activeTab.value && currentList.value.length === 0) {
      loadList(true)
    }
  }
}

/** 下拉刷新 / 顶部刷新按钮：汇总 + 当前 Tab 第一页 */
const refreshData = async (fromPullDown) => {
  if (refreshing.value || loading.value) {
    if (fromPullDown) uni.stopPullDownRefresh()
    return
  }
  refreshing.value = true
  try {
    await loadSummary()
    await loadList(true)
  } finally {
    refreshing.value = false
    if (fromPullDown) uni.stopPullDownRefresh()
  }
}

/** 触底加载下一页 */
const loadMore = () => {
  if (loading.value || firstLoading.value) return
  const more =
    activeTab.value === 'delivery'
      ? deliveryList.value.length < deliveryQuery.total
      : hasMore[activeTab.value]
  if (!more) return
  if (activeTab.value === 'delivery') deliveryQuery.pageNum += 1
  loadList(false)
}

/** 切换 Tab，当前 Tab 无数据时才请求 */
const switchTab = (key) => {
  if (key === activeTab.value) return
  if (key === 'delivery' && !canViewDelivery.value) return
  activeTab.value = key
  const list =
    key === 'delivery' ? deliveryList.value : key === 'broadcast' ? broadcastList.value : directList.value
  if (!list.length) loadList(true)
}

/** 切换只看未读：定向走服务端 readFlag，公告仍为前端过滤 */
const toggleOnlyUnread = () => {
  if (activeTab.value === 'delivery') return
  onlyUnread.value = !onlyUnread.value
  loadList(true)
}

/** 打开消息详情弹层，已撤回消息不可进入 */
const handleMessageTap = (item) => {
  if (item.recalled) {
    toast.info('该消息已被撤回，无法查看')
    return
  }
  const messageId = activeTab.value === 'broadcast' ? item.id : item.messageId
  if (!messageId) {
    toast.info('消息ID缺失')
    return
  }
  messageDetail.value = {}
  messageDetailVisible.value = true
  loadMessageDetail(messageId)
}

/** 加载消息详情，未读时自动标记已读并同步列表与角标 */
const loadMessageDetail = async (messageId) => {
  const seq = ++messageSeq
  messageDetailLoading.value = true
  try {
    const res = await getMessageDetail(messageId)
    if (seq !== messageSeq) return
    if (res && res.code === 200 && res.data) {
      messageDetail.value = res.data
      handleDetailAutoRead(res.data)
    }
  } catch (e) {
    // 异常提示已由 request 拦截器统一处理
  } finally {
    if (seq === messageSeq) messageDetailLoading.value = false
  }
}

/** 详情弹层内自动标记已读，并同步本地列表与角标 */
const handleDetailAutoRead = async (detail) => {
  if (!detail || detail.recalled || detail.readFlag === 1) return
  try {
    const res = await markMessageRead({ type: detail.msgType || 'DIRECT', messageIds: [detail.id] })
    if (res && res.code === 200) {
      detail.readFlag = 1
      const list = detail.msgType === 'BROADCAST' ? broadcastList.value : directList.value
      const target = list.find((item) => (item.messageId || item.id) === detail.id)
      if (target) target.readFlag = 1
      loadSummary()
    }
  } catch (e) {
    // 异常提示已由 request 拦截器统一处理
  }
}

/** 详情正文是否为 HTML */
const isDetailHtml = computed(() => /<[a-z][\s\S]*>/i.test(String(messageDetail.value.content || '')))

/** 跳转消息关联页面：tabBar 页面走 switchTab，其余走 navigateTo */
const handleDetailJump = () => {
  const rawPath = messageDetail.value.jumpPath
  if (!rawPath) return
  if (/^https?:/i.test(rawPath)) {
    toast.info('暂不支持打开外部链接')
    return
  }
  // 后端配置可能省略前导斜杠，这里统一补齐
  const path = rawPath.charAt(0) === '/' ? rawPath : '/' + rawPath
  messageDetailVisible.value = false
  if (TAB_PAGES.indexOf(path) > -1) {
    uni.switchTab({ url: path })
    return
  }
  uni.navigateTo({
    url: path,
    fail: () => {
      toast.info('关联页面暂不可用')
    }
  })
}

/** 打开投递详情弹层，并加载对应消息快照 */
const openDeliveryDetail = (item) => {
  deliveryDetail.value = item
  deliveryPopupVisible.value = true
  loadSnapshot(item.messageId)
}

/** 锁定页面滚动：App 端页面脱离文档流，防止弹层内滑动穿透到底层列表；H5 由 wd-overlay 锁定 body */
const lockPageScroll = () => {
  // #ifdef APP-PLUS
  pageLocked.value = true
  // #endif
}

/** 关闭弹层动画结束后恢复页面滚动位置，两个弹层都关闭才解锁 */
const unlockPageScrollIfIdle = () => {
  // #ifdef APP-PLUS
  if (deliveryPopupVisible.value || messageDetailVisible.value) return
  if (!pageLocked.value) return
  pageLocked.value = false
  uni.pageScrollTo({ scrollTop: pageScrollTop.value, duration: 0 })
  // #endif
}

// 任一弹层打开立即锁定滚动，关闭动画结束后（@after-leave）再解锁
watch([deliveryPopupVisible, messageDetailVisible], ([deliveryVisible, messageVisible]) => {
  if (deliveryVisible || messageVisible) lockPageScroll()
})

onPageScroll((e) => {
  // 锁定期间页面已脱离文档流，忽略此时的滚动值，避免恢复时跳回顶部
  if (!pageLocked.value) pageScrollTop.value = e.scrollTop
})

/** 按消息ID加载消息快照，无权限或未关联消息时只展示提示 */
const loadSnapshot = async (messageId) => {
  const seq = ++snapshotSeq
  snapshot.value = null
  snapshotLoading.value = false
  if (!canViewSnapshot.value || !messageId) return
  snapshotLoading.value = true
  try {
    const res = await getAdminMessageDetail(messageId)
    // 期间切换了其它投递记录时丢弃本次结果
    if (seq !== snapshotSeq) return
    if (res && res.code === 200) snapshot.value = res.data || null
  } catch (e) {
    if (seq === snapshotSeq) snapshot.value = null
  } finally {
    if (seq === snapshotSeq) snapshotLoading.value = false
  }
}

/** 全部已读：messageIds 为空表示该类型全部已读，这里传 ALL */
const handleReadAll = async () => {
  if (marking.value) return
  if (summary.total <= 0) {
    toast.info('当前没有未读消息')
    return
  }
  marking.value = true
  try {
    const res = await markMessageRead({ type: 'ALL', messageIds: [] })
    if (res && res.code === 200) {
      await loadSummary()
      await loadList(true)
      toast.success('已将全部消息标记为已读')
    }
  } catch (e) {
    // 异常提示已由 request 拦截器统一处理
  } finally {
    marking.value = false
  }
}

onLoad((options) => {
  pageReady = false
  // 兼容不同基座：优先 getWindowInfo，降级 getSystemInfoSync
  const windowInfo = uni.getWindowInfo ? uni.getWindowInfo() : uni.getSystemInfoSync()
  statusBarHeight.value = windowInfo.statusBarHeight || 0
  proxy.$setPageTitle('消息中心')
  canViewDelivery.value = checkPermi(['message:delivery:page'])
  canViewSnapshot.value = checkPermi(['message:message:query'])
  loadMessageDicts()
  loadSummary()
  loadList(true)
})

onShow(() => {
  // 首次展示由 onLoad 统一加载；返回本页时刷新汇总，未读数变化才重载列表，避免无谓跳回顶部
  if (!pageReady) {
    pageReady = true
    return
  }
  loadSummary().then((changed) => {
    if (changed && !loading.value) {
      loadList(true)
    }
  })
})

onPullDownRefresh(() => {
  refreshData(true)
})

onReachBottom(() => {
  loadMore()
})
</script>

<style lang="scss" scoped>
.message-page {
  min-height: 100vh;
  padding-bottom: 30rpx;
  background: #f5f7fb;

  // 弹层打开时页面脱离文档流并保持原滚动位置，避免滑动穿透
  &.page-locked {
    position: fixed;
    right: 0;
    left: 0;
    height: 100vh;
    overflow: hidden;
  }
}

/* ============ 渐变 Hero ============ */
.hero {
  position: relative;
  padding: 0 32rpx 68rpx;
  overflow: hidden;
  color: #fff;
  background: linear-gradient(135deg, #667eea 0%, #9a7ce8 100%);

  &::before,
  &::after {
    position: absolute;
    content: '';
    border-radius: 50%;
    background: rgba(255, 255, 255, 0.12);
  }

  &::before {
    top: -156rpx;
    right: -92rpx;
    width: 340rpx;
    height: 340rpx;
  }

  &::after {
    bottom: -124rpx;
    left: -68rpx;
    width: 232rpx;
    height: 232rpx;
    background: rgba(255, 255, 255, 0.09);
  }
}

.hero-nav {
  position: relative;
  z-index: 2;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-top: 6rpx;
}

.hero-title {
  display: flex;
  align-items: center;
  gap: 12rpx;
}

.hero-title-text {
  font-size: 38rpx;
  font-weight: 700;
  letter-spacing: 0.6rpx;
}

.hero-sub {
  display: block;
  margin-top: 8rpx;
  font-size: 23rpx;
  color: rgba(255, 255, 255, 0.72);
}

.hero-actions {
  display: flex;
  align-items: center;
  gap: 16rpx;
}

.hero-btn {
  display: inline-flex;
  align-items: center;
  gap: 10rpx;
  height: 60rpx;
  padding: 0 24rpx 0 20rpx;
  border: 1px solid rgba(255, 255, 255, 0.32);
  border-radius: 999rpx;
  background: rgba(255, 255, 255, 0.16);

  &.icon-only {
    justify-content: center;
    width: 60rpx;
    padding: 0;
  }

  &.disabled {
    opacity: 0.5;
  }

  &.spinning {
    animation: message-spin 0.9s linear infinite;
  }
}

.hero-btn-text {
  font-size: 24rpx;
  color: #fff;
}

/* ============ 未读概览 ============ */
.overview {
  position: relative;
  z-index: 5;
  display: flex;
  align-items: center;
  gap: 28rpx;
  margin: -48rpx 32rpx 0;
  padding: 30rpx 32rpx;
  border-radius: 32rpx;
  background: #fff;
  box-shadow: 0 20rpx 52rpx rgba(102, 126, 234, 0.12);
}

.overview-total {
  min-width: 168rpx;
}

.overview-num {
  display: block;
  font-size: 54rpx;
  font-weight: 700;
  line-height: 1.05;
  color: #5b6bdd;
  letter-spacing: -1rpx;
}

.overview-label {
  display: block;
  margin-top: 10rpx;
  font-size: 23rpx;
  color: #939aac;
}

.overview-divider {
  align-self: stretch;
  width: 1px;
  background: #eef0f6;
}

.overview-split {
  display: flex;
  flex: 1;
  gap: 16rpx;
}

.ov-item {
  display: flex;
  flex: 1;
  align-items: center;
  gap: 16rpx;
  min-width: 0;
}

.ov-dot {
  flex: 0 0 auto;
  width: 16rpx;
  height: 16rpx;
  border-radius: 50%;

  &.direct {
    background: linear-gradient(135deg, #667eea, #8b93f6);
    box-shadow: 0 0 0 6rpx rgba(102, 126, 234, 0.12);
  }

  &.broadcast {
    background: linear-gradient(135deg, #9a7ce8, #c1a9f5);
    box-shadow: 0 0 0 6rpx rgba(154, 124, 232, 0.14);
  }
}

.ov-num {
  display: block;
  font-size: 30rpx;
  font-weight: 600;
  line-height: 1.2;
  color: #252a38;
}

.ov-label {
  display: block;
  margin-top: 6rpx;
  font-size: 22rpx;
  color: #939aac;
  white-space: nowrap;
}

/* ============ 下划线 Tab ============ */
.tabs-card {
  margin: 24rpx 32rpx 0;
  padding: 0 8rpx;
  border: 1px solid rgba(102, 126, 234, 0.1);
  border-radius: 28rpx;
  background: #fff;
  box-shadow: 0 4rpx 20rpx rgba(31, 36, 48, 0.03);
}

.tabs {
  display: flex;
}

.tab {
  position: relative;
  display: flex;
  flex: 1;
  align-items: center;
  justify-content: center;
  gap: 12rpx;
  height: 92rpx;

  &.active {
    .tab-label {
      color: #252a38;
      font-weight: 600;
    }

    .tab-underline {
      transform: translateX(-50%) scaleX(1);
    }
  }
}

.tab-label {
  font-size: 27rpx;
  color: #939aac;
}

.tab-count {
  min-width: 32rpx;
  height: 32rpx;
  padding: 0 10rpx;
  border-radius: 999rpx;
  background: rgba(255, 90, 95, 0.1);
  color: #ff5a5f;
  font-size: 20rpx;
  font-weight: 600;
  line-height: 32rpx;
  text-align: center;

  &.zero {
    background: rgba(147, 154, 172, 0.12);
    color: #a2a8ba;
  }
}

.tab-underline {
  position: absolute;
  bottom: 0;
  left: 50%;
  width: 52rpx;
  height: 6rpx;
  border-radius: 6rpx;
  background: linear-gradient(135deg, #667eea 0%, #9a7ce8 100%);
  transform: translateX(-50%) scaleX(0);
  transition: transform 0.22s ease;
}

/* ============ 筛选行 ============ */
.filter-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: 56rpx;
  margin: 24rpx 32rpx 4rpx;
}

.filter-chip {
  display: inline-flex;
  align-items: center;
  gap: 10rpx;
  height: 56rpx;
  padding: 0 24rpx 0 20rpx;
  border: 1px solid rgba(102, 126, 234, 0.1);
  border-radius: 999rpx;
  background: #fff;
  color: #5f6677;

  &.on {
    border-color: rgba(102, 126, 234, 0.42);
    background: rgba(102, 126, 234, 0.09);
    color: #5464dc;
  }
}

.filter-chip-text {
  font-size: 24rpx;
}

.filter-meta {
  margin-left: auto;
  font-size: 22rpx;
  color: #a2a8ba;
}

/* ============ 列表 ============ */
.list-wrap {
  padding-bottom: 20rpx;
}

.list-note {
  display: flex;
  align-items: center;
  gap: 12rpx;
  margin: 20rpx 32rpx 0;
  padding: 18rpx 24rpx;
  border: 1px solid rgba(102, 126, 234, 0.1);
  border-radius: 20rpx;
  background: rgba(102, 126, 234, 0.06);
}

.list-note-text {
  flex: 1;
  font-size: 22rpx;
  line-height: 1.5;
  color: #6b78e0;
}

.group-label {
  display: flex;
  align-items: center;
  gap: 12rpx;
  margin: 32rpx 40rpx 16rpx;
  font-size: 23rpx;
  font-weight: 600;
  color: #9aa0b1;
  letter-spacing: 0.6rpx;

  &::before {
    width: 6rpx;
    height: 20rpx;
    border-radius: 4rpx;
    content: '';
    background: linear-gradient(180deg, #667eea, #9a7ce8);
    opacity: 0.65;
  }
}

.msg-card {
  display: flex;
  gap: 24rpx;
  margin: 0 32rpx 20rpx;
  padding: 26rpx 28rpx;
  border: 1px solid rgba(102, 126, 234, 0.07);
  border-radius: 28rpx;
  background: #fff;
  box-shadow: 0 4rpx 20rpx rgba(31, 36, 48, 0.03);
  transition: transform 0.18s ease;

  &:active {
    transform: scale(0.985);
  }

  &.unread {
    border-color: rgba(102, 126, 234, 0.18);
    box-shadow: 0 12rpx 36rpx rgba(102, 126, 234, 0.08);
  }

  &.recalled {
    background: #f8f9fc;
    border-color: #eef0f6;
    box-shadow: none;

    .msg-title,
    .msg-summary {
      color: #9aa0b1;
    }

    .msg-icon {
      background: rgba(147, 154, 172, 0.12);
      color: #a2a8ba;
    }
  }
}

.msg-icon {
  display: flex;
  flex: 0 0 auto;
  align-items: center;
  justify-content: center;
  width: 76rpx;
  height: 76rpx;
  border-radius: 24rpx;

  &.direct,
  &.delivery {
    background: rgba(102, 126, 234, 0.1);
  }

  &.broadcast {
    background: rgba(154, 124, 232, 0.13);
  }
}

.msg-main {
  flex: 1;
  min-width: 0;
}

.msg-top {
  display: flex;
  align-items: center;
  gap: 10rpx;
}

.msg-title {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  font-size: 28rpx;
  color: #252a38;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.msg-card.unread .msg-title {
  font-weight: 600;
}

.msg-time {
  flex: 0 0 auto;
  font-size: 22rpx;
  color: #a9afbe;
}

.msg-summary {
  display: -webkit-box;
  margin-top: 10rpx;
  overflow: hidden;
  font-size: 25rpx;
  line-height: 1.6;
  color: #7d8497;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.msg-foot {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12rpx;
  margin-top: 16rpx;
}

.foot-spacer {
  flex: 1;
}

.unread-dot {
  width: 14rpx;
  height: 14rpx;
  border-radius: 50%;
  background: linear-gradient(135deg, #ff6b6b, #ff4d6d);
  box-shadow: 0 0 0 6rpx rgba(255, 90, 95, 0.1);
}

.mini-tag {
  display: inline-flex;
  flex: 0 0 auto;
  align-items: center;
  height: 36rpx;
  padding: 0 14rpx;
  border-radius: 10rpx;
  background: rgba(102, 126, 234, 0.08);
  color: #6b78e0;
  font-size: 21rpx;
  white-space: nowrap;

  &.plain {
    background: rgba(147, 154, 172, 0.1);
    color: #9aa0b1;
  }

  &.warn {
    background: rgba(255, 153, 0, 0.1);
    color: #d68a00;
  }
}

.delivery-target {
  display: block;
  margin-top: 10rpx;
  overflow: hidden;
  font-size: 25rpx;
  color: #7d8497;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.delivery-code {
  display: block;
  margin-top: 6rpx;
  overflow: hidden;
  font-family: SFMono-Regular, Menlo, Consolas, 'Liberation Mono', monospace;
  font-size: 21rpx;
  color: #a9afbe;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.delivery-target-label {
  color: #5f6677;
}

.status-tag {
  display: inline-flex;
  flex: 0 0 auto;
  align-items: center;
  height: 36rpx;
  padding: 0 14rpx;
  border-radius: 10rpx;
  font-size: 21rpx;
  white-space: nowrap;

  &.success {
    background: rgba(82, 196, 26, 0.1);
    color: #4a9d1c;
  }

  &.failed {
    background: rgba(255, 90, 95, 0.1);
    color: #e14b50;
  }
}

.empty-wrap {
  padding: 100rpx 0 40rpx;
}

.load-more-area {
  padding: 10rpx 32rpx 20rpx;
}

.load-more-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10rpx;
  height: 76rpx;
  border-radius: 999rpx;
  background: rgba(102, 126, 234, 0.06);
}

.load-more-text {
  font-size: 24rpx;
  color: #6b78e0;
}

/* ============ 骨架屏 ============ */
.skeleton-list {
  padding-top: 20rpx;
}

.sk-card {
  display: flex;
  gap: 24rpx;
  margin: 0 32rpx 20rpx;
  padding: 26rpx 28rpx;
  border-radius: 28rpx;
  background: #fff;
}

.sk-icon {
  flex: 0 0 auto;
  width: 76rpx;
  height: 76rpx;
  border-radius: 24rpx;
  background: #e8ecf5;
  animation: sk-pulse 1.4s ease-in-out infinite;
}

.sk-lines {
  flex: 1;
}

.sk-line {
  height: 20rpx;
  margin-bottom: 16rpx;
  border-radius: 8rpx;
  background: #e8ecf5;
  animation: sk-pulse 1.4s ease-in-out infinite;

  &.w60 {
    width: 60%;
  }

  &.w90 {
    width: 90%;
    height: 18rpx;
  }

  &.w40 {
    width: 40%;
    height: 18rpx;
    margin-bottom: 0;
  }
}

/* ============ 投递详情弹层 ============ */
.delivery-sheet {
  display: flex;
  flex-direction: column;
  background: #f5f7fb;
}

.sheet-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 28rpx 32rpx;
  border-bottom: 1px solid #eef0f6;
  background: #fff;
}

.sheet-title {
  font-size: 30rpx;
  font-weight: 600;
  color: #252a38;
}

.sheet-body {
  box-sizing: border-box;
  height: 56vh;
  padding: 24rpx 32rpx;
  // 阻断滚动链：内部滑到边界时不再带动底层页面
  overscroll-behavior: contain;
  -webkit-overflow-scrolling: touch;
}

.sheet-footer {
  padding: 20rpx 32rpx 32rpx;
  border-top: 1px solid #eef0f6;
  background: #fff;
}

.sheet-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 80rpx;
  border-radius: 20rpx;
  background: #f2f4f9;
  color: #5f6677;
  font-size: 28rpx;
}

.sheet-primary-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 88rpx;
  border-radius: 24rpx;
  background: linear-gradient(135deg, #667eea 0%, #9a7ce8 100%);
  box-shadow: 0 16rpx 36rpx rgba(102, 126, 234, 0.26);
  color: #fff;
  font-size: 28rpx;
  font-weight: 600;
  letter-spacing: 0.6rpx;
}

.message-sheet {
  display: flex;
  flex-direction: column;
  background: #f5f7fb;
}

.sheet-loading {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12rpx;
  padding: 120rpx 0;
}

.sheet-loading-text {
  font-size: 24rpx;
  color: #a2a8ba;
}

.sheet-empty {
  padding: 80rpx 0;
}

.detail-head-card {
  padding: 28rpx;
  border: 1px solid rgba(102, 126, 234, 0.1);
  border-radius: 28rpx;
  background: #fff;
}

.detail-tags {
  display: flex;
  align-items: center;
  gap: 12rpx;
  margin-bottom: 16rpx;
}

.dtag {
  display: inline-flex;
  align-items: center;
  height: 36rpx;
  padding: 0 14rpx;
  border-radius: 10rpx;
  background: rgba(102, 126, 234, 0.1);
  color: #5b6bdd;
  font-size: 21rpx;

  &.broadcast {
    background: rgba(154, 124, 232, 0.13);
    color: #8b6fe0;
  }

  &.read {
    background: rgba(147, 154, 172, 0.12);
    color: #939aac;
  }

  &.warn {
    background: rgba(255, 153, 0, 0.1);
    color: #d68a00;
  }
}

.detail-title {
  display: block;
  font-size: 32rpx;
  font-weight: 600;
  line-height: 1.5;
  color: #252a38;
  word-break: break-all;
}

.detail-code {
  display: block;
  margin-top: 6rpx;
  font-family: SFMono-Regular, Menlo, Consolas, 'Liberation Mono', monospace;
  font-size: 22rpx;
  color: #a2a8ba;
  word-break: break-all;
}

.detail-meta {
  display: flex;
  gap: 24rpx;
  margin-top: 16rpx;
  padding-top: 16rpx;
  border-top: 1px dashed #eef0f6;
  font-size: 22rpx;
  color: #a2a8ba;
}

.kv-card {
  margin-top: 20rpx;
  padding: 8rpx 28rpx;
  border: 1px solid rgba(102, 126, 234, 0.1);
  border-radius: 28rpx;
  background: #fff;
}

.kv-row {
  display: flex;
  gap: 20rpx;
  padding: 18rpx 0;
  border-bottom: 1px dashed #f1f3f8;
  font-size: 24rpx;
  line-height: 1.6;

  &:last-child {
    border-bottom: 0;
  }
}

.kv-label {
  flex: 0 0 168rpx;
  color: #9aa0b1;
}

.kv-value {
  flex: 1;
  min-width: 0;
  color: #3d4354;
  word-break: break-all;

  &.mono {
    font-family: SFMono-Regular, Menlo, Consolas, 'Liberation Mono', monospace;
    font-size: 22rpx;
  }

  &.muted {
    color: #a2a8ba;
  }
}

/* ============ 消息快照 ============ */
.snapshot-section {
  margin-top: 24rpx;
}

.snapshot-section-title {
  display: block;
  margin: 0 4rpx 16rpx;
  font-size: 24rpx;
  font-weight: 600;
  color: #5f6677;
}

.snapshot-card {
  padding: 26rpx 28rpx;
  border: 1px solid rgba(102, 126, 234, 0.1);
  border-radius: 28rpx;
  background: #fff;
}

.snapshot-heading {
  display: block;
  font-size: 28rpx;
  font-weight: 600;
  line-height: 1.5;
  color: #252a38;
  word-break: break-word;
}

.snapshot-text {
  display: block;
  margin-top: 16rpx;
  font-size: 26rpx;
  line-height: 1.8;
  color: #4c5263;
  white-space: pre-wrap;
  word-break: break-word;
}

.snapshot-rich {
  display: block;
  margin-top: 16rpx;
  font-size: 26rpx;
  line-height: 1.8;
  color: #4c5263;
}

.snapshot-state {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12rpx;
  padding: 40rpx 24rpx;
  border: 1px dashed rgba(102, 126, 234, 0.16);
  border-radius: 24rpx;
  background: #fff;
}

.snapshot-state-text {
  font-size: 23rpx;
  color: #a2a8ba;
}

/* ============ 消息详情内容 ============ */
.detail-title.recalled {
  color: #6f7688;
}

.msg-content-card {
  margin-top: 20rpx;
  padding: 28rpx;
  border: 1px solid rgba(102, 126, 234, 0.1);
  border-radius: 28rpx;
  background: #fff;
}

.content-text {
  display: block;
  font-size: 27rpx;
  line-height: 1.9;
  color: #4c5263;
  white-space: pre-wrap;
  word-break: break-word;
}

.content-rich {
  display: block;
  font-size: 27rpx;
  line-height: 1.9;
  color: #4c5263;
}

.recall-banner {
  display: flex;
  align-items: flex-start;
  gap: 14rpx;
  margin-top: 20rpx;
  padding: 20rpx 24rpx;
  border: 1px solid rgba(255, 153, 0, 0.18);
  border-radius: 20rpx;
  background: rgba(255, 153, 0, 0.08);
}

.recall-text {
  flex: 1;
  font-size: 24rpx;
  line-height: 1.6;
  color: #b3791a;
}

.biz-card {
  display: flex;
  align-items: center;
  gap: 20rpx;
  margin-top: 20rpx;
  padding: 24rpx 26rpx;
  border: 1px solid rgba(102, 126, 234, 0.1);
  border-radius: 24rpx;
  background: #fff;

  &:active {
    transform: scale(0.985);
  }
}

.biz-icon {
  display: flex;
  flex: 0 0 auto;
  align-items: center;
  justify-content: center;
  width: 72rpx;
  height: 72rpx;
  border-radius: 22rpx;
  background: rgba(102, 126, 234, 0.09);
}

.biz-main {
  flex: 1;
  min-width: 0;
}

.biz-title {
  display: block;
  font-size: 25rpx;
  font-weight: 600;
  color: #5f6677;
}

.biz-path {
  display: block;
  margin-top: 6rpx;
  overflow: hidden;
  font-size: 22rpx;
  color: #a2a8ba;
  text-overflow: ellipsis;
  white-space: nowrap;
}

@keyframes message-spin {
  to {
    transform: rotate(360deg);
  }
}

@keyframes sk-pulse {
  0%,
  100% {
    opacity: 1;
  }

  50% {
    opacity: 0.55;
  }
}
</style>
