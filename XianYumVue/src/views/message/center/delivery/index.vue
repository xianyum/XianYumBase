<template>
  <div class="app-container mc-page">
    <div class="mc-note">
      投递记录展示外部渠道的实际发送结果，站内信不产生投递记录。发送状态只有成功和失败两种，失败原因见「失败原因」列。
      人工重试会<b>新增一条投递记录</b>并保留原失败记录；消息已撤回时重试不会实际发送。目标地址已脱敏展示，仅供排查使用。
      详情中可查看本次投递对应的<b>消息快照</b>，便于核对实际发送内容。
    </div>

    <el-card class="mc-card" shadow="never">
      <template #header>
        <div class="mc-card-header">
          <span>投递记录</span>
          <div class="mc-header-actions">
            <el-button size="small" :icon="Refresh" @click="handlePendingRetry">查看待补投</el-button>
            <el-button
              type="primary"
              size="small"
              :icon="RefreshRight"
              :disabled="!selectedRows.length"
              :loading="retrying"
              v-hasPermi="['message:delivery:retry']"
              @click="handleBatchRetry"
            >批量重试{{ selectedRows.length ? `（${selectedRows.length}）` : '' }}</el-button>
          </div>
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
        <el-table
          v-loading="loading"
          :data="list"
          size="small"
          row-key="id"
          @selection-change="handleSelectionChange"
        >
          <el-table-column type="selection" width="44" align="center" :selectable="isSelectable" />
          <el-table-column label="消息ID" width="200" align="center" show-overflow-tooltip>
            <template #default="{ row }">
              <span class="mc-mono">{{ row.messageId }}</span>
            </template>
          </el-table-column>
          <el-table-column label="事件" min-width="200" align="center" show-overflow-tooltip>
            <template #default="{ row }">
              <span>{{ eventLabel(row) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="渠道" width="120" align="center">
            <template #default="{ row }">
              <el-tag size="small" effect="plain">{{ channelLabel(row.channelType) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="账号" width="130" align="center" show-overflow-tooltip>
            <template #default="{ row }">{{ accountName(row.accountId) }}</template>
          </el-table-column>
          <el-table-column label="目标（脱敏）" width="180" align="center" show-overflow-tooltip>
            <template #default="{ row }">
              <span class="mc-mono">{{ row.targetMask || '-' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="次数" prop="attemptNo" width="70" align="center" />
          <el-table-column label="状态" width="90" align="center">
            <template #default="{ row }">
              <el-tag v-if="row.status === 'SUCCESS'" size="small" type="success">
                {{ statusLabel(row.status) }}
              </el-tag>
              <el-tag v-else-if="row.status === 'FAILED'" size="small" type="danger">
                {{ statusLabel(row.status) }}
              </el-tag>
              <span v-else>-</span>
            </template>
          </el-table-column>
          <el-table-column label="失败原因" width="170" align="center" show-overflow-tooltip>
            <template #default="{ row }">
              <dict-tag v-if="row.errorCode" :options="dict.type.msg_error_code" :value="row.errorCode" />
              <span v-else>-</span>
            </template>
          </el-table-column>
          <el-table-column label="创建时间" width="160" align="center">
            <template #default="{ row }">{{ formatDateTime(row.createTime) }}</template>
          </el-table-column>
          <el-table-column label="投递时间" width="160" align="center">
            <template #default="{ row }">{{ formatDateTime(row.sendTime) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="140" fixed="right" align="center">
            <template #default="{ row }">
              <el-button
                size="small"
                type="primary"
                link
                :icon="View"
                @click="openDetail(row)"
              >详情</el-button>
              <el-button
                v-if="row.status === 'FAILED'"
                size="small"
                type="primary"
                link
                :icon="RefreshLeft"
                v-hasPermi="['message:delivery:retry']"
                @click="handleRetry(row)"
              >重试</el-button>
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

    <el-drawer v-model="detailVisible" title="投递详情" size="620px" destroy-on-close>
      <template v-if="detail">
        <el-descriptions :column="1" border size="small" class="mc-kv">
          <el-descriptions-item label="投递记录ID">
            <span class="mc-mono">{{ detail.id }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="消息ID">
            <span class="mc-mono">{{ detail.messageId }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="事件">
            {{ eventLabel(detail) }}
            <span
              v-if="detail.eventCode && detail.eventName && detail.eventName !== detail.eventCode"
              class="mc-muted mc-mono"
              style="margin-left: 8px"
            >{{ detail.eventCode }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="通知组ID">
            <span class="mc-mono">{{ detail.groupId || '-' }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="渠道">
            {{ channelLabel(detail.channelType) }}
          </el-descriptions-item>
          <el-descriptions-item label="账号">
            {{ accountName(detail.accountId) }}
          </el-descriptions-item>
          <el-descriptions-item label="目标类型">
            {{ targetTypeLabel(detail.targetType) }}
          </el-descriptions-item>
          <el-descriptions-item label="目标（脱敏）">
            <span class="mc-mono">{{ detail.targetMask || '-' }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="用户ID">
            <span class="mc-mono">{{ detail.userId || '-' }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="投递次数">{{ detail.attemptNo ?? '-' }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag v-if="detail.status === 'SUCCESS'" size="small" type="success">
              {{ statusLabel(detail.status) }}
            </el-tag>
            <el-tag v-else-if="detail.status === 'FAILED'" size="small" type="danger">
              {{ statusLabel(detail.status) }}
            </el-tag>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item label="失败原因">
            <dict-tag v-if="detail.errorCode" :options="dict.type.msg_error_code" :value="detail.errorCode" />
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item label="渠道消息ID">
            <span class="mc-mono">{{ detail.providerMsgId || '-' }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="创建时间">{{ formatDateTime(detail.createTime) }}</el-descriptions-item>
          <el-descriptions-item label="投递时间">{{ formatDateTime(detail.sendTime) }}</el-descriptions-item>
        </el-descriptions>

        <div class="mc-drawer-section">消息快照（发送时内容）</div>
        <div v-loading="snapshotLoading">
          <template v-if="snapshot">
            <div class="mc-content-preview">
              <h4>{{ snapshot.title }}</h4>
              <iframe
                v-if="isHtmlMessage(snapshot.contentFormat, snapshot.content)"
                class="mc-content-iframe"
                :srcdoc="snapshot.content"
                sandbox="allow-same-origin"
                @load="resizeSnapshotFrame"
              />
              <p v-else>{{ snapshot.content }}</p>
            </div>
            <div v-if="snapshot.summary" class="mc-form-tip" style="margin-top: 6px">
              摘要：{{ snapshot.summary }}
            </div>
          </template>
          <div v-else-if="snapshotDenied" class="mc-empty-note">无消息查看权限，无法查看消息快照</div>
          <div v-else-if="!snapshotLoading" class="mc-empty-note">消息不存在或已被删除</div>
        </div>
      </template>

      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
        <el-button
          v-if="detail && detail.status === 'FAILED'"
          type="primary"
          v-hasPermi="['message:delivery:retry']"
          @click="handleRetry(detail)"
        >重试投递</el-button>
      </template>
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Refresh, RefreshLeft, RefreshRight, View } from '@element-plus/icons-vue'
import { getAdminMessageById, getDeliveryPage, retryDelivery } from '@/api/message/center'
import { checkPermi } from '@/utils/permission'
import useDict from '@/utils/dict/useDict'
import { formatDateTime, isHtmlMessage, loadAllAccounts, loadAllEvents } from '@/utils/messageCenter'

defineOptions({ name: 'MessageCenterDelivery' })

/** 已记录但尚未发出的失败原因码，用于快速筛出待补投记录 */
const PENDING_RETRY_ERROR_CODE = 'NOT_SENT'

/** 投递状态枚举，与后端 MsgDeliveryStatusEnum 保持一致 */
const DELIVERY_STATUS_OPTIONS = [
  { label: '投递成功', value: 'SUCCESS' },
  { label: '投递失败', value: 'FAILED' }
]

const dict = useDict('msg_error_code', 'msg_target_type', 'msg_channel_type')

const loading = ref(false)
const retrying = ref(false)
const total = ref(0)
const list = ref([])
const events = ref([])
const accounts = ref([])
const selectedRows = ref([])
const queryParams = ref({
  pageNum: 1,
  pageSize: 10,
  messageId: '',
  eventCode: '',
  channelType: '',
  status: '',
  errorCode: ''
})

const queryFields = computed(() => [
  { prop: 'messageId', label: '消息ID', width: 200 },
  {
    prop: 'eventCode',
    label: '事件',
    type: 'select',
    width: 220,
    attrs: { filterable: true },
    options: events.value.map(item => ({
      label: `${item.eventCode} · ${item.eventName}`,
      value: item.eventCode
    }))
  },
  { prop: 'channelType', label: '渠道', type: 'select', width: 140, options: dict.type.msg_channel_type },
  { prop: 'status', label: '状态', type: 'select', width: 110, options: DELIVERY_STATUS_OPTIONS },
  { prop: 'errorCode', label: '失败原因', type: 'select', width: 190, options: dict.type.msg_error_code }
])

const detailVisible = ref(false)
const detail = ref(null)
const snapshotLoading = ref(false)
const snapshot = ref(null)
const snapshotDenied = ref(false)

/** 事件名称：后端已按事件定义回填，缺失时用事件列表兜底，最后回退事件编码 */
function eventLabel(row) {
  if (!row) return '-'
  if (row.eventName) return row.eventName
  const matched = events.value.find(item => item.eventCode === row.eventCode)
  return matched?.eventName || row.eventCode || '-'
}

/** 渠道名称：字典缺失时回退显示原始编码 */
function channelLabel(channelType) {
  if (!channelType) return '-'
  return dict.label.msg_channel_type[channelType] || channelType
}

/** 投递状态名称：未匹配时回退显示原始编码 */
function statusLabel(status) {
  return DELIVERY_STATUS_OPTIONS.find(item => item.value === status)?.label || status
}

/** 目标类型名称：字典缺失时回退显示原始编码 */
function targetTypeLabel(targetType) {
  if (!targetType) return '-'
  return dict.label.msg_target_type[targetType] || targetType
}

/** 渠道账号名称，未配置账号或账号已删除时展示短横线 */
function accountName(accountId) {
  if (!accountId) return '-'
  return accounts.value.find(item => item.id === accountId)?.accountName || '-'
}

/** 仅失败记录支持勾选与重试 */
function isSelectable(row) {
  return row.status === 'FAILED'
}

/** 记录表格勾选结果，用于批量重试 */
function handleSelectionChange(rows) {
  selectedRows.value = rows
}

/** 组装分页与筛选参数，空值不传递 */
function buildQueryParams() {
  const params = {
    pageNum: queryParams.value.pageNum,
    pageSize: queryParams.value.pageSize
  }
  if (queryParams.value.messageId) params.messageId = queryParams.value.messageId.trim()
  if (queryParams.value.eventCode) params.eventCode = queryParams.value.eventCode
  if (queryParams.value.channelType) params.channelType = queryParams.value.channelType
  if (queryParams.value.status) params.status = queryParams.value.status
  if (queryParams.value.errorCode) params.errorCode = queryParams.value.errorCode
  return params
}

/** 查询投递记录列表 */
async function getList() {
  loading.value = true
  try {
    const res = await getDeliveryPage(buildQueryParams())
    list.value = res.data || []
    total.value = Number(res.total || 0)
  } finally {
    loading.value = false
  }
}

/** 加载事件与渠道账号名称，无对应权限时跳过 */
async function loadMeta() {
  const tasks = []
  if (checkPermi(['message:event:page'])) {
    tasks.push(loadAllEvents().then(data => {
      events.value = data
    }).catch(() => {
      events.value = []
    }))
  }
  if (checkPermi(['message:channel-account:page'])) {
    tasks.push(loadAllAccounts().then(data => {
      accounts.value = data
    }).catch(() => {
      accounts.value = []
    }))
  }
  await Promise.allSettled(tasks)
}

/** 触发查询并重置到第一页 */
function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

/** 重置查询条件后重新查询 */
function resetQuery() {
  handleQuery()
}

/** 查看待补投：筛选已记录但尚未发出的失败记录 */
function handlePendingRetry() {
  queryParams.value.status = 'FAILED'
  queryParams.value.errorCode = PENDING_RETRY_ERROR_CODE
  handleQuery()
}

/** 打开投递详情抽屉，并加载对应消息快照 */
function openDetail(row) {
  detail.value = row
  detailVisible.value = true
  loadSnapshot(row.messageId)
}

/**
 * 按消息ID加载消息快照（标题、正文等发送时内容）
 * 无消息查看权限时直接提示，不发起请求
 */
async function loadSnapshot(messageId) {
  snapshot.value = null
  snapshotDenied.value = false
  if (!messageId) return
  if (!checkPermi(['message:message:query'])) {
    snapshotDenied.value = true
    return
  }
  snapshotLoading.value = true
  try {
    const res = await getAdminMessageById(messageId)
    // 抽屉已切换到其它记录时丢弃本次结果
    if (detail.value?.messageId === messageId) {
      snapshot.value = res.data || null
    }
  } catch {
    if (detail.value?.messageId === messageId) {
      snapshot.value = null
    }
  } finally {
    snapshotLoading.value = false
  }
}

/**
 * 调整 HTML 快照 iframe 高度，避免内容被固定高度截断
 * @param {Event} event iframe load 事件
 */
function resizeSnapshotFrame(event) {
  const frame = event.target
  try {
    const height = frame.contentDocument?.documentElement?.scrollHeight || 0
    if (height > 0) {
      frame.style.height = `${Math.min(Math.max(height, 120), 640)}px`
    }
  } catch {
    // 沙箱限制读取时保持默认高度
  }
}

/** 单条重试：新增一条投递记录，原失败记录保留 */
async function handleRetry(row) {
  try {
    await ElMessageBox.confirm(
      `确定重试这条投递记录吗？将重新发送到「${channelLabel(row.channelType)} · ${row.targetMask || '无目标'}」，`
      + '成功后新增一条投递记录，原失败记录保留；消息已撤回时不会实际发送。',
      '重试投递',
      { type: 'warning', confirmButtonText: '重试', cancelButtonText: '取消' }
    )
    await retryDelivery(row.id)
    ElMessage.success('已提交重试，请稍后刷新查看投递结果')
    detailVisible.value = false
    getList()
  } catch {
    // 取消或请求失败
  }
}

/** 批量重试：逐条提交，汇总成功与失败数量 */
async function handleBatchRetry() {
  if (!selectedRows.value.length) return
  try {
    await ElMessageBox.confirm(
      `确定重试选中的 ${selectedRows.value.length} 条投递记录吗？每条记录都会新增一次投递并保留原失败记录；`
      + '消息已撤回的记录不会实际发送。',
      '批量重试',
      { type: 'warning', confirmButtonText: '重试', cancelButtonText: '取消' }
    )
  } catch {
    return
  }
  retrying.value = true
  let successCount = 0
  let failCount = 0
  for (const row of selectedRows.value) {
    try {
      await retryDelivery(row.id)
      successCount += 1
    } catch {
      failCount += 1
    }
  }
  retrying.value = false
  if (successCount) {
    ElMessage.success(`已提交 ${successCount} 条重试，请稍后刷新查看投递结果`)
  }
  if (failCount) {
    ElMessage.warning(`${failCount} 条重试未提交成功，请稍后重试`)
  }
  getList()
}

onMounted(() => {
  getList()
  loadMeta()
})
</script>

<style lang="scss" scoped>
@use "@/assets/styles/message-center.scss" as *;

.mc-header-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}
</style>
