<template>
  <div class="msg-pie">
    <div class="msg-pie__canvas">
      <div ref="canvas" :style="{ height: height, width: '100%' }" />
      <div v-if="total > 0" class="msg-pie__total">
        <strong>{{ formatNumber(total) }}</strong>
        <span>总发送量</span>
      </div>
      <div v-else class="msg-pie__empty">暂无数据</div>
    </div>
    <ul class="msg-pie__legend">
      <li v-for="(item, index) in list" :key="item.name">
        <span class="dot" :style="{ backgroundColor: colorOf(index) }" />
        <span class="name" :title="item.name">{{ item.name }}</span>
        <span class="value">{{ formatNumber(item.value) }}</span>
        <span class="percent">{{ percent(item.value) }}%</span>
      </li>
    </ul>
  </div>
</template>

<script>
import * as echarts from 'echarts'
import resize from './mixins/resize'

export default {
  mixins: [resize],
  props: {
    data: {
      type: Array,
      default: () => []
    },
    height: {
      type: String,
      default: '200px'
    }
  },
  data() {
    return {
      chart: null,
      colors: ['#1890ff', '#13c2c2', '#52c41a', '#faad14', '#fa8c16', '#722ed1', '#eb2f96', '#2f54eb']
    }
  },
  computed: {
    list() {
      return [...this.data].sort((a, b) => b.value - a.value)
    },
    total() {
      return this.list.reduce((sum, item) => sum + (Number(item.value) || 0), 0)
    }
  },
  watch: {
    data: {
      deep: true,
      handler() {
        this.setOptions()
      }
    }
  },
  mounted() {
    this.$nextTick(() => {
      this.initChart()
    })
  },
  beforeUnmount() {
    if (!this.chart) {
      return
    }
    this.chart.dispose()
    this.chart = null
  },
  methods: {
    colorOf(index) {
      return this.colors[index % this.colors.length]
    },
    formatNumber(value) {
      return (Number(value) || 0).toLocaleString()
    },
    percent(value) {
      if (!this.total) {
        return '0.0'
      }
      return ((Number(value) / this.total) * 100).toFixed(1)
    },
    initChart() {
      this.chart = echarts.init(this.$refs.canvas)
      this.setOptions()
    },
    setOptions() {
      if (!this.chart) {
        return
      }
      this.chart.setOption({
        tooltip: {
          trigger: 'item',
          backgroundColor: 'rgba(255, 255, 255, 0.96)',
          borderColor: '#e6ebf2',
          borderWidth: 1,
          padding: [8, 12],
          textStyle: {
            color: '#1f2329',
            fontSize: 12
          },
          extraCssText: 'box-shadow: 0 4px 16px rgba(16, 24, 40, 0.08); border-radius: 6px;',
          formatter: '{b}：{c} ({d}%)'
        },
        series: [
          {
            type: 'pie',
            radius: ['62%', '82%'],
            center: ['50%', '50%'],
            avoidLabelOverlap: true,
            label: {
              show: false
            },
            labelLine: {
              show: false
            },
            itemStyle: {
              borderColor: '#fff',
              borderWidth: 2,
              borderRadius: 4
            },
            emphasis: {
              scaleSize: 4
            },
            data: this.list.map((item, index) => ({
              name: item.name,
              value: item.value,
              itemStyle: {
                color: this.colorOf(index)
              }
            })),
            animationDuration: 800,
            animationEasing: 'cubicOut'
          }
        ]
      })
    }
  }
}
</script>

<style lang="scss" scoped>
.msg-pie__canvas {
  position: relative;

  > div {
    width: 100%;
  }
}

.msg-pie__total {
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  text-align: center;
  pointer-events: none;

  strong {
    display: block;
    font-size: 20px;
    line-height: 24px;
    font-weight: 600;
    color: #1f2329;
    font-variant-numeric: tabular-nums;
  }

  span {
    font-size: 12px;
    color: #8a919f;
  }
}

.msg-pie__empty {
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  font-size: 12px;
  color: #b0b7c3;
}

.msg-pie__legend {
  margin: 12px 0 0;
  padding: 0;
  list-style: none;
  max-height: 132px;
  overflow-y: auto;

  li {
    display: flex;
    align-items: center;
    height: 26px;
    font-size: 12px;
    color: #5a6474;
  }

  .dot {
    flex: 0 0 auto;
    width: 8px;
    height: 8px;
    margin-right: 8px;
    border-radius: 2px;
  }

  .name {
    flex: 1;
    min-width: 0;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .value {
    margin-left: 10px;
    color: #1f2329;
    font-weight: 600;
    font-variant-numeric: tabular-nums;
  }

  .percent {
    width: 48px;
    margin-left: 8px;
    text-align: right;
    color: #8a919f;
    font-variant-numeric: tabular-nums;
  }
}
</style>
