import request from '@/utils/request'

const BASE = '/xym-message/v1'

/* ---------------- 事件定义 ---------------- */
export function getEventPage(params) {
  return request({
    url: `${BASE}/event/getPage`,
    method: 'get',
    params
  })
}

export function getEventById(id) {
  return request({
    url: `${BASE}/event/getById/${id}`,
    method: 'get'
  })
}

export function saveEvent(data) {
  return request({
    url: `${BASE}/event/save`,
    method: 'post',
    data
  })
}

export function updateEvent(data) {
  return request({
    url: `${BASE}/event/update`,
    method: 'put',
    data
  })
}

export function deleteEvent(ids) {
  return request({
    url: `${BASE}/event/delete`,
    method: 'delete',
    data: ids
  })
}

/* ---------------- 渠道模板 ---------------- */
export function getTemplatePage(params) {
  return request({
    url: `${BASE}/template/getPage`,
    method: 'get',
    params
  })
}

export function saveTemplate(data) {
  return request({
    url: `${BASE}/template/save`,
    method: 'post',
    data
  })
}

export function updateTemplate(data) {
  return request({
    url: `${BASE}/template/update`,
    method: 'put',
    data
  })
}

export function deleteTemplate(ids) {
  return request({
    url: `${BASE}/template/delete`,
    method: 'delete',
    data: ids
  })
}

/* ---------------- 通知组 ---------------- */
export function getNotifyGroupPage(params) {
  return request({
    url: `${BASE}/notifyGroup/getPage`,
    method: 'get',
    params
  })
}

export function saveNotifyGroup(data) {
  return request({
    url: `${BASE}/notifyGroup/save`,
    method: 'post',
    data
  })
}

export function updateNotifyGroup(data) {
  return request({
    url: `${BASE}/notifyGroup/update`,
    method: 'put',
    data
  })
}

export function deleteNotifyGroup(ids) {
  return request({
    url: `${BASE}/notifyGroup/delete`,
    method: 'delete',
    data: ids
  })
}

export function getGroupMembers(groupId) {
  return request({
    url: `${BASE}/notifyGroup/member/list`,
    method: 'get',
    params: { groupId }
  })
}

export function saveGroupMember(data) {
  return request({
    url: `${BASE}/notifyGroup/member/save`,
    method: 'post',
    data
  })
}

export function deleteGroupMembers(ids) {
  return request({
    url: `${BASE}/notifyGroup/member/delete`,
    method: 'delete',
    data: ids
  })
}

export function getGroupChannels(groupId) {
  return request({
    url: `${BASE}/notifyGroup/channel/list`,
    method: 'get',
    params: { groupId }
  })
}

export function saveGroupChannel(data) {
  return request({
    url: `${BASE}/notifyGroup/channel/save`,
    method: 'post',
    data
  })
}

export function deleteGroupChannels(ids) {
  return request({
    url: `${BASE}/notifyGroup/channel/delete`,
    method: 'delete',
    data: ids
  })
}

export function getGroupEvents(groupId) {
  return request({
    url: `${BASE}/notifyGroup/event/list`,
    method: 'get',
    params: { groupId }
  })
}

export function saveGroupEvent(data) {
  return request({
    url: `${BASE}/notifyGroup/event/save`,
    method: 'post',
    data
  })
}

export function deleteGroupEvents(ids) {
  return request({
    url: `${BASE}/notifyGroup/event/delete`,
    method: 'delete',
    data: ids
  })
}

/* ---------------- 渠道账号 ---------------- */
export function getChannelAccountPage(params) {
  return request({
    url: `${BASE}/channelAccount/getPage`,
    method: 'get',
    params
  })
}

/** 解密查看渠道账号配置（需 message:channel-account:decrypt 权限） */
export function getChannelAccountConfig(id) {
  return request({
    url: `${BASE}/channelAccount/getConfig/${id}`,
    method: 'get'
  })
}

export function saveChannelAccount(data) {
  return request({
    url: `${BASE}/channelAccount/save`,
    method: 'post',
    data
  })
}

export function updateChannelAccount(data) {
  return request({
    url: `${BASE}/channelAccount/update`,
    method: 'put',
    data
  })
}

export function deleteChannelAccount(ids) {
  return request({
    url: `${BASE}/channelAccount/delete`,
    method: 'delete',
    data: ids
  })
}

/* ---------------- 人工发送 ---------------- */
export function sendManualMessage(data) {
  return request({
    url: `${BASE}/admin/send`,
    method: 'post',
    data
  })
}

/* ---------------- 消息管理 ---------------- */
export function getAdminMessagePage(params) {
  return request({
    url: `${BASE}/admin/message/page`,
    method: 'get',
    params
  })
}

export function getAdminMessageById(id) {
  return request({
    url: `${BASE}/admin/message/${id}`,
    method: 'get'
  })
}

export function getMessageReceiverSummary(id) {
  return request({
    url: `${BASE}/admin/message/${id}/receivers`,
    method: 'get'
  })
}

export function recallAdminMessage(id) {
  return request({
    url: `${BASE}/admin/message/${id}/recall`,
    method: 'post'
  })
}

/* ---------------- 投递记录 ---------------- */
export function getDeliveryPage(params) {
  return request({
    url: `${BASE}/admin/delivery/page`,
    method: 'get',
    params
  })
}

export function retryDelivery(id) {
  return request({
    url: `${BASE}/admin/delivery/retry`,
    method: 'post',
    data: { id }
  })
}

/* ---------------- 我的消息（C端，仅校验登录态） ---------------- */
/** 查询当前用户的未读汇总 */
export function getMyMessageSummary() {
  return request({
    url: `${BASE}/app/message/summary`,
    method: 'get'
  })
}

/** 分页查询当前用户的定向消息（游标为收件记录ID） */
export function getMyMessageInbox(params) {
  return request({
    url: `${BASE}/app/message/inbox`,
    method: 'get',
    params
  })
}

/** 分页查询广播消息（游标为广播序号） */
export function getMyMessageBroadcast(params) {
  return request({
    url: `${BASE}/app/message/broadcast`,
    method: 'get',
    params
  })
}

/** 查询当前用户可查看的消息详情 */
export function getMyMessageDetail(messageId) {
  return request({
    url: `${BASE}/app/message/detail/${messageId}`,
    method: 'get'
  })
}

/** 标记消息已读；type 取值 DIRECT/BROADCAST/ALL，messageIds 为空表示全部 */
export function markMyMessageRead(data) {
  return request({
    url: `${BASE}/app/message/read`,
    method: 'post',
    data
  })
}
