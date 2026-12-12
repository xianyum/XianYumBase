<template>
  <div class="app-container mc-page">
    <div class="mc-note">
      渠道账号用于配置各通知渠道的发送账号。账号密钥加密保存，列表只展示脱敏信息；<b>编辑时配置项留空表示不修改</b>，
      填写任意一项将<b>整体替换</b>原配置，请一次填写完整。密钥不会回填到编辑页，需要核对时可通过操作列
      <b>查看</b>（需解密权限）临时查看明文。
    </div>

    <el-card class="mc-card" shadow="never">
      <template #header>
        <div class="mc-card-header">
          <span>渠道账号</span>
          <el-button
            type="primary"
            size="small"
            :icon="Plus"
            v-hasPermi="['message:channel-account:save']"
            @click="openDialog()"
          >新增账号</el-button>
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
          <el-table-column label="渠道" width="200" align="center">
            <template #default="{ row }">
              <span class="mc-channel-cell">
                <el-tag size="small" effect="plain">{{ dict.label.msg_channel_type[row.channelType] || row.channelType }}</el-tag>
                <span class="mc-mono mc-muted">{{ row.channelType }}</span>
              </span>
            </template>
          </el-table-column>
          <el-table-column label="账号名称" prop="accountName" min-width="150" align="center" show-overflow-tooltip />
          <el-table-column label="配置（脱敏）" min-width="220" align="center" show-overflow-tooltip>
            <template #default="{ row }">
              <span v-if="row.configMask" class="mc-mono">{{ row.configMask }}</span>
              <el-tag v-else size="small" type="warning">未配置</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="优先级" prop="priority" width="90" align="center" />
          <el-table-column label="状态" width="80" align="center">
            <template #default="{ row }">
              <dict-tag :options="dict.type.msg_status" :value="row.status" />
            </template>
          </el-table-column>
          <el-table-column label="备注" prop="remark" min-width="140" align="center" show-overflow-tooltip>
            <template #default="{ row }">{{ row.remark || '-' }}</template>
          </el-table-column>
          <el-table-column label="操作" width="200" fixed="right" align="center">
            <template #default="{ row }">
              <el-button
                size="small"
                type="primary"
                link
                :icon="View"
                :disabled="!row.hasConfig"
                v-hasPermi="['message:channel-account:decrypt']"
                @click="handleViewConfig(row)"
              >查看</el-button>
              <el-button
                size="small"
                type="primary"
                link
                :icon="Edit"
                v-hasPermi="['message:channel-account:update']"
                @click="openDialog(row)"
              >编辑</el-button>
              <el-button
                size="small"
                type="primary"
                link
                :icon="Delete"
                v-hasPermi="['message:channel-account:delete']"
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

    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle"
      width="760px"
      top="6vh"
      class="mc-account-dialog"
      append-to-body
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="118px">
        <div class="mc-form-grid">
          <el-form-item label="渠道类型" prop="channelType">
            <el-select v-model="form.channelType" :disabled="!!form.id" style="width: 100%">
              <el-option
                v-for="channel in dict.type.msg_channel_type"
                :key="channel.value"
                :label="channel.label"
                :value="channel.value"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="账号名称" prop="accountName">
            <el-input v-model="form.accountName" placeholder="同渠道下唯一" autocomplete="off" />
          </el-form-item>
          <el-form-item label="优先级">
            <el-input-number
              v-model="form.priority"
              :min="0"
              :precision="0"
              controls-position="right"
              style="width: 100%"
            />
          </el-form-item>
          <el-form-item label="状态">
            <el-select v-model="form.status" style="width: 100%">
              <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
        </div>

        <div class="mc-drawer-section mc-section-title">
          <span>账号配置</span>
          <help-tip
            :content="[
              '账号密钥加密保存，列表只展示脱敏内容',
              '编辑时留空表示保持原配置；填写任意一项会整体替换原配置，请一次填写完整'
            ]"
          />
        </div>
        <template v-if="configFields.length">
          <div class="mc-form-grid">
            <el-form-item
              v-for="field in configFields"
              :key="field.key"
              :label="field.label"
              :required="field.required"
            >
              <el-input
                v-model="configModel[field.key]"
                :type="field.secret ? 'password' : 'text'"
                :show-password="field.secret"
                :autocomplete="field.secret ? 'new-password' : 'off'"
                :placeholder="configPlaceholder"
              />
            </el-form-item>
          </div>
        </template>
        <el-form-item v-else label="配置内容">
          <el-input v-model="rawConfig" type="textarea" :rows="4" placeholder='{"url":"https://..."}' />
          <div class="mc-form-tip">该渠道暂无预置配置项，请直接填写 JSON 配置</div>
        </el-form-item>

        <el-form-item label="备注" class="mc-remark-item">
          <el-input v-model="form.remark" maxlength="255" placeholder="选填" />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>

    <el-drawer
      v-model="configDrawerVisible"
      :title="configDrawerTitle"
      size="520px"
      append-to-body
    >
      <div v-loading="configDetailLoading" class="mc-config-detail">
        <el-descriptions v-if="configDetailRows.length" :column="1" border size="small">
          <el-descriptions-item v-for="item in configDetailRows" :key="item.key" :label="item.label">
            <span class="mc-mono mc-config-value">{{ item.value }}</span>
          </el-descriptions-item>
        </el-descriptions>
        <el-empty v-else-if="!configDetailLoading" description="该账号暂无配置内容" :image-size="80" />
        <div class="mc-form-tip">查看明文配置会记录操作日志，请勿外传。</div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Delete, Edit, Plus, View } from '@element-plus/icons-vue'
