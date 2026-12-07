import { defineStore } from 'pinia'
import router, { constantRoutes, dynamicRoutes } from '@/router'
import { getRouters } from '@/api/menu'
import Layout from '@/layout/index'
import ParentView from '@/components/ParentView'
import InnerLink from '@/layout/components/InnerLink'

export const usePermissionStore = defineStore('permission', {
  state: () => ({
    routes: [],
    addRoutes: [],
    defaultRoutes: [],
    topbarRouters: [],
    sidebarRouters: []
  }),
  actions: {
    // 生成路由
    GenerateRoutes() {
      const queryParams = { platformType: 'PC' }
      console.log('queryParams', queryParams)
      return new Promise(resolve => {
        // 向后端请求路由数据
        getRouters(queryParams).then(res => {
          const sdata = JSON.parse(JSON.stringify(res.data))
          const rdata = JSON.parse(JSON.stringify(res.data))
          const sidebarRoutes = filterAsyncRouter(sdata)
          const rewriteRoutes = filterAsyncRouter(rdata, false, true)
          ensureUniqueRouteNames(rewriteRoutes)
          const asyncRoutes = filterDynamicRoutes(dynamicRoutes)
          rewriteRoutes.push({ path: '/:pathMatch(.*)*', redirect: '/404', hidden: true })
          asyncRoutes.forEach(route => router.addRoute(route))
          this.addRoutes = rewriteRoutes
          this.routes = constantRoutes.concat(rewriteRoutes)
          this.sidebarRouters = constantRoutes.concat(sidebarRoutes)
          this.defaultRoutes = sidebarRoutes
          this.topbarRouters = sidebarRoutes
          resolve(rewriteRoutes)
        })
      })
    }
  }
})

// 遍历后台传来的路由字符串，转换为组件对象
function filterAsyncRouter(asyncRouterMap, lastRouter = false, type = false) {
  return asyncRouterMap.filter(route => {
    if (type && route.children) {
      route.children = filterChildren(route.children)
    }
    if (route.component) {
      // Layout ParentView 组件特殊处理
      if (route.component === 'Layout') {
        route.component = Layout
      } else if (route.component === 'ParentView') {
        route.component = ParentView
      } else if (route.component === 'InnerLink') {
        route.component = InnerLink
      } else {
        route.component = loadView(route.component)
      }
    }
    if (route.children != null && route.children && route.children.length) {
      route.children = filterAsyncRouter(route.children, route, type)
    } else {
      delete route['children']
      delete route['redirect']
    }
    return true
  })
}

function filterChildren(childrenMap, lastRouter = false) {
  var children = []
  childrenMap.forEach((el, index) => {
    if (el.children && el.children.length) {
      if (el.component === 'ParentView' && !lastRouter) {
        el.children.forEach(c => {
          c.path = el.path + '/' + c.path
          if (c.children && c.children.length) {
            children = children.concat(filterChildren(c.children, c))
            return
          }
          children.push(c)
        })
        return
      }
    }
    if (lastRouter) {
      el.path = lastRouter.path + '/' + el.path
    }
    children = children.concat(el)
  })
  return children
}

// 后端按「菜单 path 首字母大写」生成路由 name，不同父级下同名菜单（如 server）会生成重复 name。
// Vue Router 中同名路由后注册的会覆盖先注册的，导致部分菜单 404。这里为重复 name 追加序号。
function ensureUniqueRouteNames(routes, used = new Set()) {
  routes.forEach(route => {
    if (route.name) {
      if (used.has(route.name)) {
        let index = 2
        let name = `${route.name}${index}`
        while (used.has(name)) {
          name = `${route.name}${++index}`
        }
        route.name = name
      }
      used.add(route.name)
    }
    if (route.children && route.children.length) {
      ensureUniqueRouteNames(route.children, used)
    }
  })
}

// 动态路由遍历，验证是否具备权限
export function filterDynamicRoutes(routes) {
  const res = []
  routes.forEach(route => {
    res.push(route)
    // 张伟做过更新：去除权限验证
    // if (route.permissions) {
    //   if (auth.hasPermiOr(route.permissions)) {
    //     res.push(route)
    //   }
    // } else if (route.roles) {
    //   if (auth.hasRoleOr(route.roles)) {
    //     res.push(route)
    //   }
    // }
  })
  return res
}

const viewModules = import.meta.glob('/src/views/**/*.vue')

export const loadView = (view) => {
  return viewModules[`/src/views/${view}.vue`]
}

export default usePermissionStore
