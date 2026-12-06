import router from './router'
import { ElMessage } from 'element-plus'
import NProgress from 'nprogress'
import 'nprogress/nprogress.css'
import { getToken, setToken } from '@/utils/auth'
import { isRelogin } from '@/utils/request'
import { useUserStore } from '@/store/modules/user'
import { usePermissionStore } from '@/store/modules/permission'
import { useSettingsStore } from '@/store/modules/settings'

NProgress.configure({ showSpinner: false })

const whiteList = ['/login', '/register', '/thirdLogin', '/messageDetail', '/gold']

router.beforeEach((to, from, next) => {
  NProgress.start()
  // 从url中获取参数
  const access_token = to.query.access_token
  if (access_token) {
    setToken(access_token)
    const query = { ...to.query }
    delete query.access_token
    next({ path: to.path, query, replace: true })
    NProgress.done()
    return
  }

  const userStore = useUserStore()
  const permissionStore = usePermissionStore()
  const settingsStore = useSettingsStore()

  if (getToken()) {
    if (to.meta.title) {
      settingsStore.setTitle(to.meta.title)
    }
    /* has token*/
    if (to.path === '/login') {
      next({ path: '/' })
      NProgress.done()
    } else {
      if (userStore.roles.length === 0) {
        isRelogin.show = true
        // 用户信息与动态路由互不依赖，并行请求，缩短登录后到首屏的等待时间
        Promise.all([userStore.GetInfo(), permissionStore.GenerateRoutes()])
          .then(([, accessRoutes]) => {
            isRelogin.show = false
            accessRoutes.forEach(route => router.addRoute(route)) // 动态添加可访问路由表
            next({ ...to, replace: true }) // hack方法 确保已添加完成
          })
          .catch(err => {
            userStore.FedLogOut().then(() => {
              ElMessage.error(err.message || err)
              next({ path: '/login' })
            })
          })
      } else {
        next()
      }
    }
  } else {
    // 没有token
    if (whiteList.indexOf(to.path) !== -1) {
      // 在免登录白名单，直接进入
      next()
    } else {
      next(`/login?redirect=${encodeURIComponent(to.fullPath)}`) // 否则全部重定向到登录页
      NProgress.done()
    }
  }
})

router.afterEach(() => {
  NProgress.done()
})
