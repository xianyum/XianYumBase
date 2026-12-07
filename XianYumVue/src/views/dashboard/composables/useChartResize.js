import { onActivated, onBeforeUnmount, onDeactivated, onMounted } from 'vue'
import { debounce } from '@/utils'

/**
 * 图表容器自适应，替代 dashboard/mixins/resize.js
 * @param {Function} getChart 返回 echarts 实例
 */
export default function useChartResize(getChart) {
  let sidebarElm = null
  let active = false

  const resize = debounce(() => {
    const chart = getChart()
    chart && chart.resize()
  }, 100)

  function handleSidebarResize(e) {
    if (e.propertyName === 'width') {
      resize()
    }
  }

  function initListener() {
    if (active) {
      return
    }
    active = true
    window.addEventListener('resize', resize)
    sidebarElm = document.getElementsByClassName('sidebar-container')[0]
    sidebarElm && sidebarElm.addEventListener('transitionend', handleSidebarResize)
  }

  function destroyListener() {
    window.removeEventListener('resize', resize)
    if (sidebarElm) {
      sidebarElm.removeEventListener('transitionend', handleSidebarResize)
      sidebarElm = null
    }
    active = false
  }

  onMounted(initListener)
  onActivated(() => {
    initListener()
    const chart = getChart()
    chart && chart.resize()
  })
  onDeactivated(destroyListener)
  onBeforeUnmount(destroyListener)

  return { resize }
}
