<template>
  <div class="app-container">
    <query-form
      v-model="queryParams"
      v-model:show-search="showSearch"
      :fields="queryFields"
      :loading="loading"
      label-width="85px"
      @query="handleQuery"
      @reset="resetQuery"
    />

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          :icon="Delete"
          size="small"
          :disabled="multiple"
          @click="handleDelete"
          v-hasPermi="['xianyu:proxy-log:delete']"
        >删除</el-button>
      </el-col>

      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="detailsList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="序号" type="index" align="center" width="50"/>
      <el-table-column label="客户端" align="center" prop="proxyName" width="100"/>
      <el-table-column label="主机ip" align="center" prop="hostIp" width="130"/>
      <el-table-column label="操作系统" align="center" prop="osName" width="145"/>
      <el-table-column label="当前版本" align="center" prop="clientVersion" width="80">
        <template #default="{ row }">
          <span v-if="row.clientVersion">V {{ row.clientVersion }}</span>
        </template>
      </el-table-column>
      <el-table-column label="内存信息" align="center" prop="memoryInfo" :show-overflow-tooltip="true" :formatter='formatMemoryInfo'/>
      <el-table-column label="cpu" align="center" prop="cpuUseAge" width="80">
        <template #default="{ row }">
          <span v-if="row.cpuUseAge">{{ row.cpuUseAge }}%</span>
        </template>
      </el-table-column>
      <el-table-column label="运行路径" align="center" prop="userDir" :show-overflow-tooltip="true"/>
<!--      <el-table-column label="计算机名称" align="center" prop="computerName" />-->
      <el-table-column label="计算机用户" align="center" prop="computerUserName" />
      <el-table-column label="mac地址" align="center" prop="macAddress" :show-overflow-tooltip="true"/>
      <el-table-column label="使用时长" align="center" prop="onlineTime" :show-overflow-tooltip="true"/>
      <el-table-column label="cpu信息" align="center" prop="cpuModel" :show-overflow-tooltip="true"/>
      <el-table-column label="登录时间" align="center" prop="createTime" width="150">
        <template #default="{ row }">
          <span>{{ parseTime(row.createTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
        <template #default="{ row }">
          <el-button
            size="small"
            type="primary"
            link
            :icon="Delete"
            @click="handleDelete(row)"
            v-hasPermi="['xianyu:proxy-log:delete']"
          >删除</el-button>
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
import { getProxyLogList, delProxyLog } from '@/api/xianyu/proxyLog'
import modal from '@/plugins/modal'
import { parseTime } from '@/utils/ruoyi'
import { Delete } from '@element-plus/icons-vue'

defineOptions({ name: 'Details' })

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
// 客户端配置详细表格数据
const detailsList = ref([])
// 查询参数
const queryParams = ref({
  pageNum: 1,
  pageSize: 10,
  proxyId: null
})
const queryFields = computed(() => [
  { prop: 'proxyId', label: '客户端ID', placeholder: '请输入客户端ID' }
])

/** 查询客户端配置详细列表 */
function getList() {
  loading.value = true
  getProxyLogList(queryParams.value).then(response => {
    detailsList.value = response.data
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
  queryParams.value.proxyId = undefined
  handleQuery()
}

// 多选框选中数据
function handleSelectionChange(selection) {
  ids.value = selection.map(item => item.id)
  single.value = selection.length!==1
  multiple.value = !selection.length
}

function formatMemoryInfo(row) {
  if (!row.memoryInfo || row.memoryInfo === 'null') {
    return null
  }
  const info = row.memoryInfo.replace('Available: ', '')
  return info
}

/** 删除按钮操作 */
function handleDelete(row) {
  const deleteIds = row.id ? [row.id] : ids.value
  modal.confirm('删除审计数据会影响统计数据，请谨慎操作！！！').then(function() {
    return delProxyLog(deleteIds)
  }).then(() => {
    getList()
    modal.msgSuccess('删除成功')
  }).catch(() => {})
}

getList()
</script>
