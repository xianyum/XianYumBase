import request from '@/utils/request'

// 获取IOT上报的总量
export function getMqttFishTotalCount() {
  return request({
    url: '/xianyum-mqtt/v1/mqttFish/queryTotalCount',
    method: 'get'
  })
}
