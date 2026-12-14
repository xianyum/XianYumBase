<template>
  <view class="detail-page">
    <view v-if="loading" class="page-loading">
      <wd-loading size="64rpx" color="#667eea" />
    </view>

    <block v-else>
      <view v-if="detail.id" class="detail-content">
        <!-- 标题区 -->
        <view class="head-card">
          <view class="detail-tags">
            <text class="dtag" :class="detail.msgType === 'BROADCAST' ? 'broadcast' : 'direct'">
              {{ getMsgTypeLabel(detail.msgType) }}
            </text>
            <text v-if="detail.recalled" class="dtag warn">已撤回</text>
            <text v-else class="dtag read">已读</text>
          </view>
          <text class="detail-title" :class="{ recalled: detail.recalled }">{{ detail.title }}</text>
          <view class="detail-meta">
            <text class="meta-item">{{ formatMessageFullTime(detail.createTime) }}</text>
          </view>
        </view>

        <!-- 撤回提示 -->
        <view v-if="detail.recalled" class="recall-banner">
          <wd-icon name="info-circle" size="15px" color="#b3791a" />
          <text class="recall-text">该消息已被发送方撤回，正文与关联内容均不可查看。</text>
        </view>

        <!-- 正文 -->
        <view v-else class="content-card">
          <rich-text v-if="isHtmlContent" class="content-rich" :nodes="detail.content" />
          <text v-else class="content-text">{{ detail.content || detail.summary || '暂无正文' }}</text>
        </view>

        <!-- 关联业务入口 -->
        <view v-if="detail.jumpPath && !detail.recalled" class="biz-card" @tap="handleJump">
          <view class="biz-icon">
            <wd-icon name="link" size="18px" color="#667eea" />
          </view>
          <view class="biz-main">
            <text class="biz-title">关联内容</text>
            <text class="biz-path">{{ detail.jumpPath }}</text>
          </view>
          <wd-icon name="right" size="15px" color="#c3c8d6" />
        </view>
      </view>

      <view v-else class="empty-wrap">
        <wd-empty tip="消息不存在或已被删除" />
      </view>
    </block>

    <!-- 底部操作：撤回或已加载失败时不展示 -->
    <view v-if="detail.jumpPath && !detail.recalled" class="action-bar">
      <view class="action-btn" @tap="handleJump">查看关联内容</view>
    </view>

    <wd-toast />
  </view>
</template>

<script setup>
import { ref, computed, getCurrentInstance } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { getMessageDetail, markMessageRead } from '@/api/message/appMessage'
import { syncMessageBadge } from '@/utils/messageBadge'
import { formatMessageFullTime } from '@/utils/messageTime'
import { getMsgTypeLabel, setMessageDicts } from '@/utils/messageDict'
import { getDictData } from '@/utils/dict'
import { useToast } from '@/uni_modules/wot-ui/components/wd-toast'

const { proxy } = getCurrentInstance()
const toast = useToast()

// tabBar 页面：必须用 switchTab 跳转，其余页面用 navigateTo
const TAB_PAGES = ['/pages/index', '/pages/work/index', '/pages/message/index', '/pages/mine/index']

const loading = ref(true)
const detail = ref({})
const messageId = ref('')

/** 正文是否为 HTML，兼容后端纯文本与富文本两种格式 */
const isHtmlContent = computed(() => /<[a-z][\s\S]*>/i.test(String(detail.value.content || '')))

/** 进入详情后标记已读，并通知列表页同步已读态与角标 */
const handleAutoRead = async () => {
  const item = detail.value
  if (!item || item.recalled || item.readFlag === 1) return
  try {
    const res = await markMessageRead({ type: item.msgType || 'DIRECT', messageIds: [item.id] })
    if (res && res.code === 200) {
      item.readFlag = 1
      // 详情接口不会自动标记已读，这里主动同步列表与 tabBar 角标
      uni.$emit('message:read', { messageId: item.id })
      syncMessageBadge()
    }
  } catch (e) {
    // 异常提示已由 request 拦截器统一处理
  }
}

/** 加载消息详情 */
const loadDetail = async () => {
  loading.value = true
  try {
    const res = await getMessageDetail(messageId.value)
    if (res && res.code === 200 && res.data) {
      detail.value = res.data
      handleAutoRead()
    }
  } finally {
    loading.value = false
  }
}

/** 跳转关联页面：tabBar 页面走 switchTab，其余走 navigateTo */
const handleJump = () => {
  const rawPath = detail.value.jumpPath
  if (!rawPath) return
  if (/^https?:/i.test(rawPath)) {
    toast.info('暂不支持打开外部链接')
    return
  }
  // 后端配置可能省略前导斜杠，这里统一补齐
  const path = rawPath.charAt(0) === '/' ? rawPath : '/' + rawPath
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

/** 加载消息类型字典，缺失时标签回退原始编码 */
const loadMessageDicts = async () => {
  try {
    const dicts = await getDictData(['msg_msg_type'])
    setMessageDicts({ msgType: dicts.msg_msg_type })
  } catch (e) {
    // 字典加载失败不影响详情展示
  }
}

onLoad((options) => {
  proxy.$setPageTitle('消息详情')
  loadMessageDicts()
  const rawId = options.messageId || ''
  try {
    messageId.value = rawId ? decodeURIComponent(rawId) : ''
  } catch (e) {
    messageId.value = rawId
  }
  if (!messageId.value) {
    loading.value = false
    toast.info('消息ID缺失')
    return
  }
  loadDetail()
})
</script>

<style lang="scss" scoped>
.detail-page {
  box-sizing: border-box;
  min-height: 100vh;
  padding: 24rpx 32rpx 180rpx;
  background: #f5f7fb;
}

.page-loading {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 200rpx 0;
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
  font-size: 21rpx;

  &.direct {
    background: rgba(102, 126, 234, 0.1);
    color: #5b6bdd;
  }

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

.head-card {
  padding: 30rpx 28rpx;
  border: 1px solid rgba(102, 126, 234, 0.1);
  border-radius: 28rpx;
  background: #fff;
  box-shadow: 0 4rpx 20rpx rgba(31, 36, 48, 0.03);
}

.detail-title {
  display: block;
  font-size: 34rpx;
  font-weight: 700;
  line-height: 1.5;
  color: #252a38;
  word-break: break-word;

  &.recalled {
    color: #6f7688;
  }
}

.detail-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 24rpx;
  margin-top: 18rpx;
  padding-top: 18rpx;
  border-top: 1px dashed #eef0f6;
  font-size: 22rpx;
  color: #a2a8ba;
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

.content-card {
  margin-top: 20rpx;
  padding: 28rpx;
  border: 1px solid rgba(102, 126, 234, 0.1);
  border-radius: 28rpx;
  background: #fff;
  box-shadow: 0 4rpx 20rpx rgba(31, 36, 48, 0.03);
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
  font-size: 27rpx;
  line-height: 1.9;
  color: #4c5263;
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
  box-shadow: 0 4rpx 20rpx rgba(31, 36, 48, 0.03);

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

.empty-wrap {
  padding: 200rpx 0;
}

.action-bar {
  position: fixed;
  right: 0;
  bottom: 0;
  left: 0;
  padding: 18rpx 32rpx;
  padding-bottom: calc(18rpx + env(safe-area-inset-bottom));
  border-top: 1px solid #eef0f6;
  background: #fff;
}

.action-btn {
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
</style>
