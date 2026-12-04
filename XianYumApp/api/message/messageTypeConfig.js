import request from '@/utils/request'

// 获取消息类型列表（告警通知）
export function getMessageTypeList() {
  return request({
    url: '/xym-message/v1/messageTypeConfig/getList',
    method: 'get'
  })
}
