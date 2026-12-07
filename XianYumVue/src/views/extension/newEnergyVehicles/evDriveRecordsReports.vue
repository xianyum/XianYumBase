<template>
  <div class="app-container report-page">
    <query-form
      v-model="queryParams"
      v-model:show-search="showSearch"
      :fields="queryFields"
      :loading="loading"
      label-width="80px"
      @query="handleQuery"
      @reset="resetQuery"
    >
      <template #field-timeRange>
        <el-date-picker
          v-model="queryParams.timeRange"
          :type="elDatePicker.dateType"
          range-separator="至"
          :start-placeholder="elDatePicker.startDesc"
          :end-placeholder="elDatePicker.endDesc"
          :value-format="elDatePicker.dateFormat"
          style="width: 240px"
        />
      </template>
    </query-form>

    <div class="summary-grid">
      <div class="summary-card">
        <span class="summary-label">累计行驶里程</span>
        <div class="summary-value">
          <span class="number">{{ formatNumber(summary.totalDistance, 1) }}</span>
          <span class="unit">km</span>
        </div>
      </div>
      <div class="summary-card">
        <span class="summary-label">累计消耗电量</span>
        <div class="summary-value">
          <span class="number">{{ formatNumber(summary.totalElectricity, 1) }}</span>
          <span class="unit">kWh</span>
        </div>
      </div>
      <div class="summary-card">
        <span class="summary-label">平均电耗</span>
        <div class="summary-value">
          <span class="number">{{ formatNumber(summary.avgElectricity, 2) }}</span>
          <span class="unit">kWh/km</span>
        </div>
      </div>
    </div>

    <section v-loading="loading" class="chart-card">
      <header class="card-header">
        <div>
          <h3>行驶数据趋势</h3>
          <p>{{ rangeText }}</p>
        </div>
      </header>
      <ev-drive-records-line v-if="hasData" :chart-data="evDriveLineData" height="420px" />
      <div v-else class="chart-empty">暂无行驶数据</div>
    </section>
  </div>
</template>

<script>
import { getEvDriveRecordsReportLineData } from '@/api/extension/evDriveRecords'
import EvDriveRecordsLine from '@/views/dashboard/EvDriveRecordsLine'

const DATE_PICKER_DAY = {
  dateType: 'daterange',
  startDesc: '请选择开始日期',
  endDesc: '请选择结束日期',
  dateFormat: 'YYYY-MM-DD'
}

const DATE_PICKER_MONTH = {
  dateType: 'monthrange',
  startDesc: '请选择开始月份',
  endDesc: '请选择结束月份',
  dateFormat: 'YYYY-MM'
}

export default {
  name: 'evDriveRecordsReports',
  components: { EvDriveRecordsLine },
  data() {
    return {
      loading: false,
      showSearch: true,
      reportList: [],
      evDriveLineData: [],
      dateTypeOptions: [
        { value: 0, label: '按日' },
        { value: 1, label: '按月' }
      ],
      // 日期选择器配置
      elDatePicker: { ...DATE_PICKER_DAY },
      queryParams: {
        timeRange: [
          this.parseTime(new Date(new Date().getFullYear(), new Date().getMonth() - 1, 1, 0, 0, 0), '{y}-{m}-{d}'),
          this.parseTime(new Date(), '{y}-{m}-{d}')
        ],
        dateType: 0
      }
    }
  },
  computed: {
    queryFields() {
      return [
        { prop: 'dateType', label: '日期类型', type: 'select', options: this.dateTypeOptions },
        { prop: 'timeRange', label: '日期范围', type: 'daterange' }
      ]
    },
    summary() {
      const totalDistance = this.reportList.reduce((sum, item) => sum + (Number(item.totalDistanceKm) || 0), 0)
      const totalElectricity = this.reportList.reduce((sum, item) => sum + (Number(item.totalElectricityConsumed) || 0), 0)
      return {
        totalDistance,
        totalElectricity,
        avgElectricity: totalDistance > 0 ? totalElectricity / totalDistance : 0
      }
    },
    hasData() {
      return (this.evDriveLineData[0] || []).length > 0
    },
    rangeText() {
      const [start, end] = this.queryParams.timeRange || []
      const granularity = this.queryParams.dateType === 1 ? '按月' : '按日'
      if (!start || !end) {
        return granularity
      }
      return `${start} 至 ${end} · ${granularity}`
    }
  },
  watch: {
    'queryParams.dateType'(value) {
      this.applyDatePicker(value)
    }
  },
  created() {
    this.handleQuery()
  },
  methods: {
    defaultTimeRange() {
      return [
        this.parseTime(new Date(new Date().getFullYear(), new Date().getMonth() - 1, 1, 0, 0, 0), '{y}-{m}-{d}'),
        this.parseTime(new Date(), '{y}-{m}-{d}')
      ]
    },
    applyDatePicker(dateType) {
      if (dateType === 1) {
        this.elDatePicker = { ...DATE_PICKER_MONTH }
        this.queryParams.timeRange = undefined
      } else {
        this.elDatePicker = { ...DATE_PICKER_DAY }
        this.queryParams.timeRange = this.defaultTimeRange()
      }
    },
    /** 重置按钮操作 */
    resetQuery() {
      this.elDatePicker = { ...DATE_PICKER_DAY }
      this.handleQuery()
    },
    handleQuery() {
      this.loading = true
      getEvDriveRecordsReportLineData(this.queryParams)
        .then(response => {
          this.reportList = Array.isArray(response.data) ? response.data : []
          this.evDriveLineData = [
            this.reportList.map(item => item.driveDate),
            this.reportList.map(item => item.totalDistanceKm),
            this.reportList.map(item => item.totalElectricityConsumed),
            this.reportList.map(item => item.electricityPerKm)
          ]
        })
        .catch(() => {})
        .finally(() => {
          this.loading = false
        })
    },
    formatNumber(value, digits) {
      return (Number(value) || 0).toLocaleString('zh-CN', {
        minimumFractionDigits: digits,
        maximumFractionDigits: digits
      })
    }
  }
}
</script>

<style lang="scss" scoped>
.report-page {
  min-height: calc(100vh - 84px);
}

.summary-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
  margin-bottom: 16px;
}

.summary-card {
  padding: 18px 20px;
  background: #fff;
  border: 1px solid #edf0f5;
  border-radius: 8px;
}

.summary-label {
  font-size: 13px;
  color: #8a919f;
}

.summary-value {
  display: flex;
  align-items: baseline;
  margin-top: 6px;

  .number {
    font-size: 26px;
    line-height: 32px;
    font-weight: 600;
    color: #1f2329;
    font-variant-numeric: tabular-nums;
  }

  .unit {
    margin-left: 6px;
    font-size: 12px;
    color: #8a919f;
  }
}

.chart-card {
  padding: 18px 20px 20px;
  background: #fff;
  border: 1px solid #edf0f5;
  border-radius: 8px;
}

.card-header {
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

.chart-empty {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 420px;
  font-size: 12px;
  color: #b0b7c3;
}

@media (max-width: 992px) {
  .summary-grid {
    grid-template-columns: minmax(0, 1fr);
    gap: 12px;
    margin-bottom: 12px;
  }
}
</style>
