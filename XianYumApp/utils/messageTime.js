/**
 * 解析后端时间：兼容 ISO（2026-12-14T10:24:00）与「YYYY-MM-DD HH:mm:ss」
 * iOS 部分版本无法直接解析「YYYY-MM-DD HH:mm:ss」，解析失败时降级为「/」分隔再试一次
 * @param {String|Date} value 原始时间
 * @returns {Date|null} 解析结果
 */
export function parseMessageTime(value) {
  if (!value) return null
  if (value instanceof Date) return isNaN(value.getTime()) ? null : value
  const text = String(value).trim().replace(' ', 'T')
  let date = new Date(text)
  if (isNaN(date.getTime())) {
    date = new Date(text.replace(/-/g, '/').replace('T', ' '))
  }
  return isNaN(date.getTime()) ? null : date
}

/** 数字补零 */
function pad2(num) {
  return num < 10 ? '0' + num : String(num)
}

/**
 * 计算与当前时间的自然日差值（按本地年月日比较，避免时区与时分秒干扰）
 * @param {Date} date 目标日期
 * @returns {Number} 0-今天 1-昨天 以此类推
 */
function getDayDiff(date) {
  const target = new Date(date.getFullYear(), date.getMonth(), date.getDate()).getTime()
  const now = new Date()
  const today = new Date(now.getFullYear(), now.getMonth(), now.getDate()).getTime()
  return Math.round((today - target) / 86400000)
}

/**
 * 列表时间：今天显示 HH:mm，昨天显示「昨天」，更早显示 MM-DD
 * @param {String} value 原始时间
 * @returns {String} 展示文案
 */
export function formatMessageListTime(value) {
  const date = parseMessageTime(value)
  if (!date) return ''
  const diff = getDayDiff(date)
  if (diff === 0) return pad2(date.getHours()) + ':' + pad2(date.getMinutes())
  if (diff === 1) return '昨天'
  return pad2(date.getMonth() + 1) + '-' + pad2(date.getDate())
}

/**
 * 完整时间：YYYY-MM-DD HH:mm
 * @param {String} value 原始时间
 * @returns {String} 展示文案
 */
export function formatMessageFullTime(value) {
  const date = parseMessageTime(value)
  if (!date) return ''
  return (
    date.getFullYear() +
    '-' + pad2(date.getMonth() + 1) +
    '-' + pad2(date.getDate()) +
    ' ' + pad2(date.getHours()) +
    ':' + pad2(date.getMinutes())
  )
}

/**
 * 日期分组标题：今天 / 昨天 / M月D日
 * @param {Date} date 目标日期
 * @returns {String} 分组标题
 */
export function getMessageDayLabel(date) {
  const diff = getDayDiff(date)
  if (diff === 0) return '今天'
  if (diff === 1) return '昨天'
  return (date.getMonth() + 1) + '月' + date.getDate() + '日'
}

/**
 * 当前时间的 HH:mm，用于「更新于 xx:xx」
 * @returns {String} 时间文案
 */
export function getMessageNowTime() {
  const now = new Date()
  return pad2(now.getHours()) + ':' + pad2(now.getMinutes())
}
