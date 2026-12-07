<template>
  <div class="dashboard-container">
    <div class="dashboard-header">
      <div class="greeting">
        <h2>{{ greeting }}，{{ nickname }}</h2>
        <p>{{ todayText }}</p>
      </div>
      <div class="header-actions">
        <span v-if="updatedAt" class="updated-at">数据更新于 {{ updatedAt }}</span>
        <el-button :icon="Refresh" :loading="refreshing" size="small" circle @click="refreshAll" />
      </div>
    </div>

    <panel-group ref="panelGroup" @handleSetLineChartData="handleSetLineChartData" />

    <el-row :gutter="16" class="dashboard-row">
      <el-col :xs="24" :lg="16">
        <section class="dashboard-card">
          <header class="card-header">
            <div>
              <h3>接口访问趋势</h3>
              <p>按时间统计的接口调用次数</p>
            </div>
          </header>
          <line-chart v-if="lineChartData.xData.length" :chart-data="lineChartData" height="340px" />
          <div v-else class="card-empty card-empty--chart">暂无访问数据</div>
        </section>
      </el-col>
      <el-col :xs="24" :lg="8">
        <section class="dashboard-card">
          <header class="card-header">
            <div>
              <h3>消息类型分布</h3>
              <p>各消息渠道累计发送量占比</p>
            </div>
            <el-button link type="primary" size="small" @click="go('/message/message-monitor')">查看全部</el-button>
          </header>
          <pie-chart :data="messagePieData" height="200px" />
        </section>
      </el-col>
    </el-row>

    <el-row :gutter="16" class="dashboard-row">
      <el-col :span="24">
        <section class="dashboard-card">
          <header class="card-header">
            <div>
              <h3>快捷入口</h3>
              <p>根据当前账号的菜单权限自动生成</p>
            </div>
          </header>
          <div v-if="quickLinks.length" class="quick-grid">
            <div
              v-for="link in quickLinks"
              :key="link.path"
              class="quick-item"
              @click="go(link.path)"
            >
              <span class="quick-icon">
                <svg-icon :icon-class="link.icon" />
              </span>
              <span class="quick-title" :title="link.title">{{ link.title }}</span>
            </div>
          </div>
          <div v-else class="card-empty">暂无可用入口</div>
        </section>
      </el-col>
    </el-row>
  </div>
</template>

<script>
import PanelGroup from '@/views/dashboard/PanelGroup'
import LineChart from '@/views/dashboard/LineChart'
import PieChart from '@/views/dashboard/PieChart'
import { getLogVisitCountCharts } from '@/api/monitor/operlog'
import { getMessageTypeList } from '@/api/message/messageTypeConfig'
import { useUserStore } from '@/store/modules/user'
import { usePermissionStore } from '@/store/modules/permission'
import { Refresh } from '@element-plus/icons-vue'
import { resolve as resolvePath } from '@/utils/path'
import { isExternal } from '@/utils/validate'

// 指标卡片点击后跳转的页面
const PANEL_ROUTES = {
  operLog: '/monitor/operlog',
  messages: '/message/message-monitor',
  job: '/job/log'
}

const WEEK_DAYS = ['星期日', '星期一', '星期二', '星期三', '星期四', '星期五', '星期六']

