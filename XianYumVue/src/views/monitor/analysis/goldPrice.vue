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
          :default-time="['00:00:00', '23:59:59']"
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
        <template v-slot="scope">
          <span>{{ parseTime(scope.row.time) }}</span>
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

<script>
import { getGoldPricePage } from '@/api/monitor/goldPrice'
import { Share } from '@element-plus/icons-vue'

export default {
  name: "GoldPrice",
  data() {
    return {
      Share,
      // 遮罩层
      loading: true,
      // 选中数组
      ids: [],
      // 非多个禁用
      multiple: true,
      // 显示搜索条件
      showSearch: true,
      // 总条数
      total: 0,
      // 表格数据
      list: [],
      // 日期范围
      dateRange: [this.parseTime(new Date(new Date().getFullYear(),new Date().getMonth(),new Date().getDate(),0,0,0)),this.parseTime(new Date(new Date().getFullYear(),new Date().getMonth(),new Date().getDate(),23,59,59))],
      // 查询参数
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        username: undefined
      },
      requestParam: {}
    };
  },
  created() {
    this.getList();
  },
  computed: {
    queryFields() {
      return [
        { prop: 'dateRange', label: '金价时间' }
      ]
    }
  },
  methods: {
    viewGoldPriceReport(){
      this.$router.push({ path: "/gold" });
    },
    /** 查询登录日志 */
    getList() {
      this.loading = true;
      getGoldPricePage(this.addDateRange(this.queryParams, this.dateRange)).then( response => {
          this.list = response.data;
          this.total = response.total;
          this.loading = false;
        }
      );
    },
    /** 搜索按钮操作 */
    handleQuery() {
      this.queryParams.pageNum = 1;
      this.getList();
    },
    /** 重置按钮操作 */
    resetQuery() {
      this.dateRange = [this.parseTime(new Date(new Date().getFullYear(),new Date().getMonth(),new Date().getDate(),0,0,0))
        ,this.parseTime(new Date(new Date().getFullYear(),new Date().getMonth(),new Date().getDate(),23,59,59))];
      this.queryParams.pageNum = 1;
    },
    // 多选框选中数据
    handleSelectionChange(selection) {
      this.ids = selection.map(item => item.id)
      this.single = selection.length !== 1
      this.multiple = !selection.length
    }
  }
};
</script>

