<template>
  <div class="app-container mc-page">
    <div class="mc-note">
      人工发送支持两种方式：<b>按事件模板</b>发送时只需填写变量，由系统套用模板；<b>自由编辑</b>则直接填写标题和正文。
      <b>广播</b>会发送给全部用户，只有事件允许广播时才能开启；<b>定向发送</b>会为每位收件人生成一条消息。
    </div>

    <div v-loading="loading" class="mc-send-layout">
      <div class="mc-send-left">
        <el-form ref="formRef" :model="form" :rules="rules" label-width="112px">
          <el-card class="mc-card" shadow="never">
            <template #header>
              <div class="mc-card-header">
                <span>发送内容</span>
                <small>变量会按填写内容替换模板占位符</small>
              </div>
            </template>
            <div class="mc-card-body">
              <el-form-item label="发送模式">
                <el-radio-group v-model="sendMode">
                  <el-radio-button value="TEMPLATE">按事件模板</el-radio-button>
                  <el-radio-button value="FREE">自由编辑</el-radio-button>
                </el-radio-group>
              </el-form-item>

              <template v-if="sendMode === 'TEMPLATE'">
                <el-form-item prop="eventCode">
                  <template #label>
                    <span>事件<help-tip content="已禁用事件不可发送；变量定义来自事件配置" /></span>
                  </template>
                  <el-select
                    v-model="form.eventCode"
                    filterable
                    placeholder="选择事件"
                    style="width: 100%"
                    @change="handleEventChange"
                  >
                    <el-option
                      v-for="event in templateEvents"
                      :key="event.eventCode"
                      :label="`${event.eventCode} · ${event.eventName}`"
                      :value="event.eventCode"
                      :disabled="event.status === 1"
                    />
                    <el-option v-if="!templateEvents.length" disabled value="" label="暂无可发送事件" />
                  </el-select>
                </el-form-item>

                <el-form-item
                  v-for="variable in variableDefinitions"
                  :key="variable.name"
                  :required="variable.required"
                >
                  <template #label>
                    <span>{{ variable.name }}<help-tip v-if="variable.description" :content="variable.description" /></span>
                  </template>
                  <el-input
                    v-model="form.variables[variable.name]"
                    :placeholder="variable.example || variable.description || '请输入'"
                  />
                </el-form-item>
                <div v-if="!variableDefinitions.length" class="mc-empty-note">
                  该事件未定义变量，将直接使用默认标题/正文模板
                </div>

                <el-form-item label="事件状态">
                  <dict-tag v-if="activeEvent" :options="dict.type.msg_status" :value="activeEvent.status" style="display: inline-block" />
                  <span v-if="activeEvent" class="mc-muted" style="margin-left: 8px">
                    {{ activeEvent.eventCode }} · {{ activeEvent.eventName }}
                  </span>
                </el-form-item>
              </template>

              <template v-else>
                <el-form-item label="标题" prop="title">
                  <el-input v-model="form.title" maxlength="255" show-word-limit placeholder="站内信标题" />
                </el-form-item>
                <el-form-item label="正文" prop="content">
                  <el-input
                    v-model="form.content"
                    type="textarea"
                    :rows="6"
                    maxlength="20000"
                    show-word-limit
                    placeholder="站内信正文，支持换行"
                  />
                </el-form-item>
              </template>
            </div>
          </el-card>

          <el-card class="mc-card" shadow="never">
            <template #header>
              <div class="mc-card-header">
                <span>收件人与策略</span>
                <small>广播不统计逐人投递；定向发送写入收件人消息列表</small>
              </div>
            </template>
            <div class="mc-card-body">
              <el-form-item>
                <template #label>
                  <span>广播<help-tip :content="allowBroadcast ? '当前事件允许广播；关闭后按定向发送' : '当前事件未开启广播，只能定向发送'" /></span>
                </template>
                <el-switch
                  v-model="form.broadcast"
                  :disabled="!allowBroadcast"
                  active-text="全员广播"
                  inactive-text="定向"
                />
              </el-form-item>

              <template v-if="!form.broadcast">
                <el-form-item>
                  <template #label>
                    <span>收件人来源<help-tip v-if="!eventGroups.length" content="当前事件未绑定通知组，只能指定用户" /></span>
                  </template>
                  <el-radio-group v-model="form.recipientMode">
                    <el-radio value="GROUP" :disabled="!eventGroups.length">通知组成员</el-radio>
                    <el-radio value="USERS">指定用户</el-radio>
                  </el-radio-group>
                </el-form-item>

                <el-form-item v-if="form.recipientMode === 'GROUP'">
                  <template #label>
                    <span>通知组<help-tip content="不指定用户时发送给组成员；渠道、静默和限流按该组配置执行。不选通知组时不会外发。" /></span>
                  </template>
                  <el-select
                    v-model="form.groupId"
                    clearable
                    placeholder="选择通知组"
                    style="width: 100%"
                    @change="handleGroupChange"
                  >
                    <el-option
                      v-for="group in eventGroups"
                      :key="group.id"
                      :label="`${group.groupName} · ${group.groupCode || ''}`"
                      :value="group.id"
                    />
                  </el-select>
                </el-form-item>

                <el-form-item v-else>
                  <template #label>
                    <span>用户ID<help-tip content="多个用户ID用逗号、分号或换行分隔；单次最多 1000 人" /></span>
                  </template>
                  <el-input
                    v-model="form.userIdsText"
                    type="textarea"
                    :rows="3"
                    placeholder="多个用户ID用逗号、分号或换行分隔"
                  />
                  <div class="mc-form-tip">已识别 {{ parsedUserIds.length }} 个用户ID</div>
                </el-form-item>
              </template>

              <div class="mc-form-grid">
                <el-form-item label="业务类型">
                  <el-input v-model="form.bizType" placeholder="选填，如 order" />
                </el-form-item>
                <el-form-item label="业务ID">
                  <el-input v-model="form.bizId" placeholder="选填，业务单据ID" />
                </el-form-item>
              </div>
              <el-form-item label="幂等键">
                <el-input
                  v-model="form.idemKey"
                  placeholder="选填；同一事件 + 幂等键重复提交会返回已存在的消息ID"
                />
              </el-form-item>
            </div>
          </el-card>
        </el-form>
      </div>

      <div class="mc-send-right">
        <el-card class="mc-card" shadow="never">
          <template #header>
            <div class="mc-card-header">
              <span>发送摘要</span>
              <small>预览仅供参考，实际以发送结果为准</small>
            </div>
          </template>
          <div class="mc-card-body">
            <div class="mc-summary-item">
              <span class="label">发送模式</span>
              <span class="value">{{ sendMode === 'TEMPLATE' ? '按事件模板' : '自由编辑' }}</span>
            </div>
            <div class="mc-summary-item">
              <span class="label">事件</span>
              <span class="value mc-mono">{{ activeEvent?.eventCode || '-' }}</span>
            </div>
            <div class="mc-summary-item">
              <span class="label">事件名称</span>
              <span class="value">{{ activeEvent?.eventName || '-' }}</span>
            </div>
            <div class="mc-summary-item">
              <span class="label">发送方式</span>
              <span class="value">
                <el-tag v-if="form.broadcast" size="small" type="warning">广播（全员）</el-tag>
                <el-tag v-else size="small" type="primary">定向发送</el-tag>
              </span>
            </div>
            <div class="mc-summary-item">
              <span class="label">收件人</span>
              <span class="value">{{ recipientSummary }}</span>
            </div>
            <div class="mc-summary-item">
              <span class="label">业务关联</span>
              <span class="value">{{ form.bizType || '未填写' }} / {{ form.bizId || '未填写' }}</span>
            </div>
            <div class="mc-summary-item">
              <span class="label">幂等键</span>
              <span class="value mc-mono">{{ form.idemKey || '未填写' }}</span>
            </div>
            <div v-if="lastMessageId" class="mc-summary-item">
              <span class="label">最近发送</span>
              <span class="value mc-mono">{{ lastMessageId }}</span>
            </div>

            <div class="mc-drawer-section">站内信预览</div>
            <div class="mc-content-preview">
              <h4>{{ previewTitle }}</h4>
              <p>{{ previewContent }}</p>
            </div>

            <template v-if="sendMode === 'TEMPLATE'">
              <div class="mc-drawer-section">跳转地址</div>
              <dl class="mc-jump-line">
                <dt>通用</dt>
                <dd class="mc-mono">{{ jumpPreview.general || '无' }}</dd>
              </dl>
              <dl class="mc-jump-line">
                <dt>uniapp</dt>
                <dd class="mc-mono">{{ jumpPreview.app || '无' }}</dd>
              </dl>
              <dl class="mc-jump-line">
                <dt>PC</dt>
                <dd class="mc-mono">{{ jumpPreview.pc || '无' }}</dd>
              </dl>
            </template>

            <div class="mc-drawer-section">外发渠道</div>
            <div v-if="form.broadcast" class="mc-recipient-preview">
              广播仅写一条广播消息，不产投递记录；站内信由客户端按 seq 拉取。
            </div>
            <template v-else>
              <div v-if="channelRows.length" class="mc-member-tags">
                <el-tag
                  v-for="channel in channelRows"
                  :key="channel.id"
                  size="small"
                  class="mc-tag-gap"
                >{{ dict.label.msg_channel_type[channel.channelType] || channel.channelType }} · {{ channel.accountName }}</el-tag>
              </div>
              <div v-else class="mc-recipient-preview">
                当前未选择通知组或该组未配置渠道；外发渠道由通知组决定（B4 渠道外发能力就绪后生效）。
              </div>
            </template>

            <div class="mc-drawer-section">组策略</div>
            <div class="mc-recipient-preview">
              静默：{{ currentGroup?.silentStartTime ? shortTime(currentGroup.silentStartTime) + ' ~ ' + shortTime(currentGroup.silentEndTime) : '不静默' }}；
              限流：{{ currentGroup?.rateLimitCount ? currentGroup.rateLimitCount + ' 条 / ' + currentGroup.rateLimitWindow + ' 秒' : '不限' }}
            </div>
          </div>
        </el-card>
      </div>
    </div>

    <div class="mc-sticky-bar">
      <span class="hint">发送前会二次确认收件人数与是否广播；广播不写收件箱。</span>
      <div class="btns">
        <el-button size="small" @click="previewVisible = true">预览</el-button>
        <el-button
          type="primary"
          size="small"
          :loading="sending"
          v-hasPermi="['message:send:manual']"
          @click="handleSend"
        >立即发送</el-button>
      </div>
    </div>

    <el-dialog v-model="previewVisible" title="发送预览" width="620px" append-to-body>
      <div class="mc-content-preview" style="margin-bottom: 14px">
        <h4>{{ previewTitle }}</h4>
        <p>{{ previewContent }}</p>
      </div>
      <el-descriptions :column="1" border size="small" class="mc-kv">
        <el-descriptions-item label="发送方式">
          {{ form.broadcast ? '广播（全员）' : '定向发送' }}
        </el-descriptions-item>
        <el-descriptions-item label="收件人">{{ recipientSummary }}</el-descriptions-item>
        <el-descriptions-item label="事件">{{ activeEvent?.eventCode || '-' }}</el-descriptions-item>
        <el-descriptions-item label="外发渠道">
          {{ channelRows.length ? channelRows.map(item => (dict.label.msg_channel_type[item.channelType] || item.channelType) + ' · ' + item.accountName).join('；') : '由通知组决定 / 未配置' }}
        </el-descriptions-item>
      </el-descriptions>
      <template #footer>
        <el-button @click="previewVisible = false">关闭</el-button>
        <el-button type="primary" @click="sendFromPreview">立即发送</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { checkPermi } from '@/utils/permission'
