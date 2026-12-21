<template>
  <div class="app-container mc-page">
    <div class="mc-note">
      消息管理展示已发送的消息。标题、正文和跳转地址在发送时已经固定，修改事件或模板不会影响已发送内容。
      撤回仅对站内信生效，已投递到企业微信、邮件等外部渠道的消息无法收回。外部渠道的实际发送结果可在<b>投递记录</b>中查看。
    </div>

    <el-card class="mc-card" shadow="never">
      <template #header>
        <div class="mc-card-header">
          <span>消息管理</span>
          <small>广播不统计逐人已读；定向发送可查看收件、已读和未读情况</small>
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
              <dict-tag
                v-if="row.recallFlag === 1"
                :options="dict.type.msg_recall_flag"
                :value="row.recallFlag"
                style="margin-left: 4px; display: inline-block"
              />
            </template>
          </el-table-column>
          <el-table-column label="事件" width="220" align="center" show-overflow-tooltip>
            <template #default="{ row }">
              <span class="mc-mono">{{ row.eventCode }}</span>
            </template>
          </el-table-column>
          <el-table-column label="类型" width="170" align="center">
            <template #default="{ row }">
              <el-tag v-if="row.msgType === 'BROADCAST'" size="small" type="warning">
                {{ dict.label.msg_msg_type[row.msgType] }}{{ row.seqNo ? ' #' + row.seqNo : '' }}
              </el-tag>
              <el-tag v-else size="small" type="primary">{{ dict.label.msg_msg_type[row.msgType] || row.msgType }}</el-tag>
              <el-tooltip
                v-if="row.msgType === 'DIRECT' && Number(row.receiverCount || 0) === 0"
                content="该消息没有站内信收件人，仅投递外部渠道；外发渠道不支持撤回"
                placement="top"
              >
                <el-tag size="small" type="info" style="margin-left: 4px">仅外发</el-tag>
              </el-tooltip>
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
            <template #default="{ row }">
              <dict-tag :options="dict.type.msg_source" :value="row.source" />
            </template>
          </el-table-column>
          <el-table-column label="创建时间" width="160" align="center">
            <template #default="{ row }">{{ formatDateTime(row.createTime) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="210" fixed="right" align="center">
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
                v-if="canRecall(row)"
                size="small"
                type="primary"
                link
                :icon="RefreshLeft"
                v-hasPermi="['message:message:recall']"
                @click="handleRecall(row)"
              >撤回</el-button>
              <el-button
                v-if="canDelete(row)"
                size="small"
                type="danger"
                link
                :icon="Delete"
                v-hasPermi="['message:message:delete']"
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
                {{ dict.label.msg_msg_type[detail.msgType] }}{{ detail.seqNo ? ' #' + detail.seqNo : '' }}
              </el-tag>
              <el-tag v-else size="small" type="primary">{{ dict.label.msg_msg_type[detail.msgType] || detail.msgType }}</el-tag>
              <el-tooltip
                v-if="detail.msgType === 'DIRECT' && Number(detail.receiverCount || 0) === 0"
                content="该消息没有站内信收件人，仅投递外部渠道；外发渠道不支持撤回"
                placement="top"
              >
                <el-tag size="small" type="info" style="margin-left: 4px">仅外发</el-tag>
              </el-tooltip>
            </el-descriptions-item>
            <el-descriptions-item label="业务域">
              {{ dict.label.msg_biz_type[detail.bizType] || detail.bizType || '-' }}
            </el-descriptions-item>
            <el-descriptions-item label="业务ID">
              {{ detail.bizId || '-' }}
            </el-descriptions-item>
            <el-descriptions-item label="幂等键">
              <span class="mc-mono">{{ detail.idemKey || '无' }}</span>
            </el-descriptions-item>
            <el-descriptions-item label="来源">
              <dict-tag :options="dict.type.msg_source" :value="detail.source" style="display: inline-block" /><span v-if="detail.senderId" class="mc-muted"> · 发送人 {{ detail.senderId }}</span>
            </el-descriptions-item>
            <el-descriptions-item label="创建时间">{{ formatDateTime(detail.createTime) }}</el-descriptions-item>
            <el-descriptions-item label="撤回状态">
              <dict-tag :options="dict.type.msg_recall_flag" :value="detail.recallFlag" />
              <span v-if="detail.recallTime" class="mc-muted" style="margin-left: 8px">
                {{ formatDateTime(detail.recallTime) }}
              </span>
            </el-descriptions-item>
          </el-descriptions>

          <div class="mc-drawer-section">消息内容（发送时快照）</div>
          <div class="mc-content-preview">
            <h4>{{ detail.title }}</h4>
            <iframe
              v-if="isHtmlMessage(detail.contentFormat, detail.content)"
              class="mc-content-iframe"
              :srcdoc="detail.content"
              sandbox="allow-same-origin"
              @load="resizeSnapshotFrame"
            />
            <p v-else>{{ detail.content }}</p>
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

          <template v-if="!isExternalOnly(detail)">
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
        </template>
        <div v-else-if="!detailLoading" class="mc-empty-note">消息不存在或已被删除</div>
      </div>

      <template #footer>
        <div class="mc-drawer-footer">
          <el-button @click="detailVisible = false">关闭</el-button>
          <el-tooltip
            v-if="detail && detail.recallFlag !== 1"
            :disabled="canRecall(detail)"
            content="该消息没有站内信收件人，无需撤回（外部渠道消息无法撤回）"
            placement="top"
          >
            <el-button
              type="danger"
              :disabled="!canRecall(detail)"
              v-hasPermi="['message:message:recall']"
              @click="handleRecall(detail)"
            >撤回消息</el-button>
          </el-tooltip>
          <el-button
            v-if="detail && canDelete(detail)"
            type="danger"
            plain
            :icon="Delete"
            v-hasPermi="['message:message:delete']"
            @click="handleDelete(detail)"
          >删除消息</el-button>
        </div>
      </template>
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { checkPermi } from '@/utils/permission'
import { Delete, RefreshLeft, View } from '@element-plus/icons-vue'
import {
  deleteAdminMessage,
  getAdminMessageById,
  getAdminMessagePage,
  getMessageReceiverSummary,
  recallAdminMessage
} from '@/api/message/center'
import useDict from '@/utils/dict/useDict'
import { formatDateTime, isHtmlMessage, loadAllEvents, prettyJson, toDictOptions } from '@/utils/messageCenter'

