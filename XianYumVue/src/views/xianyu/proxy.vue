<template>
  <div class="app-container">
    <query-form
      v-model="queryParams"
      v-model:show-search="showSearch"
      :fields="queryFields"
      :loading="loading"
      label-width="83px"
      @query="handleQuery"
      @reset="resetQuery"
    />

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
          type="primary"
          plain
          :icon="Plus"
          size="small"
          @click="handleAdd"
          v-hasPermi="['xianyu:proxy:save']"
        >新增</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="success"
          plain
          :icon="Edit"
          size="small"
          :disabled="single"
          @click="handleUpdate"
          v-hasPermi="['xianyu:proxy:update']"
        >修改</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          :icon="Delete"
          size="small"
          :disabled="multiple"
          @click="handleDelete"
          v-hasPermi="['xianyu:proxy:delete']"
        >删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-tooltip class="item" effect="light" content="当您对远程配置有做更改的时候，需要把数据刷入系统，保证客户端生效！" placement="top-start">
          <el-button plain v-hasPermi="['xianyu:proxy:flush']" size="small" :icon="Position" type="info" @click="flushProxy">刷入系统</el-button>
        </el-tooltip>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="proxyList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="序号" type="index" align="center" width="50" />
      <el-table-column label="客户端名称" align="center" prop="name" >
        <template #default="{ row }">
          <el-link type="primary" @click="toDetails(row.id)">{{ row.name }}</el-link>
        </template>
      </el-table-column>
      <el-table-column label="客户端秘钥" align="center" prop="id"  width="280"/>
      <el-table-column label="绑定账号" align="center" prop="bindUserName"/>
      <el-table-column label="连接状态" align="center" prop="status" width="180">
        <template #default="{ row }">
          <el-tag v-if="row.status === 0" size="small" type="danger">离线</el-tag>
          <el-tag v-else type="success" size="small">在线</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="登录次数" align="center" prop="loginCount"/>
      <el-table-column label="通知邮箱" align="center" prop="bindEmail" :show-overflow-tooltip="true"/>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="250px">
        <template #default="{ row }">
          <el-button
            size="small"
            type="primary"
            link
            :icon="ArrowUp"
            @click="sendEmail(row.id)"
            v-hasPermi="['xianyu:proxy:send-email']"
          >发送配置</el-button>
          <el-button
            size="small"
            type="primary"
            link
            :icon="ArrowDown"
            @click="downloadConfig(row.id)"
            v-hasPermi="['xianyu:proxy:download']"
          >生成配置</el-button>
          <el-button
            size="small"
            type="primary"
            link
            :icon="Edit"
            @click="handleUpdate(row)"
            v-hasPermi="['xianyu:proxy:update']"
          >修改</el-button>
          <el-button
            size="small"
            type="primary"
            link
            :icon="Delete"
            @click="handleDelete(row)"
            v-hasPermi="['xianyu:proxy:delete']"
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

    <!-- 添加或修改客户端管理对话框 -->
    <el-dialog :title="title" v-model="open" width="500px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="95px">
        <el-form-item label="客户端名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入客户端名称" />
        </el-form-item>
        <el-form-item label="上线通知" prop="notify">
          <el-radio-group v-model="form.notify">
            <el-radio :value=1>通知</el-radio>
            <el-radio :value=0>不通知</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="绑定用户" prop="bindUserId">
        <el-select v-model="form.bindUserId" placeholder="请绑定用户" filterable clearable>
          <el-option
            v-for="item in proxyUserData"
            :key="item.id"
            :label="`${item.username}`"
            :value="item.id"
          >
          </el-option>
        </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitForm">确 定</el-button>
          <el-button @click="cancel">取 消</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, ref, useTemplateRef } from 'vue'
import { useRouter } from 'vue-router'
import { listProxy, getProxy, delProxy, addProxy, updateProxy, sendConfigByEmail, flushProxy as flushProxyApi, getProxyBindUser } from '@/api/xianyu/proxy'
import modal from '@/plugins/modal'
import { download } from '@/utils/request'
import { Plus, Edit, Delete, Position, ArrowUp, ArrowDown } from '@element-plus/icons-vue'