import { getGroupChannels, getGroupMembers, sendManualMessage } from '@/api/message/center'
import useDict from '@/utils/dict/useDict'
import {
  loadAllAccounts,
  loadAllEvents,
  loadAllGroups,
  loadEventGroupBindings,
  parseIdList,
  parseVariableSchema,
  renderTemplate
} from '@/utils/messageCenter'
import HelpTip from '../components/HelpTip.vue'

defineOptions({ name: 'MessageCenterSend' })

const dict = useDict('msg_channel_type', 'msg_status')

const loading = ref(false)
const sending = ref(false)
const sendMode = ref('TEMPLATE')
const formRef = ref()
const previewVisible = ref(false)
const lastMessageId = ref('')

const events = ref([])
const groups = ref([])
const accounts = ref([])
const eventGroupMap = ref({})
const groupMembers = ref([])
const groupChannels = ref([])

const canViewGroups = checkPermi(['message:notify-group:page']) && checkPermi(['message:notify-group:query'])
const canViewAccounts = checkPermi(['message:channel-account:page'])

const form = reactive({
  eventCode: '',
  variables: {},
  title: '',
  content: '',
  broadcast: false,
  recipientMode: 'GROUP',
  groupId: '',
  userIdsText: '',
  bizType: '',
  bizId: '',
  idemKey: ''
})

