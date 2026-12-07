<template>
  <div class="app-container">
    <el-card style="width:100%; clear:both;">
      <template #header>
        <div class="clearfix">
          <span>最新金价</span>
        </div>
      </template>
      <el-form :model="goldPriceData" label-width="110px">
        <el-row :gutter="1">
          <el-col :xs="24" :sm="8" :md="6" :lg="3">
            <el-form-item label="品种：" prop="variety">
              {{ goldPriceData.variety }}
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="8" :md="6" :lg="3">
            <el-form-item label="最新价：" prop="latestPrice" style="color: red;font-weight: bold">
              {{ goldPriceData.latestPrice }}元
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="8" :md="6" :lg="3" style="color: #1c84c6;font-weight: bold">
            <el-form-item label="昨收价：" prop="yesPrice">
              {{ goldPriceData.yesPrice }}元
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="8" :md="6" :lg="3">
            <el-form-item label="开盘价：" prop="openPrice">
              {{ goldPriceData.openPrice }}元
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="8" :md="6" :lg="3">
            <el-form-item label="涨跌幅：" prop="changePercentage">
              {{ goldPriceData.changePercentage }}
            </el-form-item>
          </el-col>
        </el-row>

        <el-row>
          <el-col :xs="24" :sm="8" :md="6" :lg="3">
            <el-form-item label="最低价：" prop="minPrice">
              {{ goldPriceData.minPrice }}元
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="8" :md="6" :lg="3">
            <el-form-item label="最高价：" prop="maxPrice">
              {{ goldPriceData.maxPrice }}元
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="8" :md="6" :lg="3">
            <el-form-item label="总成交量：" prop="totalVol">
              {{ goldPriceData.totalVol }}
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="8" :md="6" :lg="5">
            <el-form-item label="统计时间：" prop="time">
              {{ parseTime(goldPriceData.time) }}
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
    </el-card>

    <el-card style="width:100%;margin-top: 6px; clear:both;">
      <template #header>
        <div class="clearfix">
          <span>金价趋势</span>
        </div>
      </template>
      <div>
          <gold-price-trend :chart-data="goldPriceTrendChartData"/>
      </div>
    </el-card>
    <el-card style="width:100%;margin-top: 6px; clear:both;">
      <template #header>
        <div class="clearfix">
          <span>每日K线</span>
        </div>
      </template>
      <div>
        <gold-price-by-day-k-line :chart-data="goldPriceKLineData"/>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { getGoldPriceLatestPrice, getGoldPriceTrend , getGoldPriceKLine} from '@/api/monitor/goldPrice'
import GoldPriceTrend from '@/views/dashboard/GoldPriceTrend'
import { parseTime } from '@/utils/ruoyi'
import GoldPriceByDayKLine from '@/views/dashboard/GoldPriceByDayKLine'

defineOptions({ name: 'index' })

const goldPriceKLineData = ref([])
const goldPriceData = ref({})
const goldPriceTrendChartData = ref({
  data: [],
  date: []
})

function getGoldPriceKLineData(){
  getGoldPriceKLine().then(response => {
      goldPriceKLineData.value = response.data
    }
  )
}

function getLatestPriceRequest() {
  getGoldPriceLatestPrice().then(response => {
      goldPriceData.value = response.data
    }
  )
}

function getGoldPriceTrendRequest() {
  getGoldPriceTrend().then(response => {
      response.data.forEach((item, index) => {
        goldPriceTrendChartData.value.data.push(item.latestPrice)
        goldPriceTrendChartData.value.date.push(parseTime(new Date(item.time)))
      })

    }
  )
}

getLatestPriceRequest()
getGoldPriceTrendRequest()
getGoldPriceKLineData()
</script>
