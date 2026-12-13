import request from '@/utils/request'


export function getMsgStatsOverview() {
  return request({
    url: '/xym-message/v1/stats/overview',
    method: 'get',
  })
}
