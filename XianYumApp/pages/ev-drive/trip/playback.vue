<template>
  <view class="playback-page">
    <web-view v-if="webSrc" class="playback-webview" :src="webSrc"></web-view>
    <view class="playback-loading" v-else>
      <wd-loading size="48rpx" color="#667eea" />
      <text class="loading-text">轨迹加载中...</text>
    </view>
    <wd-toast />
  </view>
</template>

<script setup>
import { ref, getCurrentInstance } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { getTripById } from '@/api/ev-drive/list'
import { useToast } from '@/uni_modules/wot-ui/components/wd-toast'

const { proxy } = getCurrentInstance()
const toast = useToast()

const webSrc = ref('')
// 回放最多传递的轨迹点数，避免 URL 过长同时保持路线形状
const MAX_PLAYBACK_POINTS = 400

/**
 * 解析时间为毫秒时间戳，兼容 "yyyy-MM-dd HH:mm:ss" 与 ISO 格式
 */
const parseTimeMs = (timeStr) => {
  if (!timeStr) return 0
  const ms = new Date(String(timeStr).replace('T', ' ')).getTime()
  return isFinite(ms) ? ms : 0
}

/**
 * 均匀抽样轨迹点，点数超过上限时按等间隔抽取并保留首尾点
 */
const samplePoints = (list) => {
  if (list.length <= MAX_PLAYBACK_POINTS) return list
  const result = []
  for (let i = 0; i < MAX_PLAYBACK_POINTS; i++) {
    const idx = Math.round((i * (list.length - 1)) / (MAX_PLAYBACK_POINTS - 1))
    result.push(list[idx])
  }
  return result
}

/**
 * 生成回放页面地址：把轨迹点压缩编码后通过 URL 参数传给本地回放 HTML
 */
const buildPlaybackSrc = (tripData, trackList) => {
  const validList = trackList.filter(p => isFinite(Number(p.lat)) && isFinite(Number(p.lon)))
  if (validList.length < 2) return ''
  const sampled = samplePoints(validList)
  // 行程开始时间：优先取行程字段，缺失时取首个轨迹点的上报时间
  const startMs = parseTimeMs(tripData.tripStartTime) || parseTimeMs(sampled[0].reportTime)
  const encoded = sampled.map((p, i) => {
    const lat = Number(p.lat).toFixed(6)
    const lon = Number(p.lon).toFixed(6)
    // 相对行程开始时间的秒数偏移，缺失上报时间时按每点 1 秒估算
    const pointMs = parseTimeMs(p.reportTime)
    const t = startMs > 0 && pointMs > 0 ? Math.max(0, Math.round((pointMs - startMs) / 1000)) : i
    return `${lat},${lon},${t}`
  }).join(';')
  return `/static/playback/trip-playback.html?st=${startMs}&d=${encodeURIComponent(encoded)}`
}

/**
 * 加载行程详情并构建回放地图地址
 */
const loadPlayback = async (id) => {
  try {
    const response = await getTripById(id)
    if (response.code === 200 && response.data) {
      const src = buildPlaybackSrc(response.data, response.data.trackList || [])
      if (!src) {
        toast.info('轨迹点不足，无法回放')
        setTimeout(() => uni.navigateBack(), 1200)
        return
      }
      webSrc.value = src
    } else {
      toast.info('加载行程轨迹失败')
    }
  } catch (error) {
    toast.info('加载行程轨迹失败')
  }
}

onLoad((options) => {
  proxy.$setPageTitle('轨迹回放')
  if (options.id) {
    loadPlayback(options.id)
  } else {
    toast.info('缺少行程参数')
  }
})
</script>

<style lang="scss" scoped>
.playback-page {
  position: relative;
  width: 100%;
  height: 100vh;
  background-color: #f5f5f5;

  .playback-webview {
    width: 100%;
    height: 100%;
  }

  .playback-loading {
    position: absolute;
    top: 0;
    left: 0;
    right: 0;
    bottom: 0;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;

    .loading-text {
      margin-top: 16rpx;
      font-size: 26rpx;
      color: #909399;
    }
  }
}
</style>
