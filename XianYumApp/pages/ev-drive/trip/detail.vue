<template>
  <view class="trip-detail">
    <view class="map-container">
      <map
        v-if="mapReady"
        id="tripMap"
        class="trip-map"
        :latitude="mapCenter.latitude"
        :longitude="mapCenter.longitude"
        :scale="mapScale"
        :markers="markers"
        :polyline="polyline"
        :show-location="false"
      ></map>
      <view class="map-loading" v-if="!mapReady">
        <wd-loading size="48rpx" color="#409eff" />
        <text class="loading-text">地图加载中...</text>
      </view>
      <view class="map-legend" v-if="trackList.length > 0">
        <view class="legend-item">
          <view class="legend-dot start"></view>
          <text>起点</text>
        </view>
        <view class="legend-item">
          <view class="legend-dot end"></view>
          <text>终点</text>
        </view>
        <view class="legend-item">
          <view class="legend-line"></view>
          <text>行驶轨迹</text>
        </view>
      </view>
      <view class="map-controls">
        <view class="control-btn" @tap="moveToTrack" v-if="trackList.length > 0">
          <wd-icon name="location" size="36rpx" color="#fff" />
        </view>
      </view>
    </view>

    <view class="info-section">
      <view class="info-card">
        <view class="card-title">行程概览</view>
        <view class="overview-row">
          <view class="overview-item">
            <text class="overview-value">{{ distanceKm }}</text>
            <text class="overview-label">行驶距离(km)</text>
          </view>
          <view class="overview-item">
            <text class="overview-value">{{ trip.consumeKwh || trip.tripConsumeKwh || '-' }}</text>
            <text class="overview-label">耗电(kWh)</text>
          </view>
          <view class="overview-item">
            <text class="overview-value">{{ durationText || '-' }}</text>
            <text class="overview-label">用时</text>
          </view>
          <view class="overview-item">
            <text class="overview-value">{{ avgSpeed }}</text>
            <text class="overview-label">均速(km/h)</text>
          </view>
        </view>
      </view>

      <view class="info-card">
        <view class="card-title">起点信息</view>
        <view class="info-row">
          <wd-icon name="location" size="28rpx" color="#409eff" />
          <text class="row-label">{{ stripProvince(trip.startAddress) || '-' }}</text>
        </view>
        <view class="info-row">
          <wd-icon name="clock-circle" size="28rpx" color="#409eff" />
          <text class="row-label">{{ formatDateTime(trip.tripStartTime) }}</text>
          <text class="row-tag">SOC {{ trip.startSoc }}%</text>
        </view>
      </view>

      <view class="info-card">
        <view class="card-title">终点信息</view>
        <view class="info-row">
          <wd-icon name="location" size="28rpx" color="#f56c6c" />
          <text class="row-label">{{ stripProvince(trip.endAddress) || '-' }}</text>
        </view>
        <view class="info-row">
          <wd-icon name="clock-circle" size="28rpx" color="#f56c6c" />
          <text class="row-label">{{ formatDateTime(trip.tripEndTime) }}</text>
          <text class="row-tag">SOC {{ trip.endSoc }}%</text>
        </view>
      </view>

      <view class="info-card">
        <view class="card-title">电池温度</view>
        <view class="temp-row">
          <view class="temp-item">
            <text class="temp-label">最高温度</text>
            <text class="temp-value">{{ trip.maxBattTemp || '-' }}°C</text>
          </view>
          <view class="temp-item">
            <text class="temp-label">平均温度</text>
            <text class="temp-value">{{ trip.avgBattTemp || '-' }}°C</text>
          </view>
          <view class="temp-item">
            <text class="temp-label">最低温度</text>
            <text class="temp-value">{{ trip.minBattTemp || '-' }}°C</text>
          </view>
        </view>
      </view>
      <view class="bottom-space"></view>
    </view>

    <view class="playback-bar" v-if="trackList.length > 0">
      <view class="progress-container">
        <view class="progress-bar" @tap="seekProgress">
          <view class="progress-fill" :style="{ width: progressPercent + '%' }"></view>
          <view class="progress-thumb" :style="{ left: progressPercent + '%' }"></view>
        </view>
      </view>
      <view class="playback-controls">
        <view class="control-item" @tap="toggleSpeed">
          <text class="speed-text">{{ playbackSpeed }}x</text>
        </view>
        <view class="control-item play-btn" @tap="togglePlay">
          <image class="play-icon" src="/static/images/map/play.png" v-if="!isPlaying"></image>
          <image class="play-icon" src="/static/images/map/pause.png" v-else></image>
        </view>
        <view class="control-item" @tap="resetPlayback">
          <wd-icon name="refresh" size="40rpx" color="#666" />
        </view>
      </view>
      <view class="time-display">
        <text class="time-label">{{ currentPlaybackTime }}</text>
      </view>
    </view>

    <wd-toast />
  </view>