const templateEvents = computed(() => events.value.filter(event => event.eventCode !== 'ADMIN_MANUAL_NOTIFY'))
const manualEvent = computed(() => events.value.find(event => event.eventCode === 'ADMIN_MANUAL_NOTIFY'))
const activeEvent = computed(() => {
  if (sendMode.value === 'FREE') {
    return manualEvent.value || {
      eventCode: 'ADMIN_MANUAL_NOTIFY',
      eventName: '人工通知（事件未初始化）',
      status: 1,
      allowBroadcast: 0,
      variableSchema: '[]'
    }
  }
  return events.value.find(event => event.eventCode === form.eventCode) || null
})
const allowBroadcast = computed(() => activeEvent.value?.allowBroadcast === 1)
const variableDefinitions = computed(() =>
  sendMode.value === 'FREE' ? [] : parseVariableSchema(activeEvent.value?.variableSchema)
)

const eventGroups = computed(() => {
  const list = eventGroupMap.value[activeEvent.value?.eventCode] || []
  return list.map(binding => {
    const group = groups.value.find(item => item.id === binding.id)
    return group || { id: binding.id, groupName: binding.name, groupCode: binding.code }
  })
})

const currentGroup = computed(() => groups.value.find(group => group.id === form.groupId) || null)
const parsedUserIds = computed(() => parseIdList(form.userIdsText))

