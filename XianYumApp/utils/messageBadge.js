import { getMessageSummary } from '@/api/message/appMessage'

// 消息 Tab 在 tabBar 中的下标：首页 0 / 工作台 1 / 消息 2 / 我的 3
export const MESSAGE_TAB_INDEX = 2

/**
 * 未读数格式化：超过 99 显示 99+
 * @param {Number|String} total 未读总数
 * @returns {String} 角标文案，0 时返回空字符串
 */
export function formatMessageBadge(total) {
  const num = Number(total)
  if (!num || num <= 0) return ''
  return num > 99 ? '99+' : String(num)
}

/**
 * 同步消息 Tab 角标
 * @param {Number} total 未读总数
 */
export function setMessageBadge(total) {
  const text = formatMessageBadge(total)
  if (!text) {
    uni.removeTabBarBadge({ index: MESSAGE_TAB_INDEX, fail: () => {} })
    return
  }
  uni.setTabBarBadge({ index: MESSAGE_TAB_INDEX, text, fail: () => {} })
}

/**
 * 拉取未读汇总并同步角标，失败时静默（不阻塞页面主流程）
 * @returns {Promise<Object|null>} 未读汇总
 */
export async function syncMessageBadge() {
  try {
    const res = await getMessageSummary()
    if (res && res.code === 200 && res.data) {
      setMessageBadge(res.data.total)
      return res.data
    }
  } catch (e) {
    // 角标同步失败不影响列表展示
  }
  return null
}