</template>

<script setup>
import { ref, computed, getCurrentInstance } from 'vue'
import { onLoad, onUnload } from '@dcloudio/uni-app'
import { getTripById } from '@/api/ev-drive/list'
import { useToast } from '@/uni_modules/wot-ui/components/wd-toast'

const { proxy } = getCurrentInstance()
const toast = useToast()

const trip = ref({})
const trackList = ref([])
const mapReady = ref(false)
const mapCenter = ref({ latitude: 34.24, longitude: 108.90 })
const mapScale = ref(13)
const polyline = ref([])
const allTrackPoints = ref([])
const isPlaying = ref(false)
const currentIndex = ref(0)
const playbackSpeed = ref(1)
const distanceKm = ref('0.0')
const durationText = ref('-')
const avgSpeed = ref(0)
const playbackSpeedOptions = [1, 4, 16, 32]
const showCarMarker = ref(false)
let playTimer = null

const markers = computed(() => {
  if (trackList.value.length === 0) return []
  const start = trackList.value[0]
  const end = trackList.value[trackList.value.length - 1]
  const curPoint = trackList.value[currentIndex.value] || start
  const list = [
    {
      id: 1,
      latitude: Number(start.lat),
      longitude: Number(start.lon),
      width: 48,
      height: 48,
      iconPath: '/static/images/map/start.png',
      callout: {
        content: '起点',
        color: '#fff',
        fontSize: 12,
        borderRadius: 8,
        bgColor: '#409eff',
        padding: 8,
        display: 'ALWAYS'
      }
    },
    {
      id: 2,
      latitude: Number(end.lat),
      longitude: Number(end.lon),
      width: 48,
      height: 48,
      iconPath: '/static/images/map/end.png',
      callout: {
        content: '终点',
        color: '#fff',
        fontSize: 12,
        borderRadius: 8,
        bgColor: '#f56c6c',
        padding: 8,
        display: 'ALWAYS'
      }
    }
  ]
  if (showCarMarker.value) {
    list.push({
      id: 3,
      latitude: Number(curPoint.lat),
      longitude: Number(curPoint.lon),
      width: 56,
      height: 56,
      iconPath: '/static/images/map/car.png',
      rotate: curPoint.heading || 0
    })
  }
  return list
})

const progressPercent = computed(() => {
  if (trackList.value.length <= 1) return 0
  return (currentIndex.value / (trackList.value.length - 1)) * 100
})

const currentPlaybackTime = computed(() => {
  if (trackList.value.length === 0) return ''
  const point = trackList.value[currentIndex.value]
  return point ? formatTimeOnly(point.reportTime) : ''
})

const getDurationMs = (startStr, endStr) => {
  if (!startStr || !endStr) return 0
  const start = new Date(startStr.replace('T', ' ')).getTime()
  const end = new Date(endStr.replace('T', ' ')).getTime()
  return end - start
}

const formatDuration = (ms) => {
  if (ms <= 0) return '00:00:00'
  const hours = Math.floor(ms / 3600000)
  const minutes = Math.floor((ms % 3600000) / 60000)
  const seconds = Math.floor((ms % 60000) / 1000)
  return `${String(hours).padStart(2, '0')}:${String(minutes).padStart(2, '0')}:${String(seconds).padStart(2, '0')}`
}

const formatDateTime = (dateStr) => {
  if (!dateStr) return ''
  const d = new Date(dateStr)
  const y = d.getFullYear()
  const m = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  const h = String(d.getHours()).padStart(2, '0')
  const mi = String(d.getMinutes()).padStart(2, '0')
  return `${y}-${m}-${day} ${h}:${mi}`
}

