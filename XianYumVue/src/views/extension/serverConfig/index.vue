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
          v-hasPermi="['server-config:save']"
        >新增
        </el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="success"
          plain
          :icon="Edit"
          size="small"
          :disabled="single"
          @click="handleUpdate"
          v-hasPermi="['server-config:update']"
        >修改
        </el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          :icon="Delete"
          size="small"
          :disabled="multiple"
          @click="handleDelete"
          v-hasPermi="['server-config:delete']"
        >删除
        </el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="serverConfigList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center"/>
      <el-table-column label="序号" type="index" align="center" width="50"/>
      <el-table-column label="主机名称" align="center" prop="serverName"/>
      <el-table-column label="公网ip" align="center" prop="serverPublicIp">
        <template #default="{ row }">
          {{ row.serverPublicIp || '暂无' }}
        </template>
      </el-table-column>
      <el-table-column label="主机位置" align="center" prop="serverLocation">
        <template #default="{ row }">
          {{ row.serverLocation || '暂无' }}
        </template>
      </el-table-column>
      <el-table-column label="内网ip" align="center" prop="serverLanIp"/>
      <el-table-column label="类型" align="center" prop="tag">
        <template #default="{ row }">
          <dict-tag :options="dict.type.sys_server_tag" :value="row.tag"/>
        </template>
      </el-table-column>
      <el-table-column label="cpu核心数" align="center" prop="cpuNum"/>
      <el-table-column label="内存总量" align="center" prop="memTotal"/>
      <el-table-column label="创建日期" align="center" prop="createTime" width="180">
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
            v-hasPermi="['server-config:update']"
          >修改
          </el-button>
          <el-button
            size="small"
            type="primary"
            link
            :icon="Delete"
            @click="handleDelete(row)"
            v-hasPermi="['server-config:delete']"
          >删除
          </el-button>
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
    <el-dialog :title="title" v-model="open" width="800px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="95px">
        <el-row>
          <el-col :span="12">
            <el-form-item label="主机名称" prop="serverName">
              <el-input v-model="form.serverName" placeholder="请输入主机名称"/>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="类型" prop="tag">
              <el-select v-model="form.tag" placeholder="请选择类型" clearable>
                <el-option
                  v-for="dict in dict.type.sys_server_tag"
                  :key="dict.value"
                  :label="dict.label"
                  :value="dict.value"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="cpu核心数" prop="cpuNum">
              <el-input v-model="form.cpuNum" placeholder="请输入cpu核心数"/>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="内存总量" prop="memTotal">
              <el-input v-model="form.memTotal" placeholder="请输入内存总量"/>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="公网ip" prop="serverPublicIp">
              <el-input v-model="form.serverPublicIp" placeholder="请输入公网ip"/>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="内网ip" prop="serverLanIp">
              <el-input v-model="form.serverLanIp" placeholder="请输入内网ip"/>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="备注" prop="useRemark">
              <el-input v-model="form.useRemark" type="textarea" placeholder="请输入备注"/>
            </el-form-item>
          </el-col>
        </el-row>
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
import {
  getServerConfigPage,
  getServerConfigById, addServerConfig,
  updateServerConfig, delServerConfig
} from '@/api/extension/serverConfig'
import useDict from '@/utils/dict/useDict'
import modal from '@/plugins/modal'
import { Plus, Edit, Delete } from '@element-plus/icons-vue'

defineOptions({ name: 'serverConfig' })

const dict = useDict('sys_server_tag')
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
const serverConfigList = ref([])
// 弹出层标题
const title = ref('')
// 是否显示弹出层
const open = ref(false)
// 查询参数
const queryParams = ref({
  pageNum: 1,
  pageSize: 10,
  serverName: undefined,
  tag: undefined
})
// 表单参数
const form = ref({})
// 表单校验
const rules = {
  serverName: [
    { required: true, message: '主机名称不能为空', trigger: 'blur' }
  ],
  tag: [
    { required: true, message: '类型不能为空', trigger: 'blur' }
  ],
  memTotal: [
    { required: true, message: '内存总量不能为空', trigger: 'blur' }
  ],
  cpuNum: [
    { required: true, message: 'cpu核心数不能为空', trigger: 'blur' }
  ]
}

const queryFields = computed(() => [
  { prop: 'serverName', label: '主机名称', placeholder: '请输入主机名称' },
  { prop: 'tag', label: '类型', type: 'select', placeholder: '请选择类型', options: dict.type.sys_server_tag }
])

/** 查询客户端管理列表 */
function getList() {
  loading.value = true
  getServerConfigPage(queryParams.value).then(response => {
    serverConfigList.value = response.data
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
    id: undefined,
    serverName: undefined,
    tag: undefined,
    cpuNum: undefined,
    memTotal: undefined,
    serverPublicIp: undefined,
    serverLanIp: undefined,
    useRemark: undefined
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
  single.value = selection.length !== 1
  multiple.value = !selection.length
}

/** 新增按钮操作 */
function handleAdd() {
  reset()
  open.value = true
  title.value = '添加主机配置'
}

/** 修改按钮操作 */
function handleUpdate(row) {
  reset()
  const id = row.id || ids.value
  getServerConfigById(id).then(response => {
    form.value = response.data
    open.value = true
    title.value = '修改主机配置'
  })
}

/** 提交按钮 */
function submitForm() {
  formRef.value.validate(valid => {
    if (valid) {
      if (form.value.id != null) {
        updateServerConfig(form.value).then(response => {
          modal.msgSuccess('修改成功')
          open.value = false
          getList()
        })
      } else {
        addServerConfig(form.value).then(response => {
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
  modal.confirm('是否确认删除主机配置数据？').then(function() {
    return delServerConfig(deleteIds)
  }).then(() => {
    getList()
    modal.msgSuccess('删除成功')
  }).catch(() => {
  })
}

getList()
</script>