import {
  deleteChannelAccount,
  getChannelAccountConfig,
  getChannelAccountPage,
  saveChannelAccount,
  updateChannelAccount
} from '@/api/message/center'
import useDict from '@/utils/dict/useDict'
import { loadAccountConfigFields, toDictOptions } from '@/utils/messageCenter'
import HelpTip from '../components/HelpTip.vue'

defineOptions({ name: 'MessageCenterChannelAccount' })

const dict = useDict('msg_channel_type', 'msg_status')
/** 状态字典转数字选项，表单与查询统一用 0/1 */
const statusOptions = computed(() => toDictOptions(dict.type.msg_status, { numeric: true }))

const loading = ref(false)
const submitting = ref(false)
const total = ref(0)
const list = ref([])
const queryParams = ref({
  pageNum: 1,
  pageSize: 10,
  accountName: '',
  channelType: '',
  status: ''
})

const queryFields = computed(() => [
  { prop: 'accountName', label: '账号名称' },
  {
    prop: 'channelType',
    label: '渠道',
    type: 'select',
    options: dict.type.msg_channel_type
  },
  { prop: 'status', label: '状态', type: 'select', options: statusOptions.value }
])

const dialogVisible = ref(false)
const formRef = ref()
const form = ref(createEmptyForm())
const configModel = reactive({})
const rawConfig = ref('')
/** 各渠道的账号配置字段，来自公共常量 MESSAGE_ACCOUNT_CONFIG_FIELDS */
const configFieldMap = ref({})

const rules = {
  channelType: [{ required: true, message: '请选择渠道类型', trigger: 'change' }],
  accountName: [{ required: true, message: '账号名称不能为空', trigger: 'blur' }]
}

const dialogTitle = computed(() => (form.value.id ? '编辑渠道账号' : '新增渠道账号'))
const configFields = computed(() => configFieldMap.value[form.value.channelType] || [])
const configPlaceholder = computed(() => (form.value.id ? '留空表示不修改' : '请输入'))

const configDrawerVisible = ref(false)
const configDetailLoading = ref(false)
const configDetail = ref({})
/** 查看配置的渠道类型，用于把配置键映射成中文名称 */
const configDetailChannel = ref('')

const configDrawerTitle = computed(() => {
  const label = dict.label.msg_channel_type[configDetailChannel.value] || configDetailChannel.value
  return label ? `账号配置 · ${label}` : '账号配置'
})

/** 解密后的配置项，字段名称取公共常量中的定义 */
const configDetailRows = computed(() => Object.entries(configDetail.value).map(([key, value]) => {
  const field = (configFieldMap.value[configDetailChannel.value] || []).find(item => item.key === key)
  const text = value !== null && typeof value === 'object' ? JSON.stringify(value) : String(value ?? '')
  return { key, label: field?.label || key, value: text || '-' }
}))

function createEmptyForm() {
  return {
    id: '',
    channelType: 'email',
    accountName: '',
    priority: 0,
    status: 0,
    remark: ''
  }
}

function resetConfigModel() {
  Object.keys(configModel).forEach(key => {
    delete configModel[key]
  })
  const fields = configFieldMap.value[form.value.channelType] || []
  fields.forEach(field => {
    configModel[field.key] = ''
  })
  rawConfig.value = ''
}

function buildQueryParams() {
  const params = {
    pageNum: queryParams.value.pageNum,
    pageSize: queryParams.value.pageSize
  }
  if (queryParams.value.accountName) params.accountName = queryParams.value.accountName
  if (queryParams.value.channelType) params.channelType = queryParams.value.channelType
  if (queryParams.value.status !== '' && queryParams.value.status !== null) params.status = queryParams.value.status
  return params
}

async function getList() {
  loading.value = true
  try {
    const res = await getChannelAccountPage(buildQueryParams())
    list.value = res.data || []
    total.value = Number(res.total || 0)
  } finally {
    loading.value = false
  }
}