const channelRows = computed(() =>
  groupChannels.value.map(channel => {
    const account = accounts.value.find(item => item.id === channel.accountId)
    return {
      ...channel,
      accountName: account ? account.accountName : (channel.accountId || '-')
    }
  })
)

const previewTitle = computed(() => {
  if (sendMode.value === 'FREE') return form.title || '（未填写标题）'
  return renderTemplate(activeEvent.value?.defaultTitle, form.variables) || '（无标题）'
})

const previewContent = computed(() => {
  if (sendMode.value === 'FREE') return form.content || '（未填写正文）'
  return renderTemplate(activeEvent.value?.defaultContent, form.variables) || '（无正文）'
})

const jumpPreview = computed(() => {
  if (sendMode.value === 'FREE' || !activeEvent.value) {
    return { general: '', app: '', pc: '' }
  }
  const event = activeEvent.value
  return {
    general: renderTemplate(event.defaultJumpPath, form.variables),
    app: renderTemplate(event.defaultJumpPathApp || event.defaultJumpPath, form.variables),
    pc: renderTemplate(event.defaultJumpPathPc || event.defaultJumpPath, form.variables)
  }
})

const recipientSummary = computed(() => {
  if (form.broadcast) return '全员广播'
  if (form.recipientMode === 'USERS') {
    return `${parsedUserIds.value.length} 人（指定用户）`
  }
  if (!currentGroup.value) return '未选择通知组'
  const userCount = groupMembers.value.filter(member => member.memberType === 'USER').length
  const roleCount = groupMembers.value.filter(member => member.memberType === 'ROLE').length
  const allCount = groupMembers.value.filter(member => member.memberType === 'ALL').length
  const targetCount = groupMembers.value.filter(member => member.memberType === 'TARGET').length
  const parts = []
  if (userCount) parts.push(`用户 ${userCount} 个`)
  if (roleCount) parts.push(`角色 ${roleCount} 个`)
  if (allCount) parts.push('全员')
  if (targetCount) parts.push(`渠道目标 ${targetCount} 个`)
  const detail = parts.length ? parts.join(' / ') : '暂无成员'
  return `通知组「${currentGroup.value.groupName}」：${detail}（角色/全员由服务端展开）`
})

