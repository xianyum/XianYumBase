<template>
  <div class="panel-group">
    <div
      v-for="item in panels"
      :key="item.key"
      class="stat-card"
      :class="{ 'is-static': item.clickable === false }"
      @click="handleClick(item)"
    >
      <div class="stat-icon" :style="{ color: item.color, backgroundColor: item.background }">
        <svg-icon :icon-class="item.icon" />
      </div>
      <div class="stat-content">
        <div class="stat-label">{{ item.label }}</div>
        <count-to
          :start-val="0"
          :end-val="stats[item.valueKey]"
          :duration="1200"
          separator=","
          class="stat-value"
        />
      </div>
      <el-icon v-if="item.clickable !== false" class="stat-arrow"><ArrowRight /></el-icon>
    </div>
  </div>
</template>

<script>
import { CountTo } from 'vue3-count-to'
import { ArrowRight } from '@element-plus/icons-vue'
import { getMqttFishTotalCount } from '@/api/mqtt/mqttFish'
import { getMessageLogCount } from '@/api/message/monitor'
import { getJobLogCount } from '@/api/job/jobLog'
import { getOperLogCount } from '@/api/monitor/operlog'

export default {
  name: 'PanelGroup',
  components: {
    CountTo,
    ArrowRight
  },
  data() {
    return {
      stats: {
        operLogCount: 0,
        messageLogCount: 0,
        jobLogCount: 0,
        iotReportCount: 0
      },
      panels: [
        {
          key: 'operLog',
          valueKey: 'operLogCount',
          label: '接口访问量',
          icon: 'api',
          color: '#1890ff',
          background: 'rgba(24, 144, 255, 0.1)'
        },
        {
          key: 'messages',
          valueKey: 'messageLogCount',
          label: '消息发送量',
          icon: 'message',
          color: '#13c2c2',
          background: 'rgba(19, 194, 194, 0.1)'
        },
        {
          key: 'job',
          valueKey: 'jobLogCount',
          label: '任务调度量',
          icon: 'job-home-index',
          color: '#722ed1',
          background: 'rgba(114, 46, 209, 0.08)'
        },
        {
          key: 'iot',
          valueKey: 'iotReportCount',
          label: 'IOT上报量',
          icon: 'chart',
          color: '#fa8c16',
          background: 'rgba(250, 140, 22, 0.1)',
          clickable: false
        }
      ]
    }
  },
  created() {
    this.refresh()
  },
  methods: {
    refresh() {
      return Promise.allSettled([
        getMqttFishTotalCount().then(res => {
          this.stats.iotReportCount = Number(res.data) || 0
        }),
        getOperLogCount().then(res => {
          this.stats.operLogCount = Number(res.data) || 0
        }),
        getMessageLogCount().then(res => {
          this.stats.messageLogCount = Number(res.data) || 0
        }),
        getJobLogCount().then(res => {
          this.stats.jobLogCount = Number(res.data) || 0
        })
      ])
    },
    handleClick(item) {
      if (item.clickable === false) {
        return
      }
      this.$emit('handleSetLineChartData', item.key)
    }
  }
}
</script>

<style lang="scss" scoped>
.panel-group {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
  margin-bottom: 16px;
}

.stat-card {
  display: flex;
  align-items: center;
  padding: 20px;
  background: #fff;
  border: 1px solid #edf0f5;
  border-radius: 8px;
  cursor: pointer;
  transition: border-color 0.2s, box-shadow 0.2s, transform 0.2s;

  &:not(.is-static):hover {
    border-color: #cfe3fb;
    box-shadow: 0 4px 12px rgba(24, 144, 255, 0.08);
    transform: translateY(-2px);

    .stat-arrow {
      opacity: 1;
      color: #1890ff;
    }
  }

  &.is-static {
    cursor: default;
  }
}

.stat-icon {
  flex: 0 0 auto;
  width: 46px;
  height: 46px;
  margin-right: 14px;
  border-radius: 10px;
  display: grid;
  place-items: center;

  .svg-icon {
    width: 24px;
    height: 24px;
    vertical-align: 0;
  }
}

.stat-content {
  flex: 1;
  min-width: 0;
}

.stat-label {
  font-size: 13px;
  line-height: 18px;
  color: #8a919f;
}

.stat-value {
  display: block;
  margin-top: 4px;
  font-size: 26px;
  line-height: 32px;
  font-weight: 600;
  color: #1f2329;
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.stat-arrow {
  flex: 0 0 auto;
  margin-left: 8px;
  font-size: 16px;
  color: #c2c8d2;
  opacity: 0;
  transition: opacity 0.2s, color 0.2s;
}

@media (max-width: 1200px) {
  .panel-group {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 640px) {
  .panel-group {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
