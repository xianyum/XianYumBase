<template>
  <div class="app-container">
    <query-form
      v-model="queryParams"
      :fields="queryFields"
      :loading="loading"
      label-width="68px"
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
          @click="handleForceLogout"
          v-hasPermi="['monitor:online:exit']"
        >批量强退</el-button>
      </el-col>
    </el-row>

    <el-table v-loading="loading" :data="list" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="会话编号" align="center" prop="token" :show-overflow-tooltip="true" />
      <el-table-column label="登录账号" align="center" prop="username" :show-overflow-tooltip="true" />
      <el-table-column label="登录ip" align="center" prop="ipaddr" :show-overflow-tooltip="true" />
      <el-table-column label="登录地点" align="center" prop="loginLocation" :show-overflow-tooltip="true" />
      <el-table-column label="登录来源" align="center" prop="loginType" >
        <template #default="{ row }">
          <dict-tag :options="dict.type.sys_user_login_type" :value="row.loginType"/>
        </template>
      </el-table-column>
      <el-table-column label="浏览器" align="center" prop="browser" />
      <el-table-column label="操作系统" align="center" prop="os" />
      <el-table-column label="剩余时间" align="center" prop="expireStr" />
      <el-table-column label="登录时间" align="center" prop="loginTime" width="180">
        <template #default="{ row }">
          <span>{{ parseTime(row.loginTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
        <template #default="{ row }">
          <el-button
            size="small"
            type="primary"
            link
            :icon="Delete"
            @click="handleForceLogout(row)"
            v-hasPermi="['monitor:online:exit']"
          >强退</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination v-show="total>0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" @pagination="getList"/>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { list as listOnline, forceLogout } from '@/api/monitor/online'
import useDict from '@/utils/dict/useDict'
import modal from '@/plugins/modal'
import { parseTime } from '@/utils/ruoyi'
import { Delete } from '@element-plus/icons-vue'

defineOptions({ name: 'Online' })

const dict = useDict('sys_user_login_type')

// 非多个禁用
const multiple = ref(true)
// 选中数组
const tokenList = ref([])
// 遮罩层
const loading = ref(true)
// 总条数
const total = ref(0)
// 表格数据
const list = ref([])
// 查询参数
const queryParams = ref({
  pageNum: 1,
  pageSize: 10,
  username: undefined
})

const queryFields = computed(() => [
  { prop: 'username', label: '账号', placeholder: '请输入账号' }
])

// 多选框选中数据
function handleSelectionChange(selection) {
  tokenList.value = selection.map(item => item.token)
  multiple.value = !selection.length
}

/** 查询登录日志列表 */
function getList() {
  loading.value = true
  listOnline(queryParams.value).then(response => {
    list.value = response.data
    total.value = response.total
    loading.value = false
  })
}

/** 搜索按钮操作 */
function handleQuery() {
  getList()
}

/** 重置按钮操作 */
function resetQuery() {
  handleQuery()
}

/** 强退按钮操作 */
function handleForceLogout(row) {
  let tokenLists = row.token ? [row.token] : tokenList.value
  modal.confirm('确定要进行踢出操作吗?"').then(function() {
    return forceLogout(tokenLists)
  }).then(() => {
    getList()
    modal.msgSuccess('强退成功')
  }).catch(() => {})
}

getList()
</script>
