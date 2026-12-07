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
    >
      <template #field-serverConfigId>
        <el-select v-model="queryParams.serverConfigId" placeholder="请选择主机" clearable style="width: 130px">
          <el-option
            v-for="server in serverConfigList"
            :key="server.id"
            :label="server.serverName+'-'+server.serverLanIp"
            :value="server.id"
          />
        </el-select>
      </template>
    </query-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
          type="primary"
          plain
          :icon="Plus"
          size="small"
          @click="handleAdd"
          v-hasPermi="['server-port-config:save']"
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
          v-hasPermi="['server-port-config:update']"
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
          v-hasPermi="['server-port-config:delete']"
        >删除
        </el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="serverPortConfigList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center"/>
      <el-table-column label="序号" type="index" align="center" width="50"/>
      <el-table-column label="主机名" align="center" prop="serverName"/>
      <el-table-column label="端口" align="center" prop="port"/>
      <el-table-column label="用途" align="center" prop="remark"  :show-overflow-tooltip="true"/>
<!--      <el-table-column label="访问url" align="center" prop="accessUrl"/>-->
      <el-table-column label="启动命令" align="center" prop="startCommand"  :show-overflow-tooltip="true"/>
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
            v-hasPermi="['server-port-config:update']"
          >修改
          </el-button>
          <el-button
            size="small"
            type="primary"
            link
            :icon="Delete"
            @click="handleDelete(row)"
            v-hasPermi="['server-port-config:delete']"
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
            <el-form-item label="主机" prop="serverConfigId">
              <el-select v-model="form.serverConfigId" placeholder="请选择主机" clearable>
                <el-option
                  v-for="server in serverConfigList"
                  :key="server.id"
                  :label="server.serverName+'-'+server.serverLanIp"
                  :value="server.id"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="端口" prop="port">
              <el-input v-model="form.port" placeholder="请输入端口"/>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item label="用途" prop="remark">
              <el-input v-model="form.remark" type="textarea" placeholder="用途"/>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item label="启动命令" prop="startCommand">
              <el-input v-model="form.startCommand" type="textarea" placeholder="请输入启动命令"/>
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
  getServerPortConfigPage,
  getServerPortConfigById, delServerPortConfig,
  addServerPortConfig, updateServerPortConfig
} from '@/api/extension/serverPortConfig.js'
import { getServerConfigList } from '@/api/extension/serverConfig'
import modal from '@/plugins/modal'
import { parseTime } from '@/utils/ruoyi'
import { Plus, Edit, Delete } from '@element-plus/icons-vue'

defineOptions({ name: 'serverPortConfig' })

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
const serverPortConfigList = ref([])
// 弹出层标题
const title = ref('')
// 是否显示弹出层
const open = ref(false)
// 查询参数
const queryParams = ref({
  pageNum: 1,
  pageSize: 10,
  serverConfigId: undefined,
  port: undefined
})
// 表单参数
const form = ref({})
// 表单校验
const rules = {
  serverConfigId: [
    { required: true, message: '主机不能为空', trigger: 'blur' }
  ],
  port: [
    { required: true, message: '端口不能为空', trigger: 'blur' }
  ]
}

const queryFields = computed(() => [
  { prop: 'serverConfigId', label: '主机', type: 'select', placeholder: '请选择主机' },
  { prop: 'port', label: '端口', placeholder: '请输入端口' }
])

function getServerConfigLists(){
  getServerConfigList().then(res => {
    serverConfigList.value = res.data
  })
}

/** 查询客户端端口管理列表 */
function getList() {
  loading.value = true
  getServerPortConfigPage(queryParams.value).then(response => {
    serverPortConfigList.value = response.data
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
    serverConfigId: undefined,
    port: undefined,
    remark: undefined,
    accessUrl: undefined,
    startCommand: undefined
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
  title.value = '添加端口配置'
}

/** 修改按钮操作 */
function handleUpdate(row) {
  reset()
  const id = row.id || ids.value
  getServerPortConfigById(id).then(response => {
    form.value = response.data
    open.value = true
    title.value = '修改端口配置'
  })
}

/** 提交按钮 */
function submitForm() {
  formRef.value.validate(valid => {
    if (valid) {
      if (form.value.id != null) {
        updateServerPortConfig(form.value).then(response => {
          modal.msgSuccess('修改成功')
          open.value = false
          getList()
        })
      } else {
        addServerPortConfig(form.value).then(response => {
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
  modal.confirm('是否确认删除端口配置数据？').then(function() {
    return delServerPortConfig(deleteIds)
  }).then(() => {
    getList()
    modal.msgSuccess('删除成功')
  }).catch(() => {
  })
}

getServerConfigLists()
getList()
</script>