const recipientCountText = computed(() => {
  if (form.broadcast) return '全体用户（广播）'
  if (form.recipientMode === 'USERS') return `${parsedUserIds.value.length} 人`
  if (!currentGroup.value) return '未选择通知组（0 人）'
  return `组成员 ${groupMembers.value.length} 个（角色/全员由服务端展开）`
})

const rules = computed(() => {
  if (sendMode.value === 'FREE') {
    return {
      title: [{ required: true, message: '标题不能为空', trigger: 'blur' }],
      content: [{ required: true, message: '正文不能为空', trigger: 'blur' }]
    }
  }
  return {
    eventCode: [{ required: true, message: '请选择事件', trigger: 'change' }]
  }
})

function shortTime(value) {
  return String(value || '').slice(0, 5)
}

function initVariables() {
  const variables = {}
  variableDefinitions.value.forEach(variable => {
    variables[variable.name] = ''
  })
  form.variables = variables
}

function handleEventChange() {
  const event = events.value.find(item => item.eventCode === form.eventCode)
  if (!event) return
  initVariables()
  if (!event.allowBroadcast) form.broadcast = false
  const bound = eventGroupMap.value[event.eventCode] || []
  if (bound.length) {
    form.groupId = bound[0].id
    form.recipientMode = 'GROUP'
    handleGroupChange()
  } else {
    form.groupId = ''
    form.recipientMode = 'USERS'
    groupMembers.value = []
    groupChannels.value = []
  }
}

async function handleGroupChange() {
  if (!form.groupId || !canViewGroups) {
    groupMembers.value = []
    groupChannels.value = []
    return
  }
  try {
    const [memberRes, channelRes] = await Promise.all([
      getGroupMembers(form.groupId),
      getGroupChannels(form.groupId)
    ])
    groupMembers.value = memberRes.data || []
    groupChannels.value = channelRes.data || []
  } catch {
    groupMembers.value = []
    groupChannels.value = []
  }
}

function validateBeforeSend() {
  const event = activeEvent.value
  if (!event) {
    ElMessage.error('请选择事件')
    return false
  }
  if (event.status === 1) {
    ElMessage.error('该事件已停用，请先启用后再发送')
    return false
  }
  if (sendMode.value === 'FREE') {
    if (!form.title.trim()) {
      ElMessage.error('标题不能为空')
      return false
    }
    if (!form.content.trim()) {
      ElMessage.error('正文不能为空')
      return false
    }
  } else {
    const missing = variableDefinitions.value
      .filter(variable => variable.required && !String(form.variables[variable.name] ?? '').trim())
      .map(variable => variable.name)
    if (missing.length) {
      ElMessage.error(`请填写必填变量：${missing.join('、')}`)
      return false
    }
  }
  if (form.broadcast && !allowBroadcast.value) {
    ElMessage.error('该事件未开启广播，只能按指定用户发送')
    return false
  }
  if (!form.broadcast && form.recipientMode === 'USERS') {
    if (!parsedUserIds.value.length) {
      ElMessage.error('请至少填写一个用户ID')
      return false
    }
    if (parsedUserIds.value.length > 1000) {
      ElMessage.error('单次收件人不能超过 1000，请改用广播')
      return false
    }
  }
  if (!form.broadcast && form.recipientMode === 'GROUP' && !form.groupId) {
    ElMessage.error('请选择通知组')
    return false
  }
  return true
}

