import {
  getChannelAccountPage,
  getEventPage,
  getGroupMembers,
  getGroupChannels,
  getNotifyGroupPage
} from '@/api/message/center'
import { getPublicSystemConstant } from '@/api/common/systemConstant'

/** 编码输入转大写；中文等非法字符保留，由表单规则提示 */
export function toUpperCode(value = '') {
  return String(value).toUpperCase()
}

/** 需要指定账号的渠道：来源于系统公共常量 MESSAGE_ACCOUNT_REQUIRED_CHANNELS */
let accountRequiredChannelsCache = null

/**
 * 加载必须绑定渠道账号的渠道列表（常量值为英文逗号分隔的渠道编码）
 */
export async function loadAccountRequiredChannels() {
  if (accountRequiredChannelsCache) return accountRequiredChannelsCache
  try {
    const res = await getPublicSystemConstant('MESSAGE_ACCOUNT_REQUIRED_CHANNELS')
    const value = res.data?.constantValue || ''
    accountRequiredChannelsCache = String(value)
      .split(',')
      .map(item => item.trim())
      .filter(Boolean)
  } catch {
    accountRequiredChannelsCache = []
  }
  return accountRequiredChannelsCache
}

/** 字典数据转下拉选项；numeric 用于 0/1 这类数字键值 */
export function toDictOptions(dictList = [], { numeric = false } = {}) {
  return (dictList || []).map(item => ({
    label: item.label,
    value: numeric ? Number(item.value) : item.value
  }))
}

/** 渠道账号配置字段：来源于系统公共常量 MESSAGE_ACCOUNT_CONFIG_FIELDS */
let accountConfigFieldsCache = null

/**
 * 解析常量值
 * 兼容标准 JSON 与 JS 对象字面量写法（未加引号的键、单引号字符串）
 */
function parseConstantJson(text, fallback) {
  if (!text) return fallback
  try {
    return JSON.parse(text)
  } catch {
    try {
      const normalized = String(text)
        .replace(/([{,]\s*)([A-Za-z_$][\w$]*)\s*:/g, '$1"$2":')
        .replace(/'/g, '"')
      return JSON.parse(normalized)
    } catch {
      return fallback
    }
  }
}

/**
 * 加载渠道账号配置字段
 * 常量结构：{ [channelType]: [{ key, label, required, secret }] }
 */
export async function loadAccountConfigFields() {
  if (accountConfigFieldsCache) return accountConfigFieldsCache
  try {
    const res = await getPublicSystemConstant('MESSAGE_ACCOUNT_CONFIG_FIELDS')
    const parsed = parseConstantJson(res.data?.constantValue, {})
    accountConfigFieldsCache = parsed && typeof parsed === 'object' ? parsed : {}
  } catch {
    accountConfigFieldsCache = {}
  }
  return accountConfigFieldsCache
}

export function parseVariableSchema(schema) {
  if (!schema) return []
  try {
    const list = JSON.parse(schema)
    return Array.isArray(list) ? list : []
  } catch {
    return []
  }
}

export function isAbsoluteUrl(value) {
  return /^https?:\/\//i.test(String(value || ''))
}

export function isRelativeRoute(value) {
  return String(value || '').startsWith('/')
}

/** 通用跳转模板校验：绝对地址，或以 {变量} 开头由变量提供完整地址 */
export function isValidGeneralJump(value) {
  const text = String(value || '')
  return isAbsoluteUrl(text) || /^\{\w+\}/.test(text)
}

/** 仅做 {var} 变量替换，与服务端渲染规则保持一致（不执行表达式） */
export function renderTemplate(template, variables) {
  return String(template || '').replace(/\{(\w+)\}/g, (match, key) => {
    const value = variables ? variables[key] : ''
    return value === undefined || value === null ? '' : String(value)
  })
}

export function prettyJson(value) {
  if (!value) return '无'
  try {
    return JSON.stringify(JSON.parse(value), null, 2)
  } catch {
    return String(value)
  }
}

export function formatDateTime(value) {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 19)
}

/**
 * 判断消息快照正文是否按 HTML 渲染
 * 优先使用 contentFormat；历史数据未记录格式时，按正文是否为完整 HTML 文档兜底
 * @param {string} contentFormat 正文格式快照
 * @param {string} content 正文内容
 * @returns {boolean} true 表示按 HTML 预览
 */
export function isHtmlMessage(contentFormat, content = '') {
  if (String(contentFormat || '').toUpperCase() === 'HTML') return true
  const text = String(content || '').trim()
  if (!text.startsWith('<')) return false
  return /^<(!doctype|html|body|div|p|h[1-6]|table|ul|ol|section|article)\b/i.test(text)
    && /<\/[a-z][^>]*>\s*$/i.test(text)
}

/** 解析逗号/换行分隔的用户ID，始终按字符串处理 */
export function parseIdList(text) {
  return [...new Set(
    String(text || '')
      .split(/[,，;；\s]+/)
      .map(item => item.trim())
      .filter(Boolean)
  )]
}

/** 查询全部事件（配置页下拉/绑定用，非列表分页场景） */
export async function loadAllEvents() {
  const res = await getEventPage({ pageNum: 1, pageSize: 1000 })
  return res.data || []
}

/** 查询全部通知组 */
export async function loadAllGroups() {
  const res = await getNotifyGroupPage({ pageNum: 1, pageSize: 1000 })
  return res.data || []
}

/** 查询全部渠道账号 */
export async function loadAllAccounts() {
  const res = await getChannelAccountPage({ pageNum: 1, pageSize: 1000 })
  return res.data || []
}

/** 查询通知组成员与渠道 */
export async function loadGroupDetail(groupId) {
  const [memberRes, channelRes] = await Promise.all([
    getGroupMembers(groupId),
    getGroupChannels(groupId)
  ])
  return {
    members: memberRes.data || [],
    channels: channelRes.data || []
  }
}