defineOptions({ name: 'Proxy' })

const router = useRouter()
const formRef = useTemplateRef('form')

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
// 客户端管理表格数据
const proxyList = ref([])
const proxyUserData = ref([])
// 弹出层标题
const title = ref('')
// 是否显示弹出层
const open = ref(false)
// 查询参数
const queryParams = ref({
  pageNum: 1,
  pageSize: 10,
  name: null,
  id: null
})
// 表单参数
const form = ref({})
// 表单校验
const rules = {
  name: [
    { required: true, message: '客户端名称不能为空', trigger: 'blur' }
  ],
  notify: [
    { required: true, message: '上线通知不能为空', trigger: 'blur' }
  ],
  bindUserId: [
    { required: true, message: '请绑定用户', trigger: 'blur' }
  ]
}

const queryFields = computed(() => [
  { prop: 'name', label: '客户端名称', placeholder: '请输入客户端名称' },
  { prop: 'id', label: '客户端名称', placeholder: '请输入客户端名称' }
])

function getBindUserData(id) {
  getProxyBindUser(id).then(response => {
    proxyUserData.value = response.data
  })
}

function flushProxy() {
  modal.confirm('确定要把远程配置刷入系统吗？').then(function() {
    return flushProxyApi()
  }).then(() => {
    modal.msgSuccess('刷入系统成功')
  }).catch(() => {})
}

function downloadConfig(id) {
  const requestParams = {
    'id': id
  }
  download('xym-proxy/v1/proxy/downloadConfig', requestParams, 'config.ini')
}

function sendEmail(id) {
  sendConfigByEmail(id).then(response => {
    modal.msgSuccess('发送成功')
  })
}

function toDetails(id) {
  router.push({ name: 'Proxy-details', params: { 'proxyId': id } })
}

/** 查询客户端管理列表 */
function getList() {
  loading.value = true
  listProxy(queryParams.value).then(response => {
    proxyList.value = response.data
    total.value = response.total
    loading.value = false
  })
}

// 取消按钮
function cancel() {
  open.value = false
  reset()
}

// 表单重置
function reset() {
  form.value = {
    id: null,
    name: null,
    notify: 1
  }
  formRef.value?.resetFields()
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

/** 重置按钮操作 */
function resetQuery() {
  handleQuery()
}

// 多选框选中数据
function handleSelectionChange(selection) {
  ids.value = selection.map(item => item.id)
  single.value = selection.length!==1
  multiple.value = !selection.length
}

/** 新增按钮操作 */
function handleAdd() {
  reset()
  getBindUserData(null)
  open.value = true
  title.value = '添加客户端配置'
}

/** 修改按钮操作 */
function handleUpdate(row) {
  reset()
  const id = row.id || ids.value
  getBindUserData(id)
  getProxy(id).then(response => {
    form.value = response.data
    open.value = true
    title.value = '修改客户端配置'
  })
}

/** 提交按钮 */
function submitForm() {
  formRef.value.validate(valid => {
    if (valid) {
      if (form.value.id != null) {
        updateProxy(form.value).then(response => {
          modal.msgSuccess('修改成功')
          open.value = false
          getList()
        })
      } else {
        addProxy(form.value).then(response => {
          modal.msgSuccess('新增成功')
          open.value = false
          getList()
        })
      }
    }
  })
}

/** 删除按钮操作 */
function handleDelete(row) {
  const deleteIds = row.id ? [row.id] : ids.value
  modal.confirm('是否确认删除客户端配置数据？').then(function() {
    return delProxy(deleteIds)
  }).then(() => {
    getList()
    modal.msgSuccess('删除成功')
  }).catch(() => {})
}

getList()
</script>
<style rel="stylesheet/scss" lang="scss">
.proxy-table-expand {
  font-size: 0;
  margin-left: 2%;
}
.proxy-table-expand label {
  width: 150px;
  color: #99a9bf;
}
.proxy-table-expand .el-form-item {
  margin-right: 0;
  margin-bottom: 0;
  width: 50%;
}
</style>
