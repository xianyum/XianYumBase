import { reactive } from 'vue'

/**
 * 消息中心字典：与 PC 端（XianYumVue）保持一致，全部使用系统字典
 * 渠道 msg_channel_type / 目标类型 msg_target_type / 失败原因 msg_error_code / 消息类型 msg_msg_type
 */
export const messageDictState = reactive({
  channel: {},
  target: {},
  error: {},
  msgType: {}
})

/**
 * 字典数组转 label 映射
 * @param {Array} list 字典项列表
 * @returns {Object} dictValue → dictLabel
 */
function toLabelMap(list) {
  const map = {}
  ;(list || []).forEach((item) => {
    if (item && item.dictValue !== undefined && item.dictValue !== null) {
      map[String(item.dictValue)] = item.dictLabel
    }
  })
  return map
}

/**
 * 写入系统字典：只覆盖本次传入且有数据的字典，避免局部加载清空已有缓存
 * @param {Object} dicts { channel, target, error, msgType }
 */
export function setMessageDicts(dicts = {}) {
  if (Array.isArray(dicts.channel) && dicts.channel.length) {
    messageDictState.channel = toLabelMap(dicts.channel)
  }
  if (Array.isArray(dicts.target) && dicts.target.length) {
    messageDictState.target = toLabelMap(dicts.target)
  }
  if (Array.isArray(dicts.error) && dicts.error.length) {
    messageDictState.error = toLabelMap(dicts.error)
  }
  if (Array.isArray(dicts.msgType) && dicts.msgType.length) {
    messageDictState.msgType = toLabelMap(dicts.msgType)
  }
}

/**
 * 通用字典取值：与 PC 端一致，字典缺失时回退原始编码
 * @param {Object} map 字典映射
 * @param {String} code 字典值
 * @param {String} emptyText 空值展示
 * @returns {String} 字典标签
 */
function getLabel(map, code, emptyText) {
  if (!code) return emptyText
  return map[code] || code
}

/**
 * 获取渠道类型文案
 * @param {String} code 渠道编码
 * @returns {String} 渠道文案
 */
export function getChannelLabel(code) {
  return getLabel(messageDictState.channel, code, '-')
}

/**
 * 获取投递失败原因文案
 * @param {String} code 失败原因码
 * @returns {String} 失败原因文案
 */
export function getErrorCodeLabel(code) {
  return getLabel(messageDictState.error, code, '')
}

/**
 * 获取投递目标类型文案
 * @param {String} code 目标类型
 * @returns {String} 目标类型文案
 */
export function getTargetTypeLabel(code) {
  return getLabel(messageDictState.target, code, '-')
}

/**
 * 获取消息类型文案
 * @param {String} code 消息类型：DIRECT / BROADCAST
 * @returns {String} 消息类型文案
 */
export function getMsgTypeLabel(code) {
  return getLabel(messageDictState.msgType, code, '-')
}

/**
 * 投递目标展示文案：Webhook 地址属于敏感信息，端上不展示
 * @param {Object} item 投递记录
 * @returns {String} 目标展示文案
 */
export function getDeliveryTargetText(item) {
  if (!item) return '-'
  if (item.targetType === 'WEBHOOK') return '不展示'
  if (item.targetType === 'NONE') return getTargetTypeLabel(item.targetType)
  return item.targetMask || '-'
}