const formatTimeOnly = (dateStr) => {
  if (!dateStr) return ''
  const d = new Date(dateStr)
  const h = String(d.getHours()).padStart(2, '0')
  const mi = String(d.getMinutes()).padStart(2, '0')
  const s = String(d.getSeconds()).padStart(2, '0')
  return `${h}:${mi}:${s}`
}

const stripProvince = (address) => {
  if (!address) return ''
  return address.replace(/^[\u4e00-\u9fa5]+?省/, '')
}

const calcTripStats = () => {
  const startOdo = trip.value.startOdometer || 0
  const endOdo = trip.value.endOdometer || 0
  distanceKm.value = (endOdo - startOdo).toFixed(1)

  const dMs = getDurationMs(trip.value.tripStartTime, trip.value.tripEndTime)
  durationText.value = formatDuration(dMs)
  avgSpeed.value = dMs > 0 ? Math.round((parseFloat(distanceKm.value) / (dMs / 3600000))) : 0
}

/**
 * 按地图实际像素尺寸与墨卡托投影计算中心点和缩放级别
 * 旧逻辑只按经纬度最大跨度查表，忽略了地图宽大于高以及纬度方向实际距离更长的问题，
 * 导致纵向跨度较大的行程估算出的缩放级别偏大、终点被裁切在视野外
 */
const calcMapBounds = (points) => {
  if (!points || points.length === 0) return null
  let minLat = Infinity, maxLat = -Infinity
  let minLon = Infinity, maxLon = -Infinity
  points.forEach(p => {
    const lat = Number(p.lat)
    const lon = Number(p.lon)
    if (!isFinite(lat) || !isFinite(lon)) return
    if (lat < minLat) minLat = lat
    if (lat > maxLat) maxLat = lat
    if (lon < minLon) minLon = lon
    if (lon > maxLon) maxLon = lon
  })
  if (!isFinite(minLat) || !isFinite(minLon)) return null
  const centerLat = (minLat + maxLat) / 2
  const centerLon = (minLon + maxLon) / 2

  // 地图区域像素尺寸：宽度取屏幕宽度，高度对应样式中的 600rpx
  const windowInfo = uni.getWindowInfo ? uni.getWindowInfo() : uni.getSystemInfoSync()
  const mapWidth = windowInfo.windowWidth || 375
  const mapHeight = uni.upx2px(600)
  // 预留边距：上下各 56px 给起终点标记与气泡，左右各 28px
  const availWidth = Math.max(mapWidth - 56, 80)
  const availHeight = Math.max(mapHeight - 112, 80)

  const cosLat = Math.cos(centerLat * Math.PI / 180)
  // 经纬度跨度换算成地面米数
  const latMeters = Math.max((maxLat - minLat) * 111320, 1)
  const lonMeters = Math.max((maxLon - minLon) * 111320 * cosLat, 1)
  // 墨卡托投影下每像素地面距离 = 156543.03392 * cos(lat) / 2^zoom，分别算出纵横向可容纳的最大 zoom
  const base = 156543.03392 * cosLat
  const zoomForLat = Math.log2(base * availHeight / latMeters)
  const zoomForLon = Math.log2(base * availWidth / lonMeters)
  const scale = Math.max(3, Math.min(18, Math.floor(Math.min(zoomForLat, zoomForLon))))

  return {
    center: { latitude: centerLat, longitude: centerLon },
    scale
  }
}

const initMap = () => {
  if (trackList.value.length > 0) {
    const bounds = calcMapBounds(trackList.value)
    if (bounds) {
      mapCenter.value = bounds.center
      mapScale.value = bounds.scale
    }

    allTrackPoints.value = trackList.value.map(p => ({
      latitude: Number(p.lat),
      longitude: Number(p.lon)
    }))

    if (allTrackPoints.value.length >= 2) {
      polyline.value = [{
        points: allTrackPoints.value,
        color: '#667eea',
        width: 15,
        borderWidth: 2,
        borderColor: '#ffffff'
      }]
    }
  } else if (trip.value.startLat) {
    mapCenter.value = {
      latitude: Number(trip.value.startLat),
      longitude: Number(trip.value.startLon)
    }
  }
  mapReady.value = true
}

const moveToTrack = () => {
  if (trackList.value.length === 0) return
  const bounds = calcMapBounds(trackList.value)
  if (bounds) {
    mapCenter.value = bounds.center
    mapScale.value = bounds.scale
  }
}

