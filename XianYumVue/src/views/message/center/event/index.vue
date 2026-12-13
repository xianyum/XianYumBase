<template>
  <div class="app-container mc-page">
    <div class="mc-note">
      <b>事件定义</b>用于配置一类业务通知的规则和内容模板。业务方按<b>事件编码</b>触发通知，系统自动套用模板并生成消息；
      修改模板不会影响已发送的历史消息。跳转地址支持统一配置，也可按 App / PC 分别配置；开启广播后消息将发送给全部用户，
      不能同时指定用户或角色。
    </div>

    <el-card class="mc-card" shadow="never">
      <template #header>
        <div class="mc-card-header">
          <span>事件定义</span>
          <el-button
            type="primary"
            size="small"
            :icon="Plus"
            v-hasPermi="['message:event:save']"
            @click="openEventDialog()"
          >新建事件</el-button>
        </div>
      </template>

      <query-form
        v-model="queryParams"
        class="mc-filter"
        :fields="queryFields"
        :loading="loading"
        @query="handleQuery"
        @reset="resetQuery"
      />

      <div class="mc-table-wrap">
        <el-table v-loading="loading" :data="list" size="small" row-key="id">
          <el-table-column label="事件编码" prop="eventCode" width="230" align="center" show-overflow-tooltip>
            <template #default="{ row }">
              <span class="mc-mono">{{ row.eventCode }}</span>
            </template>
          </el-table-column>
          <el-table-column label="名称" prop="eventName" min-width="160" align="center" show-overflow-tooltip />
          <el-table-column label="业务域" prop="bizType" width="100" align="center">
            <template #default="{ row }">
              <dict-tag v-if="row.bizType" :options="dict.type.msg_biz_type" :value="row.bizType" />
              <span v-else>-</span>
            </template>
          </el-table-column>
          <el-table-column label="变量" width="80" align="center">
            <template #default="{ row }">{{ parseVariableSchema(row.variableSchema).length }} 个</template>
          </el-table-column>
          <el-table-column label="广播" width="80" align="center">
            <template #default="{ row }">
              <dict-tag :options="dict.type.msg_allow_broadcast" :value="row.allowBroadcast" />
            </template>
          </el-table-column>
          <el-table-column label="关联通知组" min-width="180" align="center">
            <template #default="{ row }">
              <div v-if="canViewGroups && rowGroupNames(row).length" class="mc-member-tags mc-member-tags--center">
                <el-tag
                  v-for="(name, index) in rowGroupNames(row)"
                  :key="`${row.eventCode}-${index}`"
                  size="small"
                  type="info"
                  class="mc-tag-gap"
                >{{ name }}</el-tag>
              </div>
              <el-tag v-else-if="canViewGroups" size="small" type="warning">未绑定</el-tag>
              <span v-else class="mc-muted">-</span>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="80" align="center">
            <template #default="{ row }">
              <dict-tag :options="dict.type.msg_status" :value="row.status" />
            </template>
          </el-table-column>
          <el-table-column label="操作" width="160" fixed="right" align="center" class-name="small-padding fixed-width">
            <template #default="{ row }">
              <el-button
                size="small"
                type="primary"
                link
                :icon="Edit"
                v-hasPermi="['message:event:update']"
                @click="openEventDialog(row)"
              >编辑</el-button>
              <el-button
                size="small"
                type="primary"
                link
                :icon="Delete"
                v-hasPermi="['message:event:delete']"
                @click="handleDelete(row)"
              >删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <pagination
        v-show="total > 0"
        :total="total"
        v-model:page="queryParams.pageNum"
        v-model:limit="queryParams.pageSize"
        @pagination="getList"
      />
    </el-card>

    <!-- 新增/编辑事件 -->
    <el-dialog
      v-model="eventDialogVisible"
      :title="eventDialogTitle"
      width="900px"
      top="5vh"
      class="mc-event-dialog"
      append-to-body
      destroy-on-close
    >
      <el-form
        ref="eventFormRef"
        :model="eventForm"
        :rules="eventRules"
        label-width="118px"
      >
        <div class="mc-form-grid">
          <el-form-item prop="eventCode">
            <template #label>
              <span>事件编码<help-tip content="仅允许大写字母、数字和下划线" /></span>
            </template>
            <el-input
              v-model="eventForm.eventCode"
              :disabled="!!eventForm.id"
              placeholder="大写+下划线，如 ORDER_SHIP_NOTIFY"
              @input="onEventCodeInput"
            />
          </el-form-item>
          <el-form-item label="事件名称" prop="eventName">
            <el-input v-model="eventForm.eventName" placeholder="管理端展示名称" />
          </el-form-item>
        </div>

        <div class="mc-form-grid-3">
          <el-form-item label="业务域" prop="bizType">
            <el-select v-model="eventForm.bizType" placeholder="选择业务域" style="width: 100%">
              <el-option
                v-for="item in dict.type.msg_biz_type"
                :key="item.value"
                :label="item.label"
                :value="item.value"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="状态">
            <el-select v-model="eventForm.status" style="width: 100%">
              <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <template #label>
              <span>允许广播<help-tip :content="['开启后通知发给全部用户', '关闭后只能发给指定用户或角色']" /></span>
            </template>
            <el-switch v-model="eventForm.allowBroadcast" :active-value="1" :inactive-value="0" />
          </el-form-item>
        </div>

        <el-form-item label="默认标题模板" prop="defaultTitle">
          <el-input v-model="eventForm.defaultTitle" maxlength="255" show-word-limit placeholder="支持 {var} 占位符" />
        </el-form-item>
        <el-form-item label="默认正文模板" prop="defaultContent">
          <el-input
            v-model="eventForm.defaultContent"
            type="textarea"
            :rows="3"
            placeholder="支持 {var} 占位符，仅做变量替换，不执行表达式"
          />
        </el-form-item>
        <el-form-item label="默认摘要模板">
          <el-input v-model="eventForm.defaultSummary" maxlength="255" placeholder="为空时截取正文前 100 字" />
        </el-form-item>

        <el-form-item prop="defaultJumpPath">
          <template #label>
            <span>通用跳转模板<help-tip content="支持 http(s):// 绝对地址，或以 {变量} 提供完整地址；相对路由请填写下方 App/PC 字段" /></span>
          </template>
          <el-input v-model="eventForm.defaultJumpPath" placeholder="https://x.xianyum.cn/#/pages/order/detail?orderId={orderNo}" />
        </el-form-item>
        <div class="mc-form-grid">
          <el-form-item prop="defaultJumpPathApp">
            <template #label>
              <span>App 跳转<help-tip content="相对路由，以 / 开头；为空回退通用跳转" /></span>
            </template>
            <el-input v-model="eventForm.defaultJumpPathApp" placeholder="/pages/order/detail?orderId={orderNo}" />
          </el-form-item>
          <el-form-item prop="defaultJumpPathPc">
            <template #label>
              <span>PC 跳转<help-tip content="相对路由，以 / 开头；为空回退通用跳转" /></span>
            </template>
            <el-input v-model="eventForm.defaultJumpPathPc" placeholder="/system/order/detail?orderNo={orderNo}" />
          </el-form-item>
        </div>

        <el-form-item required>
          <template #label>
            <span>变量定义<help-tip content="变量名用于模板占位符 {var}，发送时按名称替换" /></span>
          </template>
          <div style="width: 100%">
            <div class="mc-var-editor">
              <div class="mc-var-head">
                <span><span class="mc-required">*</span>变量名</span>
                <span>类型</span>
                <span>必填</span>
                <span>说明</span>
                <span>示例</span>
                <span />
              </div>
              <div v-for="(variable, index) in eventForm.variables" :key="index" class="mc-var-row">
                <el-input v-model="variable.name" placeholder="orderNo" />
                <el-select v-model="variable.type">
                  <el-option
                    v-for="type in dict.type.msg_variable_type"
                    :key="type.value"
                    :label="type.label"
                    :value="type.value"
                  />
                </el-select>
                <el-checkbox v-model="variable.required">必填</el-checkbox>
                <el-input v-model="variable.description" placeholder="说明" />
                <el-input v-model="variable.example" placeholder="示例" />
                <el-button link type="danger" :icon="Delete" @click="removeVariable(index)" />
              </div>
            </div>
            <el-button class="mc-var-add" link type="primary" :icon="Plus" @click="addVariable">添加变量</el-button>
          </div>
        </el-form-item>

        <el-form-item label="备注">
          <el-input v-model="eventForm.remark" maxlength="255" placeholder="选填" />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="eventDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitEvent">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onActivated, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Delete, Edit, Plus } from '@element-plus/icons-vue'
