<template>
  <div :class="className" :style="{ height: height, width: width }" />
</template>

<script>
import * as echarts from 'echarts'
import resize from './mixins/resize'

const COLORS = ['#1890ff', '#13c2c2', '#fa8c16']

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
      default: '420px'
    },
    autoResize: {
      type: Boolean,
      default: true
    },
    chartData: {
      type: Array,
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
    setOptions(dataArray = []) {
      if (!this.chart) {
        return
      }
      const showDataZoom = Boolean(dataArray[0] && dataArray[0].length > 38)
      this.chart.setOption({
        color: COLORS,
        tooltip: {
          trigger: 'axis',
          axisPointer: {
            type: 'cross',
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
          extraCssText: 'box-shadow: 0 4px 16px rgba(16, 24, 40, 0.08); border-radius: 6px;'
        },
        legend: {
          top: 0,
          left: 0,
          icon: 'roundRect',
          itemWidth: 12,
          itemHeight: 8,
          itemGap: 20,
          textStyle: {
            color: '#5a6474',
            fontSize: 12
          },
          data: ['行驶公里数', '消耗电量', '平均电耗']
        },
        toolbox: {
          show: true,
          right: 0,
          top: 0,
          iconStyle: {
            borderColor: '#8a919f'
          },
          feature: {
            saveAsImage: {
              title: '保存图片'
            }
          }
        },
        grid: {
          left: 12,
          right: '22%',
          top: 56,
          bottom: showDataZoom ? 56 : 16,
          containLabel: true
        },
        dataZoom: [
          {
            type: 'slider',
            show: showDataZoom,
            start: 0,
            end: 100,
            handleSize: 5
          }
        ],
        xAxis: [
          {
            type: 'category',
            boundaryGap: false,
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
            },
            data: dataArray[0]
          }
        ],
        yAxis: [
          {
            type: 'value',
            position: 'right',
            alignTicks: true,
            axisLine: {
              show: true,
              lineStyle: {
                color: COLORS[0]
              }
            },
            axisTick: {
              show: false
            },
            axisLabel: {
              color: '#8a919f',
              fontSize: 12,
              formatter: '{value} km'
            },
            splitLine: {
              lineStyle: {
                color: '#eef1f5',
                type: 'dashed'
              }
            }
          },
          {
            type: 'value',
            position: 'right',
            offset: 80,
            alignTicks: true,
            axisLine: {
              show: true,
              lineStyle: {
                color: COLORS[1]
              }
            },
            axisTick: {
              show: false
            },
            axisLabel: {
              color: '#8a919f',
              fontSize: 12,
              formatter: '{value} kWh'
            },
            splitLine: {
              show: false
            }
          },
          {
            type: 'value',
            position: 'left',
            alignTicks: true,
            axisLine: {
              show: true,
              lineStyle: {
                color: COLORS[2]
              }
            },
            axisTick: {
              show: false
            },
            axisLabel: {
              color: '#8a919f',
              fontSize: 12,
              formatter: '{value} kWh/km'
            },
            splitLine: {
              show: false
            }
          }
        ],
        series: [
          {
            name: '行驶公里数',
            type: 'line',
            smooth: true,
            showSymbol: false,
            symbol: 'circle',
            symbolSize: 6,
            itemStyle: {
              color: COLORS[0]
            },
            lineStyle: {
              width: 2,
              color: COLORS[0]
            },
            areaStyle: {
              color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
                {
                  offset: 0,
                  color: 'rgba(24, 144, 255, 0.16)'
                },
                {
                  offset: 1,
                  color: 'rgba(24, 144, 255, 0)'
                }
              ])
            },
            data: dataArray[1]
          },
          {
            name: '消耗电量',
            type: 'line',
            yAxisIndex: 1,
            smooth: true,
            showSymbol: false,
            symbol: 'circle',
            symbolSize: 6,
            itemStyle: {
              color: COLORS[1]
            },
            lineStyle: {
              width: 2,
              color: COLORS[1]
            },
            data: dataArray[2]
          },
          {
            name: '平均电耗',
            type: 'line',
            yAxisIndex: 2,
            smooth: true,
            showSymbol: false,
            symbol: 'circle',
            symbolSize: 6,
            itemStyle: {
              color: COLORS[2]
            },
            lineStyle: {
              width: 2,
              color: COLORS[2]
            },
            data: dataArray[3]
          }
        ]
      })
    }
  }
}
</script>