const updateCarMarker = () => {
  if (trackList.value.length === 0) return
  const point = trackList.value[currentIndex.value]
  mapCenter.value = {
    latitude: Number(point.lat),
    longitude: Number(point.lon)
  }
}

const stopPlayback = () => {
  isPlaying.value = false
  if (playTimer) {
    clearTimeout(playTimer)
    playTimer = null
  }
}

const scheduleNextFrame = () => {
  if (!isPlaying.value) return
  if (currentIndex.value >= trackList.value.length - 1) {
    isPlaying.value = false
    return
  }
  const frameInterval = Math.max(30, 500 / playbackSpeed.value)
  playTimer = setTimeout(() => {
    currentIndex.value++
    updateCarMarker()
    scheduleNextFrame()
  }, frameInterval)
}

const startPlayback = () => {
  if (trackList.value.length === 0) return
  if (currentIndex.value >= trackList.value.length - 1) {
    currentIndex.value = 0
  }
  isPlaying.value = true
  showCarMarker.value = true
  updateCarMarker()
  scheduleNextFrame()
}

const togglePlay = () => {
  if (isPlaying.value) {
    stopPlayback()
  } else {
    startPlayback()
  }
}

const resetPlayback = () => {
  stopPlayback()
  currentIndex.value = 0
  showCarMarker.value = true
  updateCarMarker()
  moveToTrack()
}

const toggleSpeed = () => {
  const currentIdx = playbackSpeedOptions.indexOf(playbackSpeed.value)
  playbackSpeed.value = playbackSpeedOptions[(currentIdx + 1) % playbackSpeedOptions.length]
}

const seekProgress = (e) => {
  if (trackList.value.length <= 1) return
  // Vue3 App 端页面使用 <script setup> 时，.in(proxy) 会把 _page 解析成页面暴露代理（无 $page）导致读取 meta 报错
  const query = uni.createSelectorQuery()
  query.select('.progress-bar').boundingClientRect()
  query.exec((res) => {
    if (res && res[0]) {
      const rect = res[0]
      const tapX = e.detail.x - rect.left
      const ratio = Math.max(0, Math.min(1, tapX / rect.width))
      currentIndex.value = Math.floor(ratio * (trackList.value.length - 1))
      showCarMarker.value = true
      updateCarMarker()
    }
  })
}

const loadDetail = async (id) => {
  try {
    const response = await getTripById(id)
    if (response.code === 200) {
      trip.value = response.data || {}
      trackList.value = response.data?.trackList || []
      calcTripStats()
      initMap()
    }
  } catch (error) {
    toast.info('加载行程详情失败')
  }
}

onLoad((options) => {
  if (options.id) {
    loadDetail(options.id)
  }
  proxy.$setPageTitle('行程详情')
})

onUnload(() => {
  stopPlayback()
})
</script>

<style lang="scss" scoped>
.trip-detail {
  min-height: 100vh;
  background-color: #f5f5f5;
  padding-bottom: 160rpx;
}

.map-container {
  position: relative;
  width: 100%;
  height: 600rpx;

  .trip-map {
    width: 100%;
    height: 100%;
  }

  .map-loading {
    position: absolute;
    top: 0;
    left: 0;
    right: 0;
    bottom: 0;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    background-color: rgba(255, 255, 255, 0.8);
    z-index: 5;

    .loading-text {
      margin-top: 16rpx;
      font-size: 26rpx;
      color: #666;
    }
  }

  .map-legend {
    position: absolute;
    left: 20rpx;
    bottom: 20rpx;
    background-color: rgba(255, 255, 255, 0.9);
    padding: 16rpx 20rpx;
    border-radius: 12rpx;
    display: flex;
    gap: 20rpx;
    box-shadow: 0 2rpx 8rpx rgba(0, 0, 0, 0.1);

    .legend-item {
      display: flex;
      align-items: center;
      gap: 8rpx;
      font-size: 22rpx;
      color: #666;
    }

    .legend-dot {
      width: 16rpx;
      height: 16rpx;
      border-radius: 50%;

      &.start {
        background-color: #409eff;
      }

      &.end {
        background-color: #f56c6c;
      }
    }

    .legend-line {
      width: 24rpx;
      height: 4rpx;
      background-color: #667eea;
      border-radius: 2rpx;
    }
  }

  .map-controls {
    position: absolute;
    right: 20rpx;
    bottom: 20rpx;
    display: flex;
    flex-direction: column;
    gap: 16rpx;

    .control-btn {
      width: 72rpx;
      height: 72rpx;
      background-color: #409eff;
      border-radius: 50%;
      display: flex;
      align-items: center;
      justify-content: center;
      box-shadow: 0 4rpx 12rpx rgba(64, 158, 255, 0.4);

      &:active {
        opacity: 0.8;
      }
    }
  }
}

