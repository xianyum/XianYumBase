import store from '@/store'
import appConfig from '@/config'
import { getToken } from '@/utils/auth'
import errorCode from '@/utils/errorCode'
import { showErrorToast, showConfirm, tansParams } from '@/utils/common'

let timeout = 10000
const baseUrl = appConfig.baseUrl

const upload = config => {
  // 是否需要设置 token
  const isToken = (config.headers || {}).isToken === false
  config.header = config.header || {}
  // 公共请求头：客户端类型固定标识
  config.header['X-Client-Type'] = appConfig.clientType
  if (getToken() && !isToken) {
    config.header['Authorization'] = 'Bearer ' + getToken()
  }
  // get请求映射params参数
  if (config.params) {
    let url = config.url + '?' + tansParams(config.params)
    url = url.slice(0, -1)
    config.url = url
  }
  return new Promise((resolve, reject) => {
      uni.uploadFile({
        timeout: config.timeout || timeout,
        url: baseUrl + config.url,
        filePath: config.filePath,
        name: config.name || 'file',
        header: config.header,
        formData: config.formData,
        success: (res) => {
          let result = JSON.parse(res.data)
          const code = result.code || 200
          const msg = errorCode[code] || result.msg || errorCode['default']
          if (code === 200) {
            resolve(result)
          } else if (code == 401) {
            showConfirm("登录状态已过期，您可以继续留在该页面，或者重新登录?").then(res => {
              if (res.confirm) {
                store.dispatch('FedLogOut').then(res => {
                  uni.reLaunch({ url: '/pages/login' })
                })
              }
            })
            reject('无效的会话，或者会话已过期，请重新登录。')
          } else if (code === 500) {
            showErrorToast(msg)
            reject('500')
          } else if (code !== 200) {
            showErrorToast(msg)
            reject(code)
          }
        },
        fail: (error) => {
          let message = (error && (error.message || error.errMsg)) || '上传失败'
          if (message == 'Network Error') {
            message = '后端接口连接异常'
          } else if (message.includes('timeout')) {
            message = '系统接口请求超时'
          } else if (message.includes('Request failed with status code')) {
            message = '系统接口' + message.substr(message.length - 3) + '异常'
          }
          showErrorToast(message)
          reject(error)
        }
      })
  })
}

export default upload