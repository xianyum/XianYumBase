<template>
  <div class="app-container mc-page">
    <div class="mc-note">
      消息是<b>固化快照</b>：标题、正文、跳转地址在发送时渲染并写入 <code>msg_message</code>，之后改事件或模板都不影响历史消息。
      撤回不物理删除，只置 <code>recall_flag=1</code> 并从收件箱消失。<b>投递记录依赖 B4，本页暂不展示投递明细</b>。
    </div>

    <el-card class="mc-card" shadow="never">
      <template #header>
        <div class="mc-card-header">
          <span>消息管理</span>
          <small>广播不记录逐人已读；定向展示收件/已读/未读</small>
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
          <el-table-column label="消息ID" width="200" align="center" show-overflow-tooltip>
            <template #default="{ row }">
              <span class="mc-mono">{{ row.id }}</span>
            </template>
          </el-table-column>
          <el-table-column label="标题" min-width="220" align="center" show-overflow-tooltip>
            <template #default="{ row }">
              <span>{{ row.title }}</span>
              <el-tag v-if="row.recallFlag === 1" size="small" type="info" style="margin-left: 4px">已撤回</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="事件" width="220" align="center" show-overflow-tooltip>
            <template #default="{ row }">
              <span class="mc-mono">{{ row.eventCode }}</span>
            </template>
          </el-table-column>
          <el-table-column label="类型" width="130" align="center">
            <template #default="{ row }">
              <el-tag v-if="row.msgType === 'BROADCAST'" size="small" type="warning">
                广播{{ row.seqNo ? ' #' + row.seqNo : '' }}
              </el-tag>
              <el-tag v-else size="small" type="primary">定向</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="业务ID" width="140" align="center" show-overflow-tooltip>
            <template #default="{ row }">{{ row.bizId || '-' }}</template>
          </el-table-column>
          <el-table-column label="收件人" width="90" align="center">
            <template #default="{ row }">
              <span v-if="row.msgType === 'BROADCAST'">全员</span>
              <span v-else>{{ row.receiverCount || 0 }} 人</span>
            </template>
          </el-table-column>
          <el-table-column label="来源" width="90" align="center">
            <template #default="{ row }">{{ sourceLabel(row.source) }}</template>
          </el-table-column>
          <el-table-column label="创建时间" width="160" align="center">
            <template #default="{ row }">{{ formatDateTime(row.createTime) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="160" fixed="right" align="center">
            <template #default="{ row }">
              <el-button
                size="small"
                type="primary"
                link
                :icon="View"
                v-hasPermi="['message:message:query']"
                @click="openDetail(row)"
              >详情</el-button>
              <el-button
                v-if="row.recallFlag !== 1"
                size="small"
                type="primary"
                link
                :icon="RefreshLeft"
                v-hasPermi="['message:message:recall']"
                @click="handleRecall(row)"
              >撤回</el-button>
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

    <el-drawer v-model="detailVisible" title="消息详情" size="720px" destroy-on-close>
      <div v-loading="detailLoading">
        <template v-if="detail">
          <el-descriptions :column="1" border size="small" class="mc-kv">
            <el-descriptions-item label="消息ID">
              <span class="mc-mono">{{ detail.id }}</span>
            </el-descriptions-item>
            <el-descriptions-item label="事件">
              <span class="mc-mono">{{ detail.eventCode }}</span>
              <span class="mc-muted" style="margin-left: 8px">{{ eventName(detail.eventCode) }}</span>
            </el-descriptions-item>
            <el-descriptions-item label="类型">
              <el-tag v-if="detail.msgType === 'BROADCAST'" size="small" type="warning">
                广播{{ detail.seqNo ? ' #' + detail.seqNo : '' }}
              </el-tag>
              <el-tag v-else size="small" type="primary">定向</el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="业务">
              {{ detail.bizType || '-' }} / {{ detail.bizId || '-' }}
            </el-descriptions-item>
            <el-descriptions-item label="幂等键">
              <span class="mc-mono">{{ detail.idemKey || '无' }}</span>
            </el-descriptions-item>
            <el-descriptions-item label="来源">
              {{ sourceLabel(detail.source) }}<span v-if="detail.senderId" class="mc-muted"> · 发送人 {{ detail.senderId }}</span>
            </el-descriptions-item>
            <el-descriptions-item label="创建时间">{{ formatDateTime(detail.createTime) }}</el-descriptions-item>
            <el-descriptions-item label="撤回状态">
              <el-tag v-if="detail.recallFlag === 1" size="small" type="info">已撤回</el-tag>
              <el-tag v-else size="small" type="success">正常</el-tag>
              <span v-if="detail.recallTime" class="mc-muted" style="margin-left: 8px">
                {{ formatDateTime(detail.recallTime) }}
              </span>
            </el-descriptions-item>
          </el-descriptions>

          <div class="mc-drawer-section">消息内容（发送时快照）</div>
          <div class="mc-content-preview">
            <h4>{{ detail.title }}</h4>
            <p>{{ detail.content }}</p>
          </div>
          <div v-if="detail.summary" class="mc-form-tip" style="margin-top: 6px">
            摘要：{{ detail.summary }}
          </div>

          <div class="mc-drawer-section">跳转地址</div>
          <dl class="mc-jump-line">
            <dt>通用</dt>
            <dd class="mc-mono">{{ detail.jumpPath || '无' }}</dd>
          </dl>
          <dl class="mc-jump-line">
            <dt>uniapp</dt>
            <dd class="mc-mono">{{ detail.jumpPathApp || detail.jumpPath || '无' }}</dd>
          </dl>
          <dl class="mc-jump-line">
            <dt>PC</dt>
            <dd class="mc-mono">{{ detail.jumpPathPc || detail.jumpPath || '无' }}</dd>
          </dl>

          <div class="mc-drawer-section">渲染变量</div>
          <pre class="mc-json">{{ prettyJson(detail.variables) }}</pre>

          <div class="mc-drawer-section">收件概况</div>
          <el-descriptions v-if="receiverSummary" :column="3" border size="small" class="mc-kv">
            <el-descriptions-item label="收件人数">{{ receiverSummary.receiverCount ?? 0 }}</el-descriptions-item>
            <el-descriptions-item label="已读">{{ receiverSummary.readCount ?? 0 }}</el-descriptions-item>
            <el-descriptions-item label="未读">{{ receiverSummary.unreadCount ?? 0 }}</el-descriptions-item>
          </el-descriptions>
          <div v-if="receiverSummary?.note" class="mc-form-tip" style="margin-top: 6px">
            {{ receiverSummary.note }}
          </div>
          <div v-if="!receiverSummary" class="mc-empty-note">暂无收件概况</div>
        </template>
        <div v-else-if="!detailLoading" class="mc-empty-note">消息不存在或已被删除</div>
      </div>

      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
        <el-button
          v-if="detail && detail.recallFlag !== 1"
          type="danger"
          v-hasPermi="['message:message:recall']"
          @click="handleRecall(detail)"
        >撤回消息</el-button>
      </template>
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { checkPermi } from '@/utils/permission'
import { RefreshLeft, View } from '@element-plus/icons-vue'
import {
  getAdminMessageById,
  getAdminMessagePage,
  getMessageReceiverSummary,
  recallAdminMessage
} from '@/api/message/center'
import {
  MSG_TYPE_OPTIONS,
  SOURCE_OPTIONS,
  formatDateTime,
  loadAllEvents,
  prettyJson
} from '../shared'

