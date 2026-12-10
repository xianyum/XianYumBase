<template>
  <div class="app-container mc-page">
    <div class="mc-note">
      账号配置以密文入库、列表只展示 <code>config_mask</code>。<b>编辑时配置项全部留空表示不修改</b>；
      填写任意配置项将<b>整体替换</b>原配置，请一次性填完整。密文永不回填前端。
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
          <el-table-column label="渠道" width="150" align="center">
            <template #default="{ row }">
              <el-tag size="small" :type="channelType(row.channelType)" effect="plain">{{ channelLabel(row.channelType) }}</el-tag>
              <span class="mc-mono mc-muted" style="margin-left: 6px">{{ row.channelType }}</span>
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
              <el-tag v-if="row.status === 0" size="small" type="success">启用</el-tag>
              <el-tag v-else size="small" type="info">禁用</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="备注" prop="remark" min-width="140" align="center" show-overflow-tooltip>
            <template #default="{ row }">{{ row.remark || '-' }}</template>
          </el-table-column>
          <el-table-column label="操作" width="150" fixed="right" align="center">
            <template #default="{ row }">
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
      width="660px"
      append-to-body
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
        <div class="mc-form-grid">
          <el-form-item label="渠道类型" prop="channelType">
            <el-select v-model="form.channelType" :disabled="!!form.id" style="width: 100%">
              <el-option
                v-for="channel in CHANNEL_OPTIONS"
                :key="channel.value"
                :label="channel.label"
                :value="channel.value"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="账号名称" prop="accountName">
            <el-input v-model="form.accountName" placeholder="同渠道下唯一" />
          </el-form-item>
          <el-form-item label="优先级">
            <el-input-number v-model="form.priority" :min="0" :controls="false" style="width: 100%" />
          </el-form-item>
          <el-form-item label="状态">
            <el-select v-model="form.status" style="width: 100%">
              <el-option v-for="item in STATUS_OPTIONS" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
        </div>

        <div class="mc-drawer-section">
          账号配置（JSON 密文存储）
          <help-tip content="编辑时留空表示不修改；填写任意一项则整体替换原配置，请把必填项填完整。" />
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
                :placeholder="configPlaceholder"
              />
            </el-form-item>
          </div>
        </template>
        <div v-else class="mc-empty-note">该渠道暂无预置配置项，请直接填写 JSON 配置</div>
        <el-form-item v-if="!configFields.length" label="JSON 配置">
          <el-input v-model="rawConfig" type="textarea" :rows="5" placeholder='{"url":"https://..."}' />
        </el-form-item>

        <el-form-item label="备注">
          <el-input v-model="form.remark" maxlength="255" placeholder="选填" />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Delete, Edit, Plus } from '@element-plus/icons-vue'
import {
  deleteChannelAccount,
  getChannelAccountPage,
  saveChannelAccount,
  updateChannelAccount
} from '@/api/message/center'
import {
  ACCOUNT_CONFIG_FIELDS,
  CHANNEL_OPTIONS,
  STATUS_OPTIONS,
  channelLabel,
  channelType
} from '../shared'
import HelpTip from '../components/HelpTip.vue'

defineOptions({ name: 'MessageCenterChannelAccount' })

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
    options: CHANNEL_OPTIONS.map(item => ({ label: item.label, value: item.value }))
  },
  { prop: 'status', label: '状态', type: 'select', options: STATUS_OPTIONS }
])

const dialogVisible = ref(false)
const formRef = ref()
const form = ref(createEmptyForm())
const configModel = reactive({})
const rawConfig = ref('')

const rules = {
  channelType: [{ required: true, message: '请选择渠道类型', trigger: 'change' }],
  accountName: [{ required: true, message: '账号名称不能为空', trigger: 'blur' }]
}

const dialogTitle = computed(() => (form.value.id ? '编辑渠道账号' : '新增渠道账号'))
const configFields = computed(() => ACCOUNT_CONFIG_FIELDS[form.value.channelType] || [])
const configPlaceholder = computed(() => (form.value.id ? '留空表示不修改' : '请输入'))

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
  const fields = ACCOUNT_CONFIG_FIELDS[form.value.channelType] || []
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
        ElMessage.error('JSON 配置必须是对象')
        return undefined
      }
      return JSON.stringify(parsed)
    } catch {
      ElMessage.error('JSON 配置格式不正确')
      return undefined
    }
  }

  const filled = configFields.value.filter(field => String(configModel[field.key] ?? '').trim())
  if (!filled.length) return null

  const missing = configFields.value.filter(field => field.required && !String(configModel[field.key] ?? '').trim())
  if (missing.length) {
    ElMessage.error(`请填写完整配置：${missing.map(field => field.label).join('、')}`)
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
    ElMessage.error('新建账号必须填写账号配置')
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
      ElMessage.success('修改成功')
    } else {
      await saveChannelAccount(payload)
      ElMessage.success('新增成功')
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
      `将删除渠道账号：${row.accountName}。若该账号已被通知组引用，后端会拒绝删除。`,
      '删除渠道账号',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }
    )
    await deleteChannelAccount([row.id])
    ElMessage.success('删除成功')
    getList()
  } catch {
    // 取消或请求失败
  }
}

onMounted(getList)
</script>

<style lang="scss" scoped>
@use '../center.scss' as *;
</style>
