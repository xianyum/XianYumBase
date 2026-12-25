<script>
  import config from './config'

  // globalData 是 uni-app 应用实例的约定字段，getApp().globalData 依赖它；
  // 组合式 API 脚本内无法声明组件选项，故只在此普通脚本块中保留 globalData
  export default {
    globalData: {
      config
    }
  }
</script>

<script setup>
  import { onLaunch, onShow } from '@dcloudio/uni-app'
  import { getToken } from '@/utils/auth'
  import { syncMessageBadge } from '@/utils/messageBadge'

  onLaunch(() => {
    // 入口页为首页，未登录时在启动阶段切到登录页；已登录直接渲染首页，避免多余的一次页面重建
    if (!getToken()) {
      uni.reLaunch({ url: '/pages/login' })
    }
  })

  onShow(() => {
    // 应用回到前台时同步消息角标，未登录不请求，避免与登录跳转冲突
    if (getToken()) {
      syncMessageBadge()
    }
  })
</script>

<style lang="scss">
  /* 注意：uni-app 会把 uni.scss 注入到样式块最前面，
     这里不能用 @use（会触发 "@use rules must be written before any other rules"），改用 @import */
  @import '@/uni_modules/wot-ui/styles/theme/index.scss';
  /* 项目主题覆盖：蓝紫主色 */
  @import '@/static/scss/wot-theme.scss';

  @import '@/static/scss/index.scss';
</style>