.info-section {
  padding: 24rpx;
  margin-top: -20rpx;
  position: relative;
  z-index: 10;
}

.info-card {
  background-color: #fff;
  border-radius: 20rpx;
  padding: 28rpx;
  margin-bottom: 20rpx;
  box-shadow: 0 2rpx 12rpx rgba(0, 0, 0, 0.04);

  .card-title {
    font-size: 30rpx;
    font-weight: 600;
    color: #333;
    margin-bottom: 20rpx;
    padding-left: 8rpx;
  }
}

.overview-row {
  display: flex;
  justify-content: space-around;
  flex-wrap: wrap;
  gap: 16rpx;

  .overview-item {
    display: flex;
    flex-direction: column;
    align-items: center;

    .overview-value {
      font-size: 40rpx;
      font-weight: 700;
      color: #222;
    }

    .overview-label {
      font-size: 24rpx;
      color: #999;
      margin-top: 6rpx;
    }
  }
}

.info-row {
  display: flex;
  align-items: flex-start;
  flex-wrap: wrap;
  gap: 10rpx;
  padding: 12rpx 0;
  border-bottom: 1rpx solid #f5f5f5;

  &:last-child {
    border-bottom: none;
  }

  .row-label {
    flex: 1;
    font-size: 28rpx;
    color: #333;
    white-space: normal;
    word-break: break-all;
    line-height: 1.5;
  }

  .row-tag {
    font-size: 24rpx;
    color: #409eff;
    background-color: #ecf5ff;
    padding: 4rpx 12rpx;
    border-radius: 8rpx;
    flex-shrink: 0;
  }
}

.temp-row {
  display: flex;
  justify-content: space-around;

  .temp-item {
    display: flex;
    flex-direction: column;
    align-items: center;

    .temp-label {
      font-size: 24rpx;
      color: #999;
      margin-bottom: 8rpx;
    }

    .temp-value {
      font-size: 32rpx;
      font-weight: 700;
      color: #409eff;
    }
  }
}

.bottom-space {
  height: 40rpx;
}

.playback-bar {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  background-color: #fff;
  padding: 20rpx 24rpx;
  padding-bottom: calc(20rpx + env(safe-area-inset-bottom));
  box-shadow: 0 -2rpx 20rpx rgba(0, 0, 0, 0.08);
  z-index: 100;

  .progress-container {
    margin-bottom: 16rpx;
  }

  .progress-bar {
    position: relative;
    height: 8rpx;
    background-color: #e8e8e8;
    border-radius: 4rpx;

    .progress-fill {
      position: absolute;
      left: 0;
      top: 0;
      bottom: 0;
      background-color: #409eff;
      border-radius: 4rpx;
      transition: width 0.2s ease;
    }

    .progress-thumb {
      position: absolute;
      top: 50%;
      width: 24rpx;
      height: 24rpx;
      background-color: #409eff;
      border-radius: 50%;
      transform: translate(-50%, -50%);
      box-shadow: 0 2rpx 8rpx rgba(64, 158, 255, 0.4);
      transition: left 0.2s ease;
    }
  }

  .playback-controls {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 80rpx;

    .control-item {
      display: flex;
      align-items: center;
      justify-content: center;
    }

    .speed-text {
      font-size: 26rpx;
      font-weight: 700;
      color: #409eff;
    }

    .play-btn {
      position: relative;
      width: 112rpx;
      height: 112rpx;
      display: flex;
      align-items: center;
      justify-content: center;

      &:active {
        transform: scale(0.95);
      }

      .play-icon {
        width: 80rpx;
        height: 80rpx;
      }
    }
  }

  .time-display {
    text-align: center;
    margin-top: 12rpx;

    .time-label {
      font-size: 24rpx;
      color: #999;
      font-family: monospace;
    }
  }
}
</style>
