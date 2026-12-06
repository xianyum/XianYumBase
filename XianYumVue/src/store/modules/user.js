import { defineStore } from 'pinia'
import { login, logout, getInfo } from '@/api/login'
import { getToken, setToken, removeToken } from '@/utils/auth'
import avatarImg from '@/assets/images/avatar.png'

export const useUserStore = defineStore('user', {
  state: () => ({
    token: getToken(),
    id: undefined,
    name: '',
    nickName: undefined,
    avatar: '',
    introduction: undefined,
    roles: [],
    permissions: []
  }),
  actions: {
    // 登录
    Login(userInfo) {
      const username = (userInfo?.username || '').trim()
      const password = userInfo.password
      const verifyCode = userInfo.verifyCode
      const uuid = userInfo.uuid
      const captchaVerification = userInfo.captchaVerification
      const authCode = userInfo.authCode
      const loginType = userInfo.loginType
      return new Promise((resolve, reject) => {
        login(username, password, verifyCode, uuid, captchaVerification, authCode, loginType).then(res => {
          setToken(res.data.token)
          this.token = res.data.token
          resolve()
        }).catch(error => {
          reject(error)
        })
      })
    },

    // 三方登录
    ThirdLogin(data) {
      return new Promise(resolve => {
        setToken(data.data.token)
        this.token = data.data.token
        resolve()
      })
    },

    // 获取用户信息
    GetInfo() {
      return new Promise((resolve, reject) => {
        getInfo().then(res => {
          const user = res.user
          const avatar = (user.avatar == '' || user.avatar == null) ? avatarImg : user.avatar
          if (user.roles && user.roles.length > 0) { // 验证返回的roles是否是一个非空数组
            this.roles = user.roles
            this.permissions = user.permissions
          } else {
            this.roles = ['ROLE_DEFAULT']
          }
          this.name = user.username
          this.nickName = user.nickName
          this.avatar = avatar
          this.id = user.id
          resolve(res)
        }).catch(error => {
          reject(error)
        })
      })
    },

    // 退出系统
    LogOut() {
      return new Promise((resolve, reject) => {
        logout(this.token).then(() => {
          this.token = ''
          this.roles = []
          this.permissions = []
          removeToken()
          resolve()
        }).catch(error => {
          reject(error)
        })
      })
    },

    // 前端 登出
    FedLogOut() {
      return new Promise(resolve => {
        this.token = ''
        this.roles = []
        this.permissions = []
        removeToken()
        resolve()
      })
    }
  }
})