async function buildPayload() {
  const payload = {
    eventCode: sendMode.value === 'FREE' ? 'ADMIN_MANUAL_NOTIFY' : form.eventCode,
    variables: sendMode.value === 'FREE' ? {} : { ...form.variables },
    broadcast: form.broadcast,
    bizType: form.bizType || undefined,
    bizId: form.bizId || undefined,
    idemKey: form.idemKey.trim() || undefined
  }
  if (sendMode.value === 'FREE') {
    payload.title = form.title.trim()
    payload.content = form.content
  }
  if (!form.broadcast) {
    if (form.recipientMode === 'USERS') {
      payload.userIds = parsedUserIds.value
    }
  }
  return payload
}

async function handleSend() {
  try {
    await formRef.value.validate()
  } catch {
    return
  }
  if (!validateBeforeSend()) return

  const way = form.broadcast ? '广播（全员）' : '定向发送'
  const recipientText = form.broadcast ? '全体用户' : recipientCountText.value
  try {
    await ElMessageBox.confirm(
      `本次为${way}，收件人：${recipientText}。发送后将立即推送，确认发送？`,
      '发送确认',
      { type: 'warning', confirmButtonText: '立即发送', cancelButtonText: '取消' }
    )
  } catch {
    return
  }

  sending.value = true
  try {
    const res = await sendManualMessage(await buildPayload())
    lastMessageId.value = res.data || ''
    ElMessage.success(`发送成功${lastMessageId.value ? '，消息ID：' + lastMessageId.value : ''}`)
  } finally {
    sending.value = false
  }
}

function sendFromPreview() {
  previewVisible.value = false
  handleSend()
}

watch(sendMode, () => {
  nextTick(() => {
    formRef.value?.clearValidate()
  })
  if (sendMode.value === 'TEMPLATE') {
    if (!form.eventCode) {
      const first = templateEvents.value.find(event => event.status === 0)
      if (first) {
        form.eventCode = first.eventCode
        handleEventChange()
      }
    }
  } else {
    form.broadcast = allowBroadcast.value ? form.broadcast : false
    if (form.recipientMode === 'GROUP' && !eventGroups.value.length) {
      form.recipientMode = 'USERS'
    }
  }
})

watch(allowBroadcast, value => {
  if (!value) form.broadcast = false
})

watch(() => form.broadcast, value => {
  if (!value && form.recipientMode === 'GROUP' && !eventGroups.value.length) {
    form.recipientMode = 'USERS'
  }
})

async function init() {
  loading.value = true
  try {
    const [eventResult, groupResult, accountResult] = await Promise.allSettled([
      loadAllEvents(),
      canViewGroups ? loadAllGroups() : Promise.resolve([]),
      canViewAccounts ? loadAllAccounts() : Promise.resolve([])
    ])
    events.value = eventResult.status === 'fulfilled' ? eventResult.value : []
    groups.value = groupResult.status === 'fulfilled' ? groupResult.value : []
    accounts.value = accountResult.status === 'fulfilled' ? accountResult.value : []
    if (canViewGroups && groups.value.length) {
      eventGroupMap.value = await loadEventGroupBindings(groups.value)
    }
    const first = templateEvents.value.find(event => event.status === 0)
    if (first) {
      form.eventCode = first.eventCode
      handleEventChange()
    } else {
      sendMode.value = 'FREE'
    }
  } finally {
    loading.value = false
  }
}

onMounted(init)
</script>

<style lang="scss" scoped>
@use "@/assets/styles/message-center.scss" as *;
</style>