import { checkPermi } from '@/utils/permission'
import HelpTip from '../components/HelpTip.vue'
import {
  deleteEvent,
  getEventPage,
  saveEvent,
  updateEvent
} from '@/api/message/center'
import useDict from '@/utils/dict/useDict'
import {
  isAbsoluteUrl,
  isRelativeRoute,
  isValidGeneralJump,
  parseVariableSchema,
  toDictOptions,
  toUpperCode
} from '@/utils/messageCenter'

defineOptions({ name: 'MessageCenterEvent' })

const dict = useDict('msg_channel_type', 'msg_status', 'msg_variable_type', 'msg_allow_broadcast', 'msg_biz_type')
/** 状态字典转数字选项，表单与查询统一用 0/1 */
const statusOptions = computed(() => toDictOptions(dict.type.msg_status, { numeric: true }))

const loading = ref(false)
const submitting = ref(false)
const total = ref(0)
const list = ref([])
const queryParams = ref({
  pageNum: 1,
  pageSize: 10,
  eventCode: '',
  eventName: '',
  bizType: '',
  status: ''
})

const canViewGroups = ref(
  checkPermi(['message:notify-group:page']) && checkPermi(['message:notify-group:query'])
)

const queryFields = computed(() => [
  { prop: 'eventCode', label: '事件编码' },
  { prop: 'eventName', label: '事件名称' },
  {
    prop: 'bizType',
    label: '业务域',
    type: 'select',
    options: dict.type.msg_biz_type
  },
  { prop: 'status', label: '状态', type: 'select', options: statusOptions.value }
])

