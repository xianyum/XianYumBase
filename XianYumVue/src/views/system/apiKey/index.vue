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
          v-hasPermi="['system:apiKey:save']"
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
          v-hasPermi="['system:apiKey:update']"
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
          v-hasPermi="['system:apiKey:delete']"
        >删除</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="apiKeyList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="序号" type="index" align="center" width="50" />
      <el-table-column label="名称" align="center" prop="title" :show-overflow-tooltip="true" />
      <el-table-column label="ApiKey" align="center" prop="apiKey" width="240">
        <template #default="{ row }">
          <div class="api-key-cell">
            <el-tooltip :content="row.apiKey" placement="top">
              <span class="api-key-text">{{ row.apiKey }}</span>
            </el-tooltip>
            <el-button
              type="primary"
              link
              size="small"
              :icon="DocumentCopy"
              title="复制"
              v-clipboard:copy="row.apiKey"
              v-clipboard:success="handleCopySuccess"
            />
          </div>
        </template>
      </el-table-column>
      <el-table-column label="介绍" align="center" prop="intro" :show-overflow-tooltip="true" />
      <el-table-column label="归属账号" align="center" prop="loginId">
        <template #default="{ row }">
          <span>{{ userMap[row.loginId] || row.loginId }}</span>
        </template>
      </el-table-column>
      <el-table-column label="授权范围" align="center" prop="scopes">
        <template #default="{ row }">
          <el-tag
            v-for="item in row.scopes"
            :key="item"
            size="small"
            style="margin-right: 4px"
          >{{ item }}</el-tag>
          <span v-if="!row.scopes || row.scopes.length === 0">-</span>
        </template>
      </el-table-column>
      <el-table-column label="到期时间" align="center" prop="expiresTime" width="160">
        <template #default="{ row }">
          <el-tag v-if="isNeverExpires(row.expiresTime)" size="small" type="warning">永不过期</el-tag>
          <span v-else>{{ parseTime(row.expiresTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" align="center" prop="isValid" width="80">
        <template #default="{ row }">
          <el-tag v-if="row.isValid" size="small" type="success">生效</el-tag>
          <el-tag v-else size="small" type="danger">禁用</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="创建时间" align="center" prop="createTime" width="160">
        <template #default="{ row }">
          <span>{{ parseTime(row.createTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="150">
        <template #default="{ row }">
          <el-button
            size="small"
            type="primary"
            link
            :icon="Edit"
            @click="handleUpdate(row)"
            v-hasPermi="['system:apiKey:update']"
          >修改</el-button>
          <el-button
            size="small"
            type="primary"
            link
            :icon="Delete"
            @click="handleDelete(row)"
            v-hasPermi="['system:apiKey:delete']"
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

    <!-- 添加或修改 API Key 对话框 -->
    <el-dialog :title="title" v-model="open" width="600px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="ApiKey" prop="apiKey">
          <el-input
            v-model="form.apiKey"
            :disabled="form.id != null"
            placeholder="留空则由系统自动生成"
          />
        </el-form-item>
        <el-form-item label="名称" prop="title">
          <el-input v-model="form.title" placeholder="请输入名称" />
        </el-form-item>
        <el-form-item label="归属账号" prop="loginId">
          <el-select
            v-model="form.loginId"
            :disabled="form.id != null"
            placeholder="请选择归属账号"
            filterable
            style="width: 100%"
          >
            <el-option
              v-for="item in userOptions"
              :key="item.id"
              :label="formatUserLabel(item)"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="介绍" prop="intro">
          <el-input v-model="form.intro" type="textarea" :rows="3" placeholder="请输入用途描述" />
        </el-form-item>
        <el-form-item label="授权范围" prop="scopes">
          <el-select
            v-model="form.scopes"
            multiple
            clearable
            filterable
            allow-create
            default-first-option
            placeholder="可不选，输入后回车创建，如 userinfo、chat"
            style="width: 100%"
          >
            <el-option v-for="item in scopeOptions" :key="item" :label="item" :value="item" />
          </el-select>
        </el-form-item>
        <el-form-item label="到期时间" prop="expiresTime">
          <el-radio-group v-model="form.expiresType" @change="handleExpiresTypeChange">
            <el-radio value="never">永不过期</el-radio>
            <el-radio value="custom">指定时间</el-radio>
          </el-radio-group>
          <el-date-picker
            v-if="form.expiresType === 'custom'"
            v-model="form.expiresTime"
            type="datetime"
            value-format="timestamp"
            :disabled-date="expiresTimePickerOptions.disabledDate"
            placeholder="请选择到期时间"
            style="width: 200px; margin-left: 10px"
          />
        </el-form-item>
        <el-form-item label="状态" prop="isValid">
          <el-switch v-model="form.isValid" active-text="生效" inactive-text="禁用" />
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
import { listApiKey, getApiKey, addApiKey, updateApiKey, delApiKey, getScopeList } from '@/api/system/apiKey'
import { listUser } from '@/api/system/user'
import modal from '@/plugins/modal'
import { parseTime } from '@/utils/ruoyi'
import { Plus, Edit, Delete, DocumentCopy } from '@element-plus/icons-vue'

defineOptions({ name: 'ApiKey' })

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
// API Key 表格数据
const apiKeyList = ref([])
// 用户下拉数据
const userOptions = ref([])
// 用户ID与账号映射
const userMap = ref({})
// 授权范围可选项
const scopeOptions = ref([])
// 到期时间禁止选择今天之前的日期
const expiresTimePickerOptions = {
  disabledDate(time) {
    return time.getTime() < new Date().setHours(0, 0, 0, 0)
  }
}
// 弹出层标题
const title = ref('')
// 是否显示弹出层
const open = ref(false)
// 查询参数
const queryParams = ref({
  pageNum: 1,
  pageSize: 10,
  title: undefined,
  apiKey: undefined,
  isValid: undefined
})
// 表单参数
const form = ref({})
// 表单校验
const rules = {
  title: [
    { required: true, message: '名称不能为空', trigger: 'blur' }
  ],
  loginId: [
    { required: true, message: '请选择归属账号', trigger: 'change' }
  ],
  expiresTime: [
    { validator: validateExpiresTime, trigger: 'change' }
  ]
}

const queryFields = computed(() => [
  { prop: 'title', label: '名称', placeholder: '请输入名称', width: 200 },
  { prop: 'apiKey', label: 'ApiKey', placeholder: '请输入 ApiKey', width: 200 },
  {
    prop: 'isValid',
    label: '状态',
    type: 'select',
    placeholder: '全部',
    width: 200,
    options: [
      { label: '生效', value: true },
      { label: '禁用', value: false }
    ]
  }
])

/** 查询 API Key 列表 */
function getList() {
  loading.value = true
  listApiKey(queryParams.value).then(response => {
    apiKeyList.value = response.data || []
    total.value = response.total
    loading.value = false
  }).catch(() => {
    loading.value = false
  })
}

/** 获取用户下拉数据 */
function getUserOptions() {
  listUser({ pageNum: 1, pageSize: 10000 }).then(response => {
    userOptions.value = response.data || []
    const userMapData = {}
    userOptions.value.forEach(item => {
      userMapData[item.id] = item.username
    })
    userMap.value = userMapData
  })
}

/** 获取授权范围下拉数据 */
function getScopeOptions() {
  getScopeList().then(response => {
    scopeOptions.value = response.data || []
  })
}

/** 是否永不过期 */
function isNeverExpires(value) {
  if (value === null || value === undefined || value === '') {
    return true
  }
  return Number(value) === -1
}

function formatUserLabel(user) {
  return user.nickName ? `${user.username}（${user.nickName}）` : user.username
}

/** 到期时间校验 */
function validateExpiresTime(rule, value, callback) {
  if (form.value.expiresType === 'custom' && !value) {
    callback(new Error('请选择到期时间'))
  } else if (form.value.expiresType === 'custom' && Number(value) <= Date.now()) {
    callback(new Error('到期时间必须晚于当前时间'))
  } else {
    callback()
  }
}

/** 切换到期类型 */
function handleExpiresTypeChange(value) {
  if (value === 'never') {
    form.value.expiresTime = undefined
  }
}

/** 复制成功 */
function handleCopySuccess() {
  modal.msgSuccess('复制成功')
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
    apiKey: undefined,
    title: undefined,
    intro: undefined,
    loginId: undefined,
    scopes: [],
    expiresType: 'never',
    expiresTime: undefined,
    isValid: true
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
  title.value = '添加ApiKey'
}

/** 修改按钮操作 */
function handleUpdate(row) {
  reset()
  const id = row.id || ids.value[0]
  getApiKey(id).then(response => {
    const data = response.data
    const neverExpires = isNeverExpires(data.expiresTime)
    form.value = {
      id: data.id,
      apiKey: data.apiKey,
      title: data.title,
      intro: data.intro,
      loginId: data.loginId,
      scopes: data.scopes || [],
      expiresType: neverExpires ? 'never' : 'custom',
      expiresTime: neverExpires ? undefined : data.expiresTime,
      isValid: data.isValid !== false
    }
    open.value = true
    title.value = '修改ApiKey'
  })
}

/** 提交按钮 */
function submitForm() {
  formRef.value.validate(valid => {
    if (!valid) {
      return
    }
    const payload = {
      title: form.value.title,
      intro: form.value.intro,
      scopes: form.value.scopes,
      expiresTime: form.value.expiresType === 'never' ? -1 : form.value.expiresTime,
      isValid: form.value.isValid
    }
    if (form.value.id != null) {
      payload.id = form.value.id
      updateApiKey(payload).then(() => {
        modal.msgSuccess('修改成功')
        open.value = false
        getList()
      })
    } else {
      payload.apiKey = form.value.apiKey
      payload.loginId = form.value.loginId
      addApiKey(payload).then(() => {
        modal.msgSuccess('新增成功')
        open.value = false
        getList()
      })
    }
  })
}

/** 删除按钮操作 */
function handleDelete(row) {
  const delIds = row.id ? [row.id] : ids.value
  modal.confirm('是否确认删除选中的ApiKey？').then(() => {
    return delApiKey(delIds)
  }).then(() => {
    getList()
    modal.msgSuccess('删除成功')
  }).catch(() => {})
}

getList()
getUserOptions()
getScopeOptions()
</script>

<style scoped>
.api-key-cell {
  display: flex;
  align-items: center;
}

.api-key-text {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
  text-align: left;
}
</style>
