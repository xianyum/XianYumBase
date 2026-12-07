<template>
  <div class="app-container">
    <query-form
      v-model="queryParams"
      v-model:show-search="showSearch"
      :fields="queryFields"
      :loading="loading"
      label-width="68px"
      @query="handleQuery"
      @reset="resetQuery"
    >
      <template #field-dateRange>
        <el-date-picker
          v-model="dateRange"
          style="width: 240px"
          value-format="YYYY-MM-DD HH:mm:ss"
          type="daterange"
          range-separator="-"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          :default-time="[new Date(2000, 0, 1, 0, 0, 0), new Date(2000, 0, 1, 23, 59, 59)]"
        ></el-date-picker>
      </template>
    </query-form>
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
          type="success"
          plain
          :icon="Share"
          size="small"
          @click="viewGoldPriceReport"
        >实时报表</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>
    <el-table ref="tables" v-loading="loading" :data="list" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="50" align="center" />
      <el-table-column label="品种" align="center" prop="variety"/>
      <el-table-column label="最新价" align="center" prop="latestPrice"/>
      <el-table-column label="开盘价" align="center" prop="openPrice"/>
      <el-table-column label="最高价" align="center" prop="maxPrice"/>
      <el-table-column label="最低价" align="center" prop="minPrice"/>
      <el-table-column label="涨跌幅" align="center" prop="changePercentage"/>
      <el-table-column label="昨收价" align="center" prop="yesPrice"/>
      <el-table-column label="总成交量" align="center" prop="totalVol"/>
      <el-table-column label="统计日期" align="center" prop="time">
        <template #default="{ row }">
          <span>{{ parseTime(row.time) }}</span>
        </template>
      </el-table-column>
    </el-table>

    <pagination
      v-show="total>0"
      :total="total"
      v-model:page="queryParams.pageNum"
      v-model:limit="queryParams.pageSize"
      @pagination="getList"
    />
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getGoldPricePage } from '@/api/monitor/goldPrice'
import { parseTime, addDateRange } from '@/utils/ruoyi'
import { Share } from '@element-plus/icons-vue'

defineOptions({ name: 'GoldPrice' })

const router = useRouter()

// 遮罩层
const loading = ref(true)
// 选中数组
const ids = ref([])
// 非单个禁用
const single = ref(true)
// 非多个禁用
const multiple = ref(true)
// 显示搜索条件
const showSearch = ref(true)
// 总条数
const total = ref(0)
// 表格数据
const list = ref([])
// 日期范围
const dateRange = ref([parseTime(new Date(new Date().getFullYear(), new Date().getMonth(), new Date().getDate(), 0, 0, 0)), parseTime(new Date(new Date().getFullYear(), new Date().getMonth(), new Date().getDate(), 23, 59, 59))])
// 查询参数
const queryParams = ref({
  pageNum: 1,
  pageSize: 10,
  username: undefined
})

const queryFields = computed(() => [
  { prop: 'dateRange', label: '金价时间' }
])

function viewGoldPriceReport() {
  router.push({ path: '/gold' })
}

/** 查询登录日志 */
function getList() {
  loading.value = true
  getGoldPricePage(addDateRange(queryParams.value, dateRange.value)).then(response => {
    list.value = response.data
    total.value = response.total
    loading.value = false
  })
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

/** 重置按钮操作 */
function resetQuery() {
  dateRange.value = [parseTime(new Date(new Date().getFullYear(), new Date().getMonth(), new Date().getDate(), 0, 0, 0))
    , parseTime(new Date(new Date().getFullYear(), new Date().getMonth(), new Date().getDate(), 23, 59, 59))]
  queryParams.value.pageNum = 1
}

// 多选框选中数据
function handleSelectionChange(selection) {
  ids.value = selection.map(item => item.id)
  single.value = selection.length !== 1
  multiple.value = !selection.length
}

getList()
</script>