const eventDialogVisible = ref(false)
const eventDialogTitle = ref('新建事件')
const eventFormRef = ref()
const eventForm = ref(createEmptyEvent())

function createEmptyEvent() {
  return {
    id: '',
    eventCode: '',
    eventName: '',
    bizType: '',
    defaultTitle: '',
    defaultContent: '',
    defaultSummary: '',
    defaultJumpPath: '',
    defaultJumpPathApp: '',
    defaultJumpPathPc: '',
    allowBroadcast: 0,
    status: 0,
    remark: '',
    variables: [{ name: '', type: 'string', required: true, description: '', example: '' }]
  }
}

function validateGeneralJump(rule, value, callback) {
  if (!value) {
    callback()
    return
  }
  if (!isValidGeneralJump(value)) {
    callback(new Error('通用跳转仅允许以 http:// 或 https:// 开头，或以 {变量} 提供完整地址；相对路由请填写 uniapp / PC 端跳转'))
    return
  }
  callback()
}

function validateEndJump(rule, value, callback) {
  if (!value) {
    callback()
    return
  }
  if (!isRelativeRoute(value) && !isAbsoluteUrl(value)) {
    callback(new Error('请填写以 / 开头的相对路由，或 http(s):// 绝对地址'))
    return
  }
  callback()
}

function onEventCodeInput(value) {
  eventForm.value.eventCode = toUpperCode(value)
}

const eventRules = {
  eventCode: [
    { required: true, message: '事件编码不能为空', trigger: 'blur' },
    { pattern: /^[A-Z0-9_]{2,64}$/, message: '只允许大写字母、数字和下划线（2-64 位）', trigger: ['blur', 'change'] }
  ],
  eventName: [{ required: true, message: '事件名称不能为空', trigger: 'blur' }],
  bizType: [{ required: true, message: '请选择业务域', trigger: 'change' }],
  defaultTitle: [{ required: true, message: '默认标题模板不能为空', trigger: 'blur' }],
  defaultContent: [{ required: true, message: '默认正文模板不能为空', trigger: 'blur' }],
  defaultJumpPath: [{ validator: validateGeneralJump, trigger: 'blur' }],
  defaultJumpPathApp: [{ validator: validateEndJump, trigger: 'blur' }],
  defaultJumpPathPc: [{ validator: validateEndJump, trigger: 'blur' }]
}

function buildQueryParams() {
  const params = {
    pageNum: queryParams.value.pageNum,
    pageSize: queryParams.value.pageSize
  }
  if (queryParams.value.eventCode) params.eventCode = queryParams.value.eventCode
  if (queryParams.value.eventName) params.eventName = queryParams.value.eventName
  if (queryParams.value.bizType) params.bizType = queryParams.value.bizType
  if (queryParams.value.status !== '' && queryParams.value.status !== null) params.status = queryParams.value.status
  return params
}

async function getList() {
  loading.value = true
  try {
    const res = await getEventPage(buildQueryParams())
    list.value = res.data || []
    total.value = Number(res.total || 0)
  } finally {
    loading.value = false
  }
}

function rowGroupNames(row) {
  return Array.isArray(row.groupNames) ? row.groupNames : []
}

function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

function resetQuery() {
  handleQuery()
}

