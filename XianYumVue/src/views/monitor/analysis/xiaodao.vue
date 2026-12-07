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
    />

    <el-table v-loading="loading" :data="daoList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="序号" type="index" align="center" width="50"/>
      <el-table-column label="标题概要" align="center" prop="title" >
        <template #default="{ row }">
          <el-link type="primary" @click="toUrl(row.url)">{{row.title}}</el-link>
        </template>
      </el-table-column>
      <el-table-column label="爬取时间" align="center" prop="createTime">
        <template #default="{ row }">
          <span>{{ parseTime(row.createTime) }}</span>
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
import { getPageList} from "@/api/monitor/xiaodao";
import { parseTime } from '@/utils/ruoyi'

defineOptions({ name: 'Dao' })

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
// 【请填写功能名称】表格数据
const daoList = ref([])
// 查询参数
const queryParams = ref({
  pageNum: 1,
  pageSize: 10,
  title: null,
  url: null,
  time: null,
  pushStatus: null,
  pushTime: null,
  pushId: null
})
const queryFields = computed(() => [
  { prop: 'title', label: '标题', placeholder: '请输入标题' }
])

function toUrl(url){
  window.open(url,'_blank')
}

/** 查询【请填写功能名称】列表 */
function getList() {
  loading.value = true;
  getPageList(queryParams.value).then(response => {
    daoList.value = response.data;
    total.value = response.total;
    loading.value = false;
  });
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.value.pageNum = 1;
  getList();
}

/** 重置按钮操作 */
function resetQuery() {
  handleQuery();
}

// 多选框选中数据
function handleSelectionChange(selection) {
  ids.value = selection.map(item => item.id)
  single.value = selection.length !== 1
  multiple.value = !selection.length
}

getList();
</script>