export default {
  name: 'DashboardAdmin',
  components: {
    PanelGroup,
    LineChart,
    PieChart
  },
  data() {
    return {
      Refresh,
      refreshing: false,
      updatedAt: '',
      lineChartData: {
        title: '接口访问量',
        xData: [],
        yData: []
      },
      messageTypeList: []
    }
  },
  computed: {
    nickname() {
      const userStore = useUserStore()
      return userStore.nickName || userStore.name || '朋友'
    },
    greeting() {
      const hour = new Date().getHours()
      if (hour < 6) return '凌晨好'
      if (hour < 9) return '早上好'
      if (hour < 12) return '上午好'
      if (hour < 14) return '中午好'
      if (hour < 18) return '下午好'
      return '晚上好'
    },
    todayText() {
      const now = new Date()
      return `${now.getFullYear()}年${now.getMonth() + 1}月${now.getDate()}日 ${WEEK_DAYS[now.getDay()]}`
    },
    messagePieData() {
      return this.messageTypeList
        .filter(item => item.echartsTag === 1)
        .map(item => ({
          name: item.description || '未命名类型',
          value: Number(item.sendCount) || 0
        }))
        .filter(item => item.value > 0)
    },
    quickLinks() {
      const routes = usePermissionStore().defaultRoutes || []
      const links = []
      const walk = (items, basePath = '') => {
        (items || []).forEach(item => {
          if (!item || item.hidden) {
            return
          }
          const fullPath = resolvePath(basePath, item.path || '')
          const children = (item.children || []).filter(child => child && !child.hidden)
          if (children.length) {
            walk(children, fullPath)
          } else if (item.meta && item.meta.title && !/[:*]/.test(item.path || '')) {
            links.push({
              title: item.meta.title,
              icon: item.meta.icon || 'dashboard',
              path: fullPath.charAt(0) === '/' ? fullPath : '/' + fullPath
            })
          }
        })
      }
      walk(routes)
      return links
        .filter(link => link.path !== '/index' && !isExternal(link.path))
        .slice(0, 8)
    }
  },
  created() {
    Promise.allSettled([this.loadTrend(), this.loadMessageTypes()]).then(() => {
      this.updatedAt = this.currentTime()
    })
  },
  methods: {
    loadTrend() {
      return getLogVisitCountCharts()
        .then(res => {
          const list = Array.isArray(res.data) ? res.data.slice(-14) : []
          this.lineChartData.xData = list.map(item => item.time)
          this.lineChartData.yData = list.map(item => Number(item.visitCount) || 0)
        })
        .catch(() => {})
    },
    loadMessageTypes() {
      return getMessageTypeList()
        .then(res => {
          this.messageTypeList = Array.isArray(res.data) ? res.data : []
        })
        .catch(() => {})
    },
    refreshAll() {
      this.refreshing = true
      const tasks = [this.loadTrend(), this.loadMessageTypes()]
      if (this.$refs.panelGroup) {
        tasks.push(this.$refs.panelGroup.refresh())
      }
      Promise.allSettled(tasks).then(() => {
        this.updatedAt = this.currentTime()
        this.refreshing = false
      })
    },
    currentTime() {
      const now = new Date()
      const pad = value => String(value).padStart(2, '0')
      return `${pad(now.getHours())}:${pad(now.getMinutes())}:${pad(now.getSeconds())}`
    },
    go(path) {
      if (!path) {
        return
      }
      if (isExternal(path)) {
        window.open(path, '_blank')
        return
      }
      this.$router.push(path).catch(() => {})
    },
    handleSetLineChartData(type) {
      this.go(PANEL_ROUTES[type])
    }
  }
}
</script>

<style lang="scss" scoped>
.dashboard-container {
  min-height: calc(100vh - 84px);
  padding: 20px;
  background-color: #f5f7fa;
  box-sizing: border-box;
}

.dashboard-header {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  margin-bottom: 16px;

  .greeting {
    h2 {
      margin: 0;
      font-size: 20px;
      line-height: 28px;
      font-weight: 600;
      color: #1f2329;
    }

    p {
      margin: 4px 0 0;
      font-size: 12px;
      color: #8a919f;
    }
  }
}

.header-actions {
  display: flex;
  align-items: center;

  .updated-at {
    margin-right: 12px;
    font-size: 12px;
    color: #9aa3af;
  }
}

.dashboard-row {
  margin-bottom: 16px;

  &:last-child {
    margin-bottom: 0;
  }
}

.dashboard-card {
  box-sizing: border-box;
  height: 100%;
  padding: 18px 20px 20px;
  background: #fff;
  border: 1px solid #edf0f5;
  border-radius: 8px;
}

.card-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 12px;

  h3 {
    margin: 0;
    font-size: 15px;
    line-height: 22px;
    font-weight: 600;
    color: #1f2329;
  }

  p {
    margin: 2px 0 0;
    font-size: 12px;
    color: #8a919f;
  }
}

.card-empty {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 120px;
  font-size: 12px;
  color: #b0b7c3;
}

.card-empty--chart {
  min-height: 340px;
}

.quick-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(140px, 1fr));
  gap: 10px;
}

.quick-item {
  display: flex;
  align-items: center;
  padding: 12px 14px;
  border: 1px solid #eef1f5;
  border-radius: 8px;
  cursor: pointer;
  transition: border-color 0.2s, background-color 0.2s;

  &:hover {
    border-color: #cfe3fb;
    background-color: #f5faff;

    .quick-icon {
      color: #1890ff;
      background-color: #e6f2ff;
    }

    .quick-title {
      color: #1890ff;
    }
  }
}

.quick-icon {
  flex: 0 0 auto;
  width: 32px;
  height: 32px;
  margin-right: 10px;
  border-radius: 8px;
  display: grid;
  place-items: center;
  color: #5a6b85;
  background-color: #f2f6fc;
  transition: color 0.2s, background-color 0.2s;

  .svg-icon {
    width: 18px;
    height: 18px;
    vertical-align: 0;
  }
}

.quick-title {
  flex: 1;
  min-width: 0;
  font-size: 13px;
  color: #3d4a5c;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  transition: color 0.2s;
}

@media (max-width: 992px) {
  .dashboard-container {
    padding: 12px;
  }

  .dashboard-row {
    margin-bottom: 12px;
  }
}
</style>
