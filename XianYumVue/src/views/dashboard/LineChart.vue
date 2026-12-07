<template>
  <div :class="className" :style="{ height: height, width: width }" />
</template>

<script>
import * as echarts from 'echarts'
import resize from './mixins/resize'

export default {
  mixins: [resize],
  props: {
    className: {
      type: String,
      default: 'chart'
    },
    width: {
      type: String,
      default: '100%'
    },
    height: {
      type: String,
      default: '340px'
    },
    autoResize: {
      type: Boolean,
      default: true
    },
    chartData: {
      type: Object,
      required: true
    }
  },
  data() {
    return {
      chart: null
    }
  },
  watch: {
    chartData: {
      deep: true,
      handler(val) {
        this.setOptions(val)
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
    initChart() {
      this.chart = echarts.init(this.$el)
      this.setOptions(this.chartData)
    },
    setOptions({ title, xData = [], yData = [] } = {}) {
      if (!this.chart) {
        return
      }
      this.chart.setOption({
        tooltip: {
          trigger: 'axis',
          axisPointer: {
            type: 'line',
            lineStyle: {
              color: '#c9d3e0',
              type: 'dashed'
            }
          },
          backgroundColor: 'rgba(255, 255, 255, 0.96)',
          borderColor: '#e6ebf2',
          borderWidth: 1,
          padding: [8, 12],
          textStyle: {
            color: '#1f2329',
            fontSize: 12
          },
          extraCssText: 'box-shadow: 0 4px 16px rgba(16, 24, 40, 0.08); border-radius: 6px;',
          formatter: params => {
            const item = params[0]
            if (!item) {
              return ''
            }
            return `${item.axisValue}<br/>${item.marker}${item.seriesName}：${Number(item.value).toLocaleString()}`
          }
        },
        grid: {
          left: 8,
          right: 16,
          top: 24,
          bottom: 8,
          containLabel: true
        },
        xAxis: {
          type: 'category',
          boundaryGap: false,
          data: xData,
          axisLine: {
            lineStyle: {
              color: '#e6ebf2'
            }
          },
          axisTick: {
            show: false
          },
          axisLabel: {
            color: '#8a919f',
            fontSize: 12,
            hideOverlap: true
          }
        },
        yAxis: {
          type: 'value',
          minInterval: 1,
          axisLine: {
            show: false
          },
          axisTick: {
            show: false
          },
          axisLabel: {
            color: '#8a919f',
            fontSize: 12
          },
          splitLine: {
            lineStyle: {
              color: '#eef1f5',
              type: 'dashed'
            }
          }
        },
        series: [
          {
            name: title || '访问量',
            type: 'line',
            data: yData,
            smooth: true,
            showSymbol: false,
            symbol: 'circle',
            symbolSize: 6,
            lineStyle: {
              width: 2,
              color: '#1890ff'
            },
            itemStyle: {
              color: '#1890ff'
            },
            areaStyle: {
              color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
                {
                  offset: 0,
                  color: 'rgba(24, 144, 255, 0.2)'
                },
                {
                  offset: 1,
                  color: 'rgba(24, 144, 255, 0)'
                }
              ])
            },
            emphasis: {
              focus: 'series'
            },
            animationDuration: 800,
            animationEasing: 'cubicOut'
          }
        ]
      })
    }
  }
}
</script>
