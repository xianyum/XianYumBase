import {
  getChannelAccountPage,
  getEventPage,
  getGroupEvents,
  getGroupMembers,
  getGroupChannels,
  getNotifyGroupPage
} from '@/api/message/center'

/** 编码输入转大写；中文等非法字符保留，由表单规则提示 */
export function toUpperCode(value = '') {
  return String(value).toUpperCase()
}

/** 渠道类型（与后端 MsgChannelTypeEnum 保持一致） */
export const CHANNEL_OPTIONS = [
  { value: 'email', label: '邮件', type: 'primary' },
  { value: 'sms', label: '短信', type: 'success' },
  { value: 'push', label: 'App推送', type: 'warning' },
  { value: 'wechat', label: '企业微信', type: 'info' },
  { value: 'wechat-mp', label: '微信公众号', type: 'info' },
  { value: 'dd-webhook', label: '钉钉群机器人', type: 'danger' },
  { value: 'fs-webhook', label: '飞书群机器人', type: 'danger' },
  { value: 'wechat-webhook', label: '微信群机器人', type: 'danger' },
  { value: 'custom-webhook', label: '自定义Webhook', type: 'danger' }
]

/** 需要指定账号的渠道（与后端校验一致） */
export const ACCOUNT_REQUIRED_CHANNELS = [
  'wechat',
  'wechat-mp',
  'dd-webhook',
  'fs-webhook',
  'wechat-webhook',
  'custom-webhook'
]

export const MEMBER_TYPE_OPTIONS = [
  { value: 'USER', label: 'USER · 系统用户' },
  { value: 'ROLE', label: 'ROLE · 角色' },
  { value: 'ALL', label: 'ALL · 全员' },
  { value: 'TARGET', label: 'TARGET · 渠道目标' }
]

export const CONTENT_FORMAT_OPTIONS = ['TEXT', 'HTML', 'MARKDOWN', 'JSON']

export const STATUS_OPTIONS = [
  { value: 0, label: '启用' },
  { value: 1, label: '禁用' }
]

export const SOURCE_OPTIONS = [
  { value: 'BIZ', label: '业务调用' },
  { value: 'ADMIN', label: '管理端' },
  { value: 'SYSTEM', label: '系统' }
]

export const MSG_TYPE_OPTIONS = [
  { value: 'DIRECT', label: '定向（写扩散）' },
  { value: 'BROADCAST', label: '广播（读扩散）' }
]

/** 渠道账号配置字段定义，secret 字段编辑时留空表示不修改 */
export const ACCOUNT_CONFIG_FIELDS = {
  email: [
    { key: 'smtp', label: 'SMTP 地址', required: true },
    { key: 'port', label: '端口', required: true },
    { key: 'username', label: '账号', required: true },
    { key: 'password', label: '密码/授权码', required: true, secret: true },
    { key: 'from', label: '发件人', required: true },
    { key: 'ssl', label: 'SSL(true/false)' }
  ],
  wechat: [
    { key: 'corpId', label: '企业ID', required: true },
    { key: 'corpSecret', label: '应用密钥', required: true, secret: true },
    { key: 'agentId', label: '应用ID', required: true }
  ],
  'dd-webhook': [
    { key: 'url', label: 'Webhook 地址', required: true },
    { key: 'secret', label: '加签密钥', secret: true }
  ],
  'fs-webhook': [
    { key: 'url', label: 'Webhook 地址', required: true },
    { key: 'secret', label: '加签密钥', secret: true }
  ],
  'wechat-webhook': [{ key: 'url', label: 'Webhook 地址', required: true }],
  'custom-webhook': [
    { key: 'url', label: 'Webhook 地址', required: true },
    { key: 'secret', label: '密钥', secret: true },
    { key: 'method', label: '请求方式' }
  ],
  sms: [
    { key: 'vendor', label: '供应商', required: true },
    { key: 'accessKeyId', label: 'AccessKeyId', required: true },
    { key: 'accessKeySecret', label: 'AccessKeySecret', required: true, secret: true },
    { key: 'signName', label: '签名', required: true },
    { key: 'templateCode', label: '模板号', required: true }
  ],
  push: [
    { key: 'vendor', label: '供应商', required: true },
    { key: 'appId', label: 'AppId', required: true },
    { key: 'appKey', label: 'AppKey', required: true, secret: true },
    { key: 'masterSecret', label: 'MasterSecret', required: true, secret: true }
  ]
}

export function channelLabel(code) {
  return CHANNEL_OPTIONS.find(item => item.value === code)?.label || code || '-'
}

export function channelType(code) {
  return CHANNEL_OPTIONS.find(item => item.value === code)?.type || 'info'
}

export function memberTypeLabel(type) {
  return MEMBER_TYPE_OPTIONS.find(item => item.value === type)?.label || type || '-'
}

export function statusLabel(status) {
  return Number(status) === 0 ? '启用' : '禁用'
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

/**
 * 加载事件 → 通知组绑定关系
 * 后端未提供按事件反查接口，这里按组遍历（组数量有限）。
 */
export async function loadEventGroupBindings(groups) {
  const groupList = groups || (await loadAllGroups())
  const map = {}
  await Promise.all(groupList.map(async group => {
    try {
      const res = await getGroupEvents(group.id)
      ;(res.data || []).forEach(binding => {
        if (!map[binding.eventCode]) {
          map[binding.eventCode] = []
        }
        map[binding.eventCode].push({
          id: binding.groupId,
          name: group.groupName,
          code: group.groupCode
        })
      })
    } catch {
      // 无权限或单组查询失败时不影响其它数据展示
    }
  }))
  return map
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
