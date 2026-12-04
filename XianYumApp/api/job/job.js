import request from '@/utils/request'

// 分页查询定时任务
export function listJob(query) {
  return request({
    url: '/xym-sheduler/v1/job/getPage',
    method: 'get',
    params: query
  })
}

// 查询定时任务详细
export function getJob(jobId) {
  return request({
    url: '/xym-sheduler/v1/job/getById/' + jobId,
    method: 'get'
  })
}

// 新增定时任务
export function addJob(data) {
  return request({
    url: '/xym-sheduler/v1/job/save',
    method: 'post',
    data: data
  })
}

// 修改定时任务
export function updateJob(data) {
  return request({
    url: '/xym-sheduler/v1/job/update',
    method: 'put',
    data: data
  })
}

// 删除定时任务
export function delJob(ids) {
  const jobIds = Array.isArray(ids) ? ids : [ids]
  return request({
    url: '/xym-sheduler/v1/job/delete',
    method: 'delete',
    data: jobIds
  })
}

// 修改任务状态（0 正常 / 1 暂停）
export function changeJobStatus(data) {
  return request({
    url: '/xym-sheduler/v1/job/changeStatus',
    method: 'put',
    data: data
  })
}

// 立即执行一次
export function runJob(jobId) {
  return request({
    url: '/xym-sheduler/v1/job/runOnce',
    method: 'put',
    data: { jobId: jobId }
  })
}
