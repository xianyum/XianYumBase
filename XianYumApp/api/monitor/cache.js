import request from '@/utils/request'

/**
 * 查询 Redis 缓存监控信息
 * @returns {Promise} 包含 info、dbSize、commandStats 的响应
 */
export function getCache() {
  return request({
    url: '/xym-extension/v1/cache/getInfo',
    method: 'get'
  })
}