defineOptions({ name: 'MessageCenterMessage' })

const loading = ref(false)
const total = ref(0)
const list = ref([])
const events = ref([])
const queryParams = ref({
  pageNum: 1,
  pageSize: 10,
  eventCode: '',
  msgType: '',
  source: '',
  recallFlag: '',
  timeRange: []
})

const queryFields = computed(() => [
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
  { prop: 'msgType', label: '类型', type: 'select', options: MSG_TYPE_OPTIONS },
  { prop: 'source', label: '来源', type: 'select', options: SOURCE_OPTIONS },
  {
    prop: 'recallFlag',
    label: '撤回',
    type: 'select',
    options: [
      { label: '未撤回', value: 0 },
      { label: '已撤回', value: 1 }
    ]
  },
  {
    prop: 'timeRange',
    label: '创建时间',
    type: 'datetimerange',
    width: 330,
    valueFormat: 'YYYY-MM-DD HH:mm:ss',
    startPlaceholder: '开始时间',
    endPlaceholder: '结束时间'
  }
])

const detailVisible = ref(false)
const detailLoading = ref(false)
const detail = ref(null)
const receiverSummary = ref(null)

function sourceLabel(source) {
  return SOURCE_OPTIONS.find(item => item.value === source)?.label || source || '-'
}

function eventName(eventCode) {
  return events.value.find(item => item.eventCode === eventCode)?.eventName || '-'
}

function buildQueryParams() {
  const params = {
    pageNum: queryParams.value.pageNum,
    pageSize: queryParams.value.pageSize
  }
  if (queryParams.value.eventCode) params.eventCode = queryParams.value.eventCode
  if (queryParams.value.msgType) params.msgType = queryParams.value.msgType
  if (queryParams.value.source) params.source = queryParams.value.source
  if (queryParams.value.recallFlag !== '' && queryParams.value.recallFlag !== null) {
    params.recallFlag = queryParams.value.recallFlag
  }
  if (queryParams.value.timeRange && queryParams.value.timeRange.length === 2) {
    params.startTime = queryParams.value.timeRange[0]
    params.endTime = queryParams.value.timeRange[1]
  }
  return params
}

async function getList() {
  loading.value = true
  try {
    const res = await getAdminMessagePage(buildQueryParams())
    list.value = res.data || []
    total.value = Number(res.total || 0)
  } finally {
    loading.value = false
  }
}

async function loadMeta() {
  if (!checkPermi(['message:event:page'])) return
  try {
    events.value = await loadAllEvents()
  } catch {
    events.value = []
  }
}

function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

function resetQuery() {
  handleQuery()
}

async function openDetail(row) {
  detailVisible.value = true
  detailLoading.value = true
  detail.value = null
  receiverSummary.value = null
  try {
    const [detailResult, receiverResult] = await Promise.allSettled([
      getAdminMessageById(row.id),
      getMessageReceiverSummary(row.id)
    ])
    detail.value = detailResult.status === 'fulfilled' ? detailResult.value.data : null
    receiverSummary.value = receiverResult.status === 'fulfilled' ? receiverResult.value.data : null
  } finally {
    detailLoading.value = false
  }
}

async function handleRecall(row) {
  try {
    await ElMessageBox.confirm(
      `撤回后该消息将从收件箱消失，未读计数回退，已读状态保留。确认撤回消息「${row.title}」？`,
      '撤回消息',
      { type: 'warning', confirmButtonText: '撤回', cancelButtonText: '取消' }
    )
    await recallAdminMessage(row.id)
    ElMessage.success('已撤回')
    if (detail.value && detail.value.id === row.id) {
      detail.value.recallFlag = 1
    }
    getList()
  } catch {
    // 取消或请求失败
  }
}

onMounted(() => {
  getList()
  loadMeta()
})
</script>

<style lang="scss" scoped>
@use '../center.scss' as *;
</style>