function normalizeVariables(schema) {
  const list = parseVariableSchema(schema)
  if (!list.length) {
    return [{ name: '', type: 'string', required: true, description: '', example: '' }]
  }
  return list.map(item => ({
    name: item.name || '',
    type: item.type || 'string',
    required: !!item.required,
    description: item.description || '',
    example: item.example || ''
  }))
}

function openEventDialog(row) {
  if (row) {
    eventDialogTitle.value = '编辑事件'
    eventForm.value = {
      id: row.id,
      eventCode: row.eventCode,
      eventName: row.eventName,
      bizType: row.bizType || '',
      defaultTitle: row.defaultTitle || '',
      defaultContent: row.defaultContent || '',
      defaultSummary: row.defaultSummary || '',
      defaultJumpPath: row.defaultJumpPath || '',
      defaultJumpPathApp: row.defaultJumpPathApp || '',
      defaultJumpPathPc: row.defaultJumpPathPc || '',
      allowBroadcast: row.allowBroadcast ?? 0,
      status: row.status ?? 0,
      remark: row.remark || '',
      variables: normalizeVariables(row.variableSchema)
    }
  } else {
    eventDialogTitle.value = '新建事件'
    eventForm.value = createEmptyEvent()
  }
  eventDialogVisible.value = true
}

function addVariable() {
  eventForm.value.variables.push({ name: '', type: 'string', required: false, description: '', example: '' })
}

function removeVariable(index) {
  eventForm.value.variables.splice(index, 1)
}

function buildVariableSchema() {
  const variables = eventForm.value.variables
    .filter(item => item.name && item.name.trim())
    .map(item => ({
      name: item.name.trim(),
      type: item.type || 'string',
      required: !!item.required,
      description: item.description ? item.description.trim() : '',
      example: item.example ? item.example.trim() : ''
    }))
  const names = variables.map(item => item.name)
  if (new Set(names).size !== names.length) {
    ElMessage.error('变量名重复，请修改后再保存')
    return null
  }
  return JSON.stringify(variables)
}

function validateVariables() {
  const variables = eventForm.value.variables
  if (!variables.length) {
    ElMessage.error('请至少配置一个变量')
    return false
  }
  for (let index = 0; index < variables.length; index += 1) {
    if (!variables[index].name || !variables[index].name.trim()) {
      ElMessage.error(`请填写第 ${index + 1} 个变量的变量名`)
      return false
    }
  }
  return true
}

async function submitEvent() {
  try {
    await eventFormRef.value.validate()
  } catch {
    return
  }
  if (!validateVariables()) return
  const variableSchema = buildVariableSchema()
  if (variableSchema === null) return

  const payload = {
    id: eventForm.value.id,
    eventCode: eventForm.value.eventCode.trim(),
    eventName: eventForm.value.eventName.trim(),
    bizType: eventForm.value.bizType || '',
    defaultTitle: eventForm.value.defaultTitle,
    defaultContent: eventForm.value.defaultContent,
    defaultSummary: eventForm.value.defaultSummary || '',
    defaultJumpPath: eventForm.value.defaultJumpPath || '',
    defaultJumpPathApp: eventForm.value.defaultJumpPathApp || '',
    defaultJumpPathPc: eventForm.value.defaultJumpPathPc || '',
    allowBroadcast: eventForm.value.allowBroadcast,
    status: eventForm.value.status,
    remark: eventForm.value.remark || '',
    variableSchema
  }

  submitting.value = true
  try {
    if (payload.id) {
      await updateEvent(payload)
      ElMessage.success('事件已更新')
    } else {
      await saveEvent(payload)
      ElMessage.success('事件已创建')
    }
    eventDialogVisible.value = false
    getList()
  } finally {
    submitting.value = false
  }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(
      `确定删除事件「${row.eventCode}」吗？删除后该事件将无法再触发通知；已绑定通知组的，需先清理后再删除。`,
      '删除事件',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }
    )
    await deleteEvent([row.id])
    ElMessage.success('事件已删除')
    getList()
  } catch {
    // 取消或请求失败
  }
}

let activated = false

onMounted(() => {
  getList()
})

onActivated(() => {
  if (activated) {
    getList()
  } else {
    activated = true
  }
})
</script>

<style lang="scss" scoped>
@use "@/assets/styles/message-center.scss" as *;

.mc-event-dialog {
  :deep(.el-dialog__body) {
    max-height: 72vh;
    overflow-y: auto;
    padding-right: 20px;
  }

  :deep(.el-form-item) {
    margin-bottom: 14px;
  }
}
</style>
