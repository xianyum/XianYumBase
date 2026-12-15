import request from '@/utils/request'

/**
 * 获取路由列表（客户端类型由公共请求头 X-Client-Type 传递）
 * @returns {Promise} 返回请求Promise对象
 */
export const getRouters = () => {
  return request({
    url: '/xym-system/v1/menu/nav',
    method: 'get'
  })
}


// 菜单点击埋点上报接口
export function reportMenuClick(data) {
  return request({
    url: '/xym-system/v1/menu/click',
    method: 'post',
    data: data
  });
}


// 菜单点击埋点上报接口
export function getMenuClickRank() {
  return request({
    url: '/xym-system/v1/menu/rank',
    method: 'get'
  });
}