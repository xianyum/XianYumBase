import request from '@/utils/request'

/**
 * 获取未读汇总
 * @returns {Promise} { directUnread, broadcastUnread, total }
 */
export function getMessageSummary() {
  return request({
    url: '/xym-message/v1/app/message/summary',
    method: 'get'
  })
}

/**
 * 分页查询定向消息（cursor 为收件记录 id）
 * @param {Object} params { cursor, size, readFlag }
 * @returns {Promise} { list, nextCursor, hasMore }
 */
export function listInbox(params) {
  return request({
    url: '/xym-message/v1/app/message/inbox',
    method: 'get',
    params
  })
}

/**
 * 分页查询系统公告（cursor 为消息 id，接口不支持 readFlag 过滤）
 * @param {Object} params { cursor, size }
 * @returns {Promise} { list, nextCursor, hasMore }
 */
export function listBroadcast(params) {
  return request({
    url: '/xym-message/v1/app/message/broadcast',
    method: 'get',
    params
  })
}

/**
 * 查询消息详情（接口不会自动标记已读，需另调标记接口）
 * @param {String} messageId 消息ID
 * @returns {Promise} 消息详情
 */
export function getMessageDetail(messageId) {
  return request({
    url: '/xym-message/v1/app/message/detail/' + messageId,
    method: 'get'
  })
}

/**
 * 标记消息已读
 * @param {Object} data { type: 'DIRECT'|'BROADCAST'|'ALL', messageIds: string[] }
 * @returns {Promise} 操作结果
 */
export function markMessageRead(data) {
  return request({
    url: '/xym-message/v1/app/message/read',
    method: 'post',
    data
  })
}

/**
 * 查询投递记录对应的消息快照（管理端消息详情接口，需 message:message:query 权限）
 * @param {String} id 消息ID
 * @returns {Promise} MsgMessageDetailResponse（含 content、contentFormat）
 */
export function getAdminMessageDetail(id) {
  return request({
    url: '/xym-message/v1/admin/message/' + id,
    method: 'get'
  })
}

/**
 * 分页查询投递记录（管理端接口，需 message:delivery:page 权限）
 * @param {Object} query { pageNum, pageSize, status, errorCode, channelType, eventCode, messageId }
 * @returns {Promise} { data: MsgDeliveryResponse[], total }
 */
export function listDelivery(query) {
  return request({
    url: '/xym-message/v1/admin/delivery/page',
    method: 'get',
    params: query
  })
}
