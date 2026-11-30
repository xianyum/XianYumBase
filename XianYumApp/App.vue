<script>
  import config from './config'
  import { getToken } from '@/utils/auth'

  export default {
    // Vue3 需显式声明 globalData，供 getApp().globalData 读取
    globalData: {
      config: null
    },
    onLaunch: function() {
      this.initApp()
    },
    methods: {
      // 初始化应用
      initApp() {
        // 初始化应用配置
        this.initConfig()
        // 检查用户登录状态
        this.checkLogin()
      },
      initConfig() {
        this.globalData.config = config
      },
      checkLogin() {
        if (!getToken()) {
          this.$tab.reLaunch('/pages/login') 
        }
      }
    }
  }
</script>

<style lang="scss">
  /* 注意：uni-app 会把 uni.scss 注入到样式块最前面，
     这里不能用 @use（会触发 "@use rules must be written before any other rules"），改用 @import */
  @import '@/uni_modules/wot-ui/styles/theme/index.scss';
  /* 项目主题覆盖：蓝紫主色 */
  @import '@/static/scss/wot-theme.scss';

  @import '@/static/scss/index.scss';
</style>