defineOptions({ name: 'MessageCenterMessage' })

const dict = useDict('msg_msg_type', 'msg_source', 'msg_recall_flag', 'msg_biz_type')
/** 撤回状态字典转数字选项，查询统一用 0/1 */
const recallOptions = computed(() => toDictOptions(dict.type.msg_recall_flag, { numeric: true }))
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
  { prop: 'msgType', label: '类型', type: 'select', options: dict.type.msg_msg_type },
  { prop: 'source', label: '来源', type: 'select', options: dict.type.msg_source },
  {
    prop: 'recallFlag',
    label: '撤回',
    type: 'select',
    options: recallOptions.value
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

/**
 * 判断消息是否可撤回：优先用后端 recallable，兼容旧数据按类型与收件人数兜底
 * 定向消息无站内信收件人时撤回无实际效果，外发渠道也不支持撤回
 */
function canRecall(row) {
  if (!row) return false
  if (typeof row.recallable === 'boolean') return row.recallable
  if (row.recallFlag === 1) return false
  return row.msgType === 'BROADCAST' || Number(row.receiverCount || 0) > 0
}

async function handleRecall(row) {
  try {
    await ElMessageBox.confirm(
      `确认撤回消息「${row.title}」？撤回仅对站内信生效，已投递到企业微信、邮件等外部渠道的消息无法收回。`,
      '撤回确认',
      { type: 'warning', confirmButtonText: '确认撤回', cancelButtonText: '取消' }
    )
    await recallAdminMessage(row.id)
    ElMessage.success('已撤回，站内信将不再展示该消息')
    if (detail.value && detail.value.id === row.id) {
      detail.value.recallFlag = 1
      detail.value.recallable = false
    }
    getList()
  } catch {
    // 取消或请求失败
  }
}

/**
 * 判断消息是否仅外发：定向发送且无站内信收件人，此类消息没有收件概况
 */
function isExternalOnly(row) {
  if (!row) return false
  return row.msgType === 'DIRECT' && Number(row.receiverCount || 0) === 0
}

/**
 * 判断消息是否可删除：仅已撤回或定向发送的消息可删除
 */
function canDelete(row) {
  if (!row) return false
  return row.recallFlag === 1 || row.msgType === 'DIRECT'
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(
      `确认删除消息「${row.title}」？`,
      '删除确认',
      { type: 'warning', confirmButtonText: '确认删除', cancelButtonText: '取消' }
    )
    await deleteAdminMessage([row.id])
    ElMessage.success('删除成功')
    if (detail.value && detail.value.id === row.id) {
      detailVisible.value = false
      detail.value = null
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
@use "@/assets/styles/message-center.scss" as *;

.mc-drawer-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}
</style>