function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

function resetQuery() {
  handleQuery()
}

function openDialog(row) {
  if (row) {
    form.value = {
      id: row.id,
      channelType: row.channelType,
      accountName: row.accountName,
      priority: row.priority ?? 0,
      status: row.status ?? 0,
      remark: row.remark || ''
    }
  } else {
    form.value = createEmptyForm()
  }
  resetConfigModel()
  dialogVisible.value = true
}

watch(() => form.value.channelType, () => {
  resetConfigModel()
})

function collectConfig() {
  if (!configFields.value.length) {
    const text = (rawConfig.value || '').trim()
    if (!text) return null
    try {
      const parsed = JSON.parse(text)
      if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) {
        ElMessage.error('配置内容需为 JSON 对象，如 {"url":"https://..."}')
        return undefined
      }
      return JSON.stringify(parsed)
    } catch {
      ElMessage.error('配置内容格式不正确，请检查 JSON 写法')
      return undefined
    }
  }

  const filled = configFields.value.filter(field => String(configModel[field.key] ?? '').trim())
  if (!filled.length) return null

  const missing = configFields.value.filter(field => field.required && !String(configModel[field.key] ?? '').trim())
  if (missing.length) {
    ElMessage.error(`请补充必填配置项：${missing.map(field => field.label).join('、')}`)
    return undefined
  }

  const config = {}
  configFields.value.forEach(field => {
    const value = String(configModel[field.key] ?? '').trim()
    if (value) config[field.key] = value
  })
  return JSON.stringify(config)
}

async function submitForm() {
  try {
    await formRef.value.validate()
  } catch {
    return
  }

  const config = collectConfig()
  if (config === undefined) return
  if (!form.value.id && !config) {
    ElMessage.error('新建账号需填写账号配置，否则无法发送通知')
    return
  }

  const payload = {
    id: form.value.id,
    channelType: form.value.channelType,
    accountName: form.value.accountName.trim(),
    priority: form.value.priority ?? 0,
    status: form.value.status,
    remark: form.value.remark || ''
  }
  if (config) {
    payload.config = config
  }

  submitting.value = true
  try {
    if (payload.id) {
      await updateChannelAccount(payload)
      ElMessage.success('账号已更新')
    } else {
      await saveChannelAccount(payload)
      ElMessage.success('账号已创建')
    }
    dialogVisible.value = false
    getList()
  } finally {
    submitting.value = false
  }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(
      `确定删除账号「${row.accountName}」吗？该账号将无法再发送通知，已被通知组使用时需先解除。`,
      '删除渠道账号',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }
    )
    await deleteChannelAccount([row.id])
    ElMessage.success('账号已删除')
    getList()
  } catch {
    // 取消或请求失败
  }
}

/** 初始化：加载列表与渠道账号配置字段 */
/** 解密查看渠道账号配置，仅拥有解密权限的用户可操作 */
async function handleViewConfig(row) {
  configDetailChannel.value = row.channelType
  configDetail.value = {}
  configDrawerVisible.value = true
  configDetailLoading.value = true
  try {
    const res = await getChannelAccountConfig(row.id)
    configDetail.value = res.data || {}
  } finally {
    configDetailLoading.value = false
  }
}

onMounted(() => {
  getList()
  loadAccountConfigFields().then(fields => {
    configFieldMap.value = fields
  })
})
</script>

<style lang="scss" scoped>
@use "@/assets/styles/message-center.scss" as *;

// 弹窗挂载在 body 上，无法继承 .mc-page 的变量，需在弹窗根节点重新声明
.mc-account-dialog {
  --mc-line: #e6e8eb;
  --mc-text: #1f2329;
  --mc-sub: #646a73;
  --mc-muted: #8f959e;
  --mc-primary: #2563eb;

  :deep(.el-dialog__body) {
    max-height: 74vh;
    overflow-y: auto;
    padding-right: 22px;
  }

  :deep(.mc-form-grid) {
    gap: 0 24px;
  }

  /* 覆盖浏览器自动填充后的灰底，保持与其他输入框一致 */
  :deep(.el-input__inner:-webkit-autofill),
  :deep(.el-textarea__inner:-webkit-autofill) {
    box-shadow: 0 0 0 1000px #fff inset;
    -webkit-text-fill-color: var(--mc-text);
    caret-color: var(--mc-text);
    transition: background-color 9999s ease-out 0s;
  }
}

.mc-section-title {
  display: flex;
  align-items: center;
}

/* 渠道名称与编码保持单行，避免长编码在单元格内断行 */
.mc-channel-cell {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  white-space: nowrap;
}

.mc-remark-item {
  margin-top: 2px;
}

.mc-config-value {
  word-break: break-all;
  color: var(--mc-text);
}
</style>
