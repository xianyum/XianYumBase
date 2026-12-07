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
          type="primary"
          plain
          :icon="Plus"
          size="small"
          @click="handleAdd"
          v-hasPermi="['xianyu:proxy-details:save']"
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
          v-hasPermi="['xianyu:proxy-details:update']"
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
          v-hasPermi="['xianyu:proxy-details:delete']"
        >删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-tooltip class="item" effect="light" content="当您对远程配置有做更改的时候，需要把数据刷入系统，保证客户端生效！" placement="top-start">
          <el-button plain v-hasPermi="['xianyu:proxy:flush']" size="small" :icon="Position" type="info" @click="flushProxy">刷入系统</el-button>
        </el-tooltip>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="detailsList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="序号" type="index" align="center" width="50"/>
      <el-table-column label="客户端名称" align="center" prop="proxyName" />
      <el-table-column label="代理名称" align="center" prop="name" />
      <el-table-column label="公网端口" align="center" prop="inetPort" />
      <el-table-column label="本地代理信息" align="center" prop="lan" />
      <el-table-column label="写入量" align="center" prop="writeBytesStr" />
      <el-table-column label="读取量" align="center" prop="readBytesStr" />
      <el-table-column label="当前连接数" align="center" prop="connectCount" />
      <el-table-column label="创建时间" align="center" prop="createTime" width="180">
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
            :icon="Edit"
            @click="handleUpdate(row)"
            v-hasPermi="['xianyu:proxy-details:update']"
          >修改</el-button>
          <el-button
            size="small"
            type="primary"
            link
            :icon="Delete"
            @click="handleDelete(row)"
            v-hasPermi="['xianyu:proxy-details:delete']"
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

    <!-- 添加或修改客户端配置详细对话框 -->
    <el-dialog :title="title" v-model="open" width="500px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="客户端名称" prop="proxyId">
          <el-select v-model="form.proxyId" placeholder="请选择客户端" filterable :disabled="form.id">
            <el-option
              v-for="item in proxyList"
              :key="item.id"
              :label="item.name"
              :value="item.id">
            </el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="代理名称" prop="name">
          <el-input v-model="form.name" placeholder="代理名称"></el-input>
        </el-form-item>
        <el-form-item label="公网端口" prop="inetPort">
          <el-input v-model="form.inetPort" placeholder="公网端口(不填默认生成)" onkeyup="value=value.replace(/[^\d]/g,'')"
                    @blur="inetPortChange"></el-input>
        </el-form-item>
        <el-form-item label="代理地址" prop="lan">
          <el-input v-model="form.lan" placeholder="代理地址，格式ip:port"></el-input>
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
import { useRoute } from 'vue-router'
import { listDetails, getDetails, delDetails, addDetails, updateDetails } from '@/api/xianyu/proxyDetails'
import { flushProxy as flushProxyApi, getAllProxyList as getAllProxyListApi } from '@/api/xianyu/proxy'
import modal from '@/plugins/modal'
import { parseTime } from '@/utils/ruoyi'
import { Plus, Edit, Delete, Position } from '@element-plus/icons-vue'

defineOptions({ name: 'Details' })

const route = useRoute()
const formRef = useTemplateRef('form')

const proxyList = ref([])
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
// 弹出层标题
const title = ref('')
// 是否显示弹出层
const open = ref(false)
// 查询参数
const queryParams = ref({
  pageNum: 1,
  pageSize: 10,
  inetPort: null,
  proxyId: null,
  proxyName: null
})
// 表单参数
const form = ref({})
// 表单校验
const rules = {
  name: [
    { required: true, message: '代理名称不能为空', trigger: 'blur' }
  ],
  lan: [
    { required: true, message: '代理地址不能为空', trigger: 'blur' }
  ],
  proxyId: [
    { required: true, message: '请选择客户端', trigger: 'blur' }
  ]
}

const queryFields = computed(() => [
  { prop: 'proxyName', label: '客户端名称', placeholder: '请输入客户端秘钥' },
  { prop: 'proxyId', label: '客户端秘钥', placeholder: '请输入客户端秘钥' },
  { prop: 'inetPort', label: '公网端口', placeholder: '请输入公网端口  ' }
])

function getAllProxyList() {
  getAllProxyListApi().then(res => {
    proxyList.value = res.data
  })
}

function inetPortChange(e) {
  form.value.inetPort = e.target.value
}

function flushProxy() {
  modal.confirm('确定要把远程配置刷入系统吗？').then(function() {
    return flushProxyApi()
  }).then(() => {
    modal.msgSuccess('刷入系统成功')
  }).catch(() => {})
}

/** 查询客户端配置详细列表 */
function getList() {
  loading.value = true
  listDetails(queryParams.value).then(response => {
    detailsList.value = response.data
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
    proxyId: null,
    inetPort: null,
    lan: null,
    name: null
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
  queryParams.value.proxyId = undefined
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
  open.value = true
  title.value = '添加代理配置'
}

/** 修改按钮操作 */
function handleUpdate(row) {
  reset()
  const id = row.id || ids.value
  getDetails(id).then(response => {
    form.value = response.data
    open.value = true
    title.value = '修改代理配置'
  })
}

/** 提交按钮 */
function submitForm() {
  formRef.value.validate(valid => {
    if (valid) {
      if (form.value.id != null) {
        updateDetails(form.value).then(response => {
          modal.msgSuccess('修改成功')
          open.value = false
          getList()
        })
      } else {
        addDetails(form.value).then(response => {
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
  modal.confirm('是否确认删除代理配置数据？').then(function() {
    return delDetails(deleteIds)
  }).then(() => {
    getList()
    modal.msgSuccess('删除成功')
  }).catch(() => {})
}

queryParams.value.proxyId = route.params.proxyId
getList()
getAllProxyList()
</script>
