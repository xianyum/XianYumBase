import request from '@/utils/request'

// 分页查询调度日志
export function listJobLog(query) {
  return request({
    url: '/xym-sheduler/v1/jobLog/getPage',
    method: 'get',
    params: query
  })
}

// 查询调度日志详情（含执行日志）
export function getJobLog(id) {
  return request({
    url: '/xym-sheduler/v1/jobLog/getById/' + id,
    method: 'get'
  })
}

// 删除调度日志
export function delJobLog(ids) {
  const logIds = Array.isArray(ids) ? ids : [ids]
  return request({
    url: '/xym-sheduler/v1/jobLog/delete',
    method: 'delete',
    data: logIds
  })
}

// 清空调度日志
export function cleanJobLog() {
  return request({
    url: '/xym-sheduler/v1/jobLog/truncateLog',
    method: 'delete'
  })
}

export function getJobLogCount() {
  return request({
    url: '/xym-sheduler/v1/jobLog/getJobLogCount',
    method: 'get'
  })
}

// 统计调度日志执行成功 / 失败数量
export function getJobLogStatusCount(query) {
  return request({
    url: '/xym-sheduler/v1/jobLog/getStatusCount',
    method: 'get',
    params: query
  })
}
