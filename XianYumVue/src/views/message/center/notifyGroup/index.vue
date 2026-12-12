<template>
  <div class="app-container mc-page">
    <div class="mc-note">
      <b>通知组</b>用于管理一类通知的收件人和发送策略。组内可维护成员、渠道、静默时段和发送频率；人员调整只需修改通知组，
      无需改动事件。业务方明确指定收件人时，以指定人员为准，但渠道、静默和限流仍按通知组配置执行。
    </div>

    <el-card class="mc-card" shadow="never">
      <template #header>
        <div class="mc-card-header">
          <span>通知组</span>
          <el-button
            type="primary"
            size="small"
            :icon="Plus"
            v-hasPermi="['message:notify-group:save']"
            @click="openGroupDialog()"
          >新建通知组</el-button>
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
          <el-table-column label="组编码" prop="groupCode" width="180" align="center" show-overflow-tooltip>
            <template #default="{ row }">
              <span class="mc-mono">{{ row.groupCode }}</span>
            </template>
          </el-table-column>
          <el-table-column label="名称" prop="groupName" min-width="140" align="center" show-overflow-tooltip />
          <el-table-column label="成员" width="70" align="center">
            <template #default="{ row }">{{ (row.members || []).length }} 个</template>
          </el-table-column>
          <el-table-column label="渠道" min-width="170" align="center">
            <template #default="{ row }">
              <div v-if="(row.channels || []).length" class="mc-channel-tags">
                <el-tag
                  v-for="channel in row.channels"
                  :key="channel.id"
                  size="small"
                  class="mc-tag-gap"
                >{{ dict.label.msg_channel_type[channel.channelType] || channel.channelType }}</el-tag>
              </div>
              <el-tag v-else size="small" type="warning">未配渠道</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="静默时段" width="155" align="center">
            <template #default="{ row }">
              <template v-if="row.silentStartTime">
                <span class="mc-mono">{{ shortTime(row.silentStartTime) }} ~ {{ shortTime(row.silentEndTime) }}</span>
                <el-tag v-if="row.silentStartTime > row.silentEndTime" size="small" type="info" style="margin-left: 4px">跨天</el-tag>
              </template>
              <el-tag v-else size="small" type="info">不静默</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="限流" width="120" align="center">
            <template #default="{ row }">
              <span v-if="row.rateLimitCount">{{ row.rateLimitCount }} 条 / {{ row.rateLimitWindow }} 秒</span>
              <el-tag v-else size="small" type="info">不限</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="被事件引用" width="100" align="center">
            <template #default="{ row }">
              <el-tag v-if="(row.bindings || []).length" size="small" type="info">{{ (row.bindings || []).length }} 个</el-tag>
              <span v-else class="mc-muted">0</span>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="80" align="center">
            <template #default="{ row }">
              <dict-tag :options="dict.type.msg_status" :value="row.status" />
            </template>
          </el-table-column>
          <el-table-column label="操作" width="190" fixed="right" align="center">
            <template #default="{ row }">
              <el-button
                size="small"
                type="primary"
                link
                :icon="Setting"
                v-hasPermi="['message:notify-group:query']"
                @click="openDrawer(row)"
              >配置</el-button>
              <el-button
                size="small"
                type="primary"
                link
                :icon="Edit"
                v-hasPermi="['message:notify-group:update']"
                @click="openGroupDialog(row)"
              >编辑</el-button>
              <el-button
                size="small"
                type="primary"
                link
                :icon="Delete"
                v-hasPermi="['message:notify-group:delete']"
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

    <!-- 通知组基础信息 -->
    <el-dialog
      v-model="groupDialogVisible"
      :title="groupDialogTitle"
      width="560px"
      append-to-body
      destroy-on-close
    >
      <el-form ref="groupFormRef" :model="groupForm" :rules="groupRules" label-width="100px">
        <el-form-item prop="groupCode">
          <template #label>
            <span>组编码<help-tip content="仅允许大写字母、数字和下划线" /></span>
          </template>
          <el-input v-model="groupForm.groupCode" placeholder="大写+下划线，如 OPS_ONCALL" @input="onGroupCodeInput" />
        </el-form-item>
        <el-form-item label="组名称" prop="groupName">
          <el-input v-model="groupForm.groupName" placeholder="通知组名称" />
        </el-form-item>
        <el-form-item label="用途说明">
          <el-input v-model="groupForm.description" type="textarea" :rows="3" maxlength="255" placeholder="选填" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="groupForm.status" style="width: 100%">
            <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="groupDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="groupSubmitting" @click="submitGroup">保存</el-button>
      </template>
    </el-dialog>

    <!-- 通知组配置抽屉 -->
    <el-drawer
      v-model="drawerVisible"
      :title="drawerTitle"
      size="780px"
      destroy-on-close
    >
      <el-tabs v-model="activeTab" v-loading="detailLoading" class="mc-drawer-tabs">
        <el-tab-pane label="成员（人员 / 渠道目标）" name="members">
          <div class="mc-note">
            <b>人员成员</b>（用户 / 角色 / 全员）会生成站内消息，并按用户资料确定发送地址；
            <b>渠道目标</b>自带渠道和账号，只做外部渠道发送，不生成站内消息。业务方明确指定收件人时，本组成员不再生效。
            钉钉、飞书、微信群机器人和自定义 Webhook <b>无需在此添加成员</b>，请到「渠道与账号」中配置渠道和机器人账号。
          </div>
          <el-table :data="members" size="small" row-key="id">
            <el-table-column label="类型" width="110" align="center">
              <template #default="{ row }">
                <dict-tag :options="dict.type.msg_member_type" :value="row.memberType" />
              </template>
            </el-table-column>
            <el-table-column label="成员 / 地址" min-width="160" align="center" show-overflow-tooltip>
              <template #default="{ row }">{{ memberDisplay(row) }}</template>
            </el-table-column>
            <el-table-column label="渠道 · 账号" min-width="150" align="center">
              <template #default="{ row }">
                <span v-if="row.memberType === 'TARGET'" class="mc-mono">{{ targetChannelText(row) }}</span>
                <span v-else class="mc-muted">-</span>
              </template>
            </el-table-column>
            <el-table-column label="站内信" width="80" align="center">
              <template #default="{ row }">
                <el-tag v-if="row.memberType === 'TARGET'" size="small" type="info">否</el-tag>
                <el-tag v-else size="small" type="success">是</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="状态" width="80" align="center">
              <template #default="{ row }">
                <dict-tag :options="dict.type.msg_status" :value="row.status" />
              </template>
            </el-table-column>
            <el-table-column label="操作" width="80" align="center">
              <template #default="{ row }">
                <el-button
                  link
                  type="danger"
                  size="small"
                  v-hasPermi="['message:notify-group:delete']"
                  @click="removeMember(row)"
                >移除</el-button>
              </template>
            </el-table-column>
          </el-table>

          <div class="mc-drawer-section">新增成员</div>
          <el-form :model="memberForm" class="mc-inline-form" label-width="92px">
            <el-row :gutter="12">
              <el-col :span="12">
                <el-form-item label="成员类型">
                  <el-select v-model="memberForm.memberType" style="width: 100%">
                    <el-option
                      v-for="item in dict.type.msg_member_type"
                      :key="item.value"
                      :label="item.label"
                      :value="item.value"
                    />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col v-if="memberForm.memberType === 'TARGET'" :span="12">
                <el-form-item label="渠道">
                  <el-select v-model="memberForm.channelType" style="width: 100%">
                    <el-option
                      v-for="channel in memberChannelOptions"
                      :key="channel.value"
                      :label="channel.label"
                      :value="channel.value"
                    />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col v-if="memberForm.memberType === 'TARGET'" :span="12">
                <el-form-item label="账号">
                  <el-select v-model="memberForm.accountId" clearable style="width: 100%" placeholder="选择渠道账号">
                    <el-option
                      v-for="account in memberAccountOptions"
                      :key="account.id"
                      :label="account.accountName + (account.status === 1 ? '（禁用）' : '')"
                      :value="account.id"
                    />
                    <el-option v-if="!memberAccountOptions.length" disabled value="" label="该渠道暂无账号" />
                  </el-select>
                </el-form-item>
              </el-col>
            </el-row>
            <el-form-item>
              <template #label>
                <span>{{ memberForm.memberType === 'TARGET' ? '目标地址' : '成员值' }}<help-tip :content="memberValueTip" /></span>
              </template>
              <el-select
                v-if="memberForm.memberType === 'USER'"
                v-model="memberForm.memberValue"
                filterable
                remote
                clearable
                :remote-method="searchUsers"
                :loading="userLoading"
                placeholder="输入登录账号搜索用户"
                style="width: 100%"
              >
                <el-option
                  v-for="user in userOptions"
                  :key="user.id"
                  :label="userOptionLabel(user)"
                  :value="user.id"
                />
                <template v-if="userOptions.length < userTotal" #footer>
                  <el-button link type="primary" size="small" @click="loadMoreUsers">
                    加载更多（{{ userOptions.length }}/{{ userTotal }}）
                  </el-button>
                </template>
              </el-select>
              <el-select
                v-else-if="memberForm.memberType === 'ROLE'"
                v-model="memberForm.memberValue"
                filterable
                remote
                clearable
                :remote-method="searchRoles"
                :loading="roleLoading"
                placeholder="输入角色名称搜索"
                style="width: 100%"
              >
                <el-option
                  v-for="role in roleOptions"
                  :key="role.id"
                  :label="roleOptionLabel(role)"
                  :value="role.id"
                />
                <template v-if="roleOptions.length < roleTotal" #footer>
                  <el-button link type="primary" size="small" @click="loadMoreRoles">
                    加载更多（{{ roleOptions.length }}/{{ roleTotal }}）
                  </el-button>
                </template>
              </el-select>
              <el-input
                v-else
                v-model="memberForm.memberValue"
                :disabled="memberForm.memberType === 'ALL'"
                :placeholder="memberValuePlaceholder"
              />
            </el-form-item>
            <el-button
              type="primary"
              size="small"
              :icon="Plus"
              v-hasPermi="['message:notify-group:save']"
              @click="addMember"
            >添加成员</el-button>
          </el-form>
        </el-tab-pane>

        <el-tab-pane label="渠道与账号" name="channels">
          <div class="mc-note">
            同一渠道可以配置多个账号，优先级数字越小越优先。钉钉、飞书、微信群机器人和自定义 Webhook
            只需在此配置渠道与账号，<b>无需再添加成员</b>，保存后本组会直接向机器人推送；发送失败不会自动切换账号。
          </div>
          <el-table :data="channels" size="small" row-key="id">
            <el-table-column label="渠道" width="150" align="center">
              <template #default="{ row }">
                <el-tag size="small" effect="plain">{{ dict.label.msg_channel_type[row.channelType] || row.channelType }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="账号" min-width="160" align="center">
              <template #default="{ row }">{{ accountName(row.accountId) }}</template>
            </el-table-column>
            <el-table-column label="优先级" prop="priority" width="90" align="center" />
            <el-table-column label="状态" width="80" align="center">
              <template #default="{ row }">
                <dict-tag :options="dict.type.msg_status" :value="row.status" />
              </template>
            </el-table-column>
            <el-table-column label="操作" width="80" align="center">
              <template #default="{ row }">
                <el-button
                  link
                  type="danger"
                  size="small"
                  v-hasPermi="['message:notify-group:delete']"
                  @click="removeChannel(row)"
                >移除</el-button>
              </template>
            </el-table-column>
          </el-table>

          <div class="mc-drawer-section">新增渠道</div>
          <el-form :model="channelForm" class="mc-inline-form" label-width="92px">
            <el-row :gutter="12">
              <el-col :span="8">
                <el-form-item label="渠道类型">
                  <el-select v-model="channelForm.channelType" style="width: 100%">
                    <el-option
                      v-for="channel in dict.type.msg_channel_type"
                      :key="channel.value"
                      :label="channel.label"
                      :value="channel.value"
                    />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="10">
                <el-form-item label="账号">
                  <el-select v-model="channelForm.accountId" clearable style="width: 100%" placeholder="选择渠道账号">
                    <el-option
                      v-for="account in channelAccountOptions"
                      :key="account.id"
                      :label="account.accountName + (account.status === 1 ? '（禁用）' : '')"
                      :value="account.id"
                    />
                    <el-option v-if="!channelAccountOptions.length" disabled value="" label="该渠道暂无账号" />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="6">
                <el-form-item label="优先级">
                  <el-input-number v-model="channelForm.priority" :min="0" :controls="false" style="width: 100%" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-button
              type="primary"
              size="small"
              :icon="Plus"
              v-hasPermi="['message:notify-group:save']"
              @click="addChannel"
            >添加渠道</el-button>
          </el-form>
        </el-tab-pane>

        <el-tab-pane label="静默与限流" name="policy">
          <el-form :model="policyForm" class="mc-inline-form" label-width="150px">
            <el-form-item label="每日静默开始时间">
              <el-time-picker
                v-model="policyForm.silentStartTime"
                value-format="HH:mm:ss"
                format="HH:mm:ss"
                placeholder="为空表示不静默"
                style="width: 220px"
              />
            </el-form-item>
            <el-form-item label="每日静默结束时间">
              <el-time-picker
                v-model="policyForm.silentEndTime"
                value-format="HH:mm:ss"
                format="HH:mm:ss"
                placeholder="开始时间大于结束时间表示跨天"
                style="width: 220px"
              />
            </el-form-item>
            <div class="mc-note">
              静默时段内不发送消息，也不会延迟到静默结束后自动补发；静默结束后可在投递记录中人工重试。
            </div>
            <el-row :gutter="12">
              <el-col :span="12">
                <el-form-item label="限流条数">
                  <el-input-number
                    v-model="policyForm.rateLimitCount"
                    :min="1"
                    :controls="false"
                    :value-on-clear="null"
                    placeholder="空=不限"
                    style="width: 100%"
                  />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="限流窗口（秒）">
                  <el-input-number
                    v-model="policyForm.rateLimitWindow"
                    :min="1"
                    :controls="false"
                    :value-on-clear="null"
                    placeholder="与限流条数成对填写"
                    style="width: 100%"
                  />
                </el-form-item>
              </el-col>
            </el-row>
            <div class="mc-note">
              限流按通知组、事件和时间窗口统计；超过上限的消息将不再发送，可在投递记录中查看并人工处理。
            </div>
            <el-form-item label="状态">
              <el-select v-model="policyForm.status" style="width: 220px">
                <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
            <el-button
              type="primary"
              size="small"
              v-hasPermi="['message:notify-group:update']"
              @click="savePolicy"
            >保存策略</el-button>
          </el-form>
        </el-tab-pane>

        <el-tab-pane label="关联事件" name="events">
          <div class="mc-note">
            一个事件可以关联多个通知组，一个通知组也可以服务多个事件；删除通知组前需先解除与事件的关联。
          </div>
          <el-table :data="bindings" size="small" row-key="id">
            <el-table-column label="事件编码" width="240" align="center">
              <template #default="{ row }">
                <span class="mc-mono">{{ row.eventCode }}</span>
              </template>
            </el-table-column>
            <el-table-column label="事件名称" min-width="160" align="center">
              <template #default="{ row }">{{ eventName(row.eventCode) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="90" align="center">
              <template #default="{ row }">
                <el-button
                  link
                  type="danger"
                  size="small"
                  v-hasPermi="['message:notify-group:delete']"
                  @click="unbindEvent(row)"
                >解绑</el-button>
              </template>
            </el-table-column>
          </el-table>

          <div class="mc-drawer-section">绑定事件</div>
          <el-form :model="bindForm" class="mc-inline-form" label-width="92px">
            <el-form-item label="选择事件">
              <el-select v-model="bindForm.eventCode" clearable placeholder="选择未绑定事件" style="width: 100%">
                <el-option
                  v-for="event in unboundEvents"
                  :key="event.eventCode"
                  :label="event.eventCode + ' · ' + event.eventName"
                  :value="event.eventCode"
                />
                <el-option v-if="!unboundEvents.length" disabled value="" label="没有可绑定的事件" />
              </el-select>
            </el-form-item>
            <el-button
              type="primary"
              size="small"
              v-hasPermi="['message:notify-group:save']"
              @click="bindEvent"
            >绑定</el-button>
          </el-form>
        </el-tab-pane>
      </el-tabs>

      <template #footer>
        <el-button @click="drawerVisible = false">关闭</el-button>
      </template>
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { checkPermi } from '@/utils/permission'
import { Delete, Edit, Plus, Setting } from '@element-plus/icons-vue'
import {
  deleteGroupChannels,
  deleteGroupEvents,
  deleteGroupMembers,
  deleteNotifyGroup,
  getGroupChannels,
  getGroupEvents,
  getGroupMembers,
  getNotifyGroupPage,
  saveGroupChannel,
  saveGroupEvent,
  saveGroupMember,
  saveNotifyGroup,
  updateNotifyGroup
} from '@/api/message/center'
import useDict from '@/utils/dict/useDict'
import { listUser } from '@/api/system/user'
import { listRole } from '@/api/system/role'
import {
  loadAccountRequiredChannels,
  loadAllAccounts,
  loadAllEvents,
  loadGroupDetail,
  toDictOptions,
  toUpperCode
} from '@/utils/messageCenter'
import HelpTip from '../components/HelpTip.vue'

defineOptions({ name: 'MessageCenterNotifyGroup' })

const dict = useDict('msg_channel_type', 'msg_status', 'msg_member_type')
/** 状态字典转数字选项，表单与查询统一用 0/1 */
const statusOptions = computed(() => toDictOptions(dict.type.msg_status, { numeric: true }))
/** 必须绑定账号的渠道，来自公共常量 MESSAGE_ACCOUNT_REQUIRED_CHANNELS */
const accountRequiredChannels = ref([])
/** Webhook 渠道编码后缀：此类渠道直接使用目标地址发送，无需发送账号 */
const WEBHOOK_CHANNEL_SUFFIX = '-webhook'

const loading = ref(false)
const total = ref(0)
const list = ref([])
const queryParams = ref({
  pageNum: 1,
  pageSize: 10,
  groupCode: '',
  groupName: '',
  status: ''
})

const queryFields = computed(() => [
  { prop: 'groupCode', label: '组编码' },
  { prop: 'groupName', label: '组名称' },
  { prop: 'status', label: '状态', type: 'select', options: statusOptions.value }
])

const accounts = ref([])
const allEvents = ref([])

const groupDialogVisible = ref(false)
const groupDialogTitle = ref('新建通知组')
const groupSubmitting = ref(false)
const groupFormRef = ref()
const groupForm = ref(createEmptyGroup())
const groupRules = {
  groupCode: [
    { required: true, message: '通知组编码不能为空', trigger: 'blur' },
    { pattern: /^[A-Z0-9_]{2,64}$/, message: '只允许大写字母、数字和下划线（2-64 位）', trigger: ['blur', 'change'] }
  ],
  groupName: [{ required: true, message: '通知组名称不能为空', trigger: 'blur' }]
}

function onGroupCodeInput(value) {
  groupForm.value.groupCode = toUpperCode(value)
}

const drawerVisible = ref(false)
const activeTab = ref('members')
const activeGroup = ref(null)
const members = ref([])
const channels = ref([])
const bindings = ref([])
const detailLoading = ref(false)

const memberForm = reactive({
  memberType: 'USER',
  memberValue: '',
  channelType: 'email',
  accountId: ''
})
const channelForm = reactive({
  channelType: 'email',
  accountId: '',
  priority: 0
})
const policyForm = reactive({
  silentStartTime: '',
  silentEndTime: '',
  rateLimitCount: null,
  rateLimitWindow: null,
  status: 0
})
const bindForm = reactive({ eventCode: '' })

const drawerTitle = computed(() =>
  activeGroup.value ? `${activeGroup.value.groupName} · ${activeGroup.value.groupCode}` : '通知组配置'
)

const memberAccountOptions = computed(() =>
  accounts.value.filter(account => account.channelType === memberForm.channelType)
)
/** 渠道目标可选的渠道：Webhook 机器人在「渠道与账号」配置，不通过成员添加 */
const memberChannelOptions = computed(() =>
  dict.type.msg_channel_type.filter(channel => !isWebhookChannel(channel.value))
)
const channelAccountOptions = computed(() =>
  accounts.value.filter(account => account.channelType === channelForm.channelType)
)

const memberValuePlaceholder = computed(() => {
  if (memberForm.memberType === 'TARGET') return '邮箱 / 手机号 / 企微 userid'
  if (memberForm.memberType === 'ALL') return 'ALL'
  if (memberForm.memberType === 'ROLE') return '角色ID'
  return '用户ID'
})

const memberValueTip = computed(() => {
  if (memberForm.memberType === 'TARGET') {
    return '只外发，不产站内信；需绑定账号的渠道请选择发送账号，Webhook 机器人在「渠道与账号」中配置'
  }
  if (memberForm.memberType === 'ROLE') return '按角色展开为角色下全部用户，产站内信'
  if (memberForm.memberType === 'ALL') return '全员，产站内信'
  return '选择系统用户，产站内信'
})

/** 用户/角色下拉每页条数 */
const MEMBER_OPTION_PAGE_SIZE = 20
const userOptions = ref([])
const userTotal = ref(0)
const userLoading = ref(false)
const userKeyword = ref('')
const userPage = ref(1)
const roleOptions = ref([])
const roleTotal = ref(0)
const roleLoading = ref(false)
const roleKeyword = ref('')
const rolePage = ref(1)
let userSearchTimer = null
let roleSearchTimer = null

/**
 * 分页加载系统用户，pageNum 为 1 时覆盖列表，否则追加
 */
async function loadUserOptions(keyword = '', pageNum = 1) {
  userLoading.value = true
  try {
    const params = { pageNum, pageSize: MEMBER_OPTION_PAGE_SIZE }
    if (keyword) params.username = keyword
    const res = await listUser(params)
    const rows = res.data || []
    userOptions.value = pageNum === 1 ? rows : userOptions.value.concat(rows)
    userTotal.value = Number(res.total || 0)
    userKeyword.value = keyword
    userPage.value = pageNum
  } finally {
    userLoading.value = false
  }
}

/** 用户搜索输入防抖，避免逐字请求 */
function searchUsers(keyword = '') {
  clearTimeout(userSearchTimer)
  userSearchTimer = setTimeout(() => loadUserOptions(String(keyword).trim()), 300)
}

function loadMoreUsers() {
  loadUserOptions(userKeyword.value, userPage.value + 1)
}

/**
 * 分页加载角色，pageNum 为 1 时覆盖列表，否则追加
 */
async function loadRoleOptions(keyword = '', pageNum = 1) {
  roleLoading.value = true
  try {
    const params = { pageNum, pageSize: MEMBER_OPTION_PAGE_SIZE }
    if (keyword) params.roleName = keyword
    const res = await listRole(params)
    const rows = res.data || []
    roleOptions.value = pageNum === 1 ? rows : roleOptions.value.concat(rows)
    roleTotal.value = Number(res.total || 0)
    roleKeyword.value = keyword
    rolePage.value = pageNum
  } finally {
    roleLoading.value = false
  }
}

/** 角色搜索输入防抖 */
function searchRoles(keyword = '') {
  clearTimeout(roleSearchTimer)
  roleSearchTimer = setTimeout(() => loadRoleOptions(String(keyword).trim()), 300)
}

function loadMoreRoles() {
  loadRoleOptions(roleKeyword.value, rolePage.value + 1)
}

/** 用户下拉展示「昵称（登录账号）」 */
function userOptionLabel(user) {
  if (user.nickName && user.username) return `${user.nickName}（${user.username}）`
  return user.nickName || user.username || user.id
}

/** 角色下拉展示「角色名称（权限字符）」 */
function roleOptionLabel(role) {
  if (role.roleName && role.roleKey) return `${role.roleName}（${role.roleKey}）`
  return role.roleName || role.roleKey || role.id
}

const unboundEvents = computed(() => {
  const bound = new Set(bindings.value.map(item => item.eventCode))
  return allEvents.value.filter(event => !bound.has(event.eventCode))
})

function createEmptyGroup() {
  return {
    id: '',
    groupCode: '',
    groupName: '',
    description: '',
    silentStartTime: '',
    silentEndTime: '',
    rateLimitCount: null,
    rateLimitWindow: null,
    status: 0
  }
}

function shortTime(value) {
  return String(value || '').slice(0, 5)
}

function buildQueryParams() {
  const params = {
    pageNum: queryParams.value.pageNum,
    pageSize: queryParams.value.pageSize
  }
  if (queryParams.value.groupCode) params.groupCode = queryParams.value.groupCode
  if (queryParams.value.groupName) params.groupName = queryParams.value.groupName
  if (queryParams.value.status !== '' && queryParams.value.status !== null) params.status = queryParams.value.status
  return params
}

async function getList() {
  loading.value = true
  try {
    const res = await getNotifyGroupPage(buildQueryParams())
    const rows = (res.data || []).map(item => ({ ...item, members: [], channels: [], bindings: [] }))
    list.value = rows
    total.value = Number(res.total || 0)
    await Promise.all(rows.map(async row => {
      try {
        const [memberRes, channelRes, eventRes] = await Promise.all([
          getGroupMembers(row.id),
          getGroupChannels(row.id),
          getGroupEvents(row.id)
        ])
        row.members = memberRes.data || []
        row.channels = channelRes.data || []
        row.bindings = eventRes.data || []
      } catch {
        row.members = []
        row.channels = []
        row.bindings = []
      }
    }))
  } finally {
    loading.value = false
  }
}

async function loadMeta() {
  if (checkPermi(['message:channel-account:page'])) {
    try {
      accounts.value = await loadAllAccounts()
    } catch {
      accounts.value = []
    }
  }
  if (checkPermi(['message:event:page'])) {
    try {
      allEvents.value = await loadAllEvents()
    } catch {
      allEvents.value = []
    }
  }
}

function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

function resetQuery() {
  handleQuery()
}

function openGroupDialog(row) {
  if (row) {
    groupDialogTitle.value = '编辑通知组'
    groupForm.value = {
      id: row.id,
      groupCode: row.groupCode,
      groupName: row.groupName,
      description: row.description || '',
      silentStartTime: row.silentStartTime || '',
      silentEndTime: row.silentEndTime || '',
      rateLimitCount: row.rateLimitCount ?? null,
      rateLimitWindow: row.rateLimitWindow ?? null,
      status: row.status ?? 0
    }
  } else {
    groupDialogTitle.value = '新建通知组'
    groupForm.value = createEmptyGroup()
  }
  groupDialogVisible.value = true
}

async function submitGroup() {
  try {
    await groupFormRef.value.validate()
  } catch {
    return
  }
  const payload = {
    id: groupForm.value.id,
    groupCode: groupForm.value.groupCode.trim(),
    groupName: groupForm.value.groupName.trim(),
    description: groupForm.value.description || '',
    silentStartTime: groupForm.value.silentStartTime || null,
    silentEndTime: groupForm.value.silentEndTime || null,
    rateLimitCount: groupForm.value.rateLimitCount ?? null,
    rateLimitWindow: groupForm.value.rateLimitWindow ?? null,
    status: groupForm.value.status
  }
  groupSubmitting.value = true
  try {
    if (payload.id) {
      await updateNotifyGroup(payload)
      ElMessage.success('通知组已更新')
    } else {
      await saveNotifyGroup(payload)
      ElMessage.success('通知组已创建')
    }
    groupDialogVisible.value = false
    getList()
  } finally {
    groupSubmitting.value = false
  }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(
      `确定删除通知组「${row.groupName}」吗？组内成员与渠道将一并删除；若仍被事件使用，需先解绑后再删除。`,
      '删除通知组',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }
    )
    await deleteNotifyGroup([row.id])
    ElMessage.success('通知组已删除')
    getList()
  } catch {
    // 取消或请求失败
  }
}

async function openDrawer(row) {
  activeGroup.value = row
  activeTab.value = 'members'
  drawerVisible.value = true
  if (memberForm.memberType === 'USER' && !userOptions.value.length) loadUserOptions()
  await loadDetail()
}

async function loadDetail() {
  if (!activeGroup.value) return
  detailLoading.value = true
  try {
    const [detail, eventRes] = await Promise.all([
      loadGroupDetail(activeGroup.value.id),
      getGroupEvents(activeGroup.value.id)
    ])
    members.value = detail.members
    channels.value = detail.channels
    bindings.value = eventRes.data || []
    policyForm.silentStartTime = activeGroup.value.silentStartTime || ''
    policyForm.silentEndTime = activeGroup.value.silentEndTime || ''
    policyForm.rateLimitCount = activeGroup.value.rateLimitCount ?? null
    policyForm.rateLimitWindow = activeGroup.value.rateLimitWindow ?? null
    policyForm.status = activeGroup.value.status ?? 0
    syncRow()
  } finally {
    detailLoading.value = false
  }
}

function syncRow() {
  if (!activeGroup.value) return
  const row = list.value.find(item => item.id === activeGroup.value.id)
  if (!row) return
  row.members = members.value
  row.channels = channels.value
  row.bindings = bindings.value
}

/** 是否为 Webhook 渠道：直接使用目标地址发送，无需发送账号 */
function isWebhookChannel(channelType) {
  return String(channelType || '').endsWith(WEBHOOK_CHANNEL_SUFFIX)
}

function memberDisplay(member) {
  if (member.memberType === 'ALL') return '全员'
  if (member.memberType === 'TARGET') {
    return member.memberValue || '-'
  }
  return member.memberValue
}

function accountName(accountId) {
  const account = accounts.value.find(item => item.id === accountId)
  return account ? account.accountName : accountId || '-'
}

function targetChannelText(member) {
  const name = member.accountId ? accountName(member.accountId) : ''
  const channelText = dict.label.msg_channel_type[member.channelType] || member.channelType || '-'
  return `${channelText}${name ? ' · ' + name : ''}`
}

function eventName(eventCode) {
  return allEvents.value.find(item => item.eventCode === eventCode)?.eventName || '-'
}

watch(() => memberForm.memberType, type => {
  if (type === 'ALL') {
    memberForm.memberValue = 'ALL'
    memberForm.channelType = ''
    memberForm.accountId = ''
    return
  }
  if (type === 'TARGET') {
    memberForm.memberValue = ''
    if (!memberForm.channelType || isWebhookChannel(memberForm.channelType)) {
      memberForm.channelType = 'email'
    }
    memberForm.accountId = ''
    return
  }
  memberForm.memberValue = ''
  memberForm.channelType = ''
  memberForm.accountId = ''
  // 用户/角色改为下拉选择，首次切换时按页加载候选数据
  if (type === 'USER' && !userOptions.value.length) loadUserOptions()
  if (type === 'ROLE' && !roleOptions.value.length) loadRoleOptions()
})

watch(() => memberForm.channelType, () => {
  if (!memberAccountOptions.value.some(account => account.id === memberForm.accountId)) {
    memberForm.accountId = ''
  }
})

watch(() => channelForm.channelType, () => {
  if (!channelAccountOptions.value.some(account => account.id === channelForm.accountId)) {
    channelForm.accountId = ''
  }
})

async function addMember() {
  if (!activeGroup.value) return
  const type = memberForm.memberType
  const value = type === 'ALL' ? 'ALL' : (memberForm.memberValue || '').trim()
  if (type !== 'ALL' && !value) {
    ElMessage.error(type === 'TARGET' ? '请填写渠道目标地址' : (type === 'USER' ? '请选择系统用户' : '请选择角色'))
    return
  }
  if (type === 'TARGET' && accountRequiredChannels.value.includes(memberForm.channelType) && !memberForm.accountId) {
    ElMessage.error('该渠道需要选择发送账号')
    return
  }
  await saveGroupMember({
    groupId: activeGroup.value.id,
    memberType: type,
    memberValue: value,
    channelType: type === 'TARGET' ? memberForm.channelType : '',
    accountId: type === 'TARGET' ? memberForm.accountId : '',
    status: 0
  })
  ElMessage.success('成员已加入本组')
  memberForm.memberValue = ''
  memberForm.accountId = ''
  await loadDetail()
}

async function removeMember(row) {
  try {
    await ElMessageBox.confirm(`确定将「${memberDisplay(row)}」移出本组吗？移出后不再接收本组通知。`, '移除成员', {
      type: 'warning',
      confirmButtonText: '移除',
      cancelButtonText: '取消'
    })
    await deleteGroupMembers([row.id])
    ElMessage.success('成员已移出本组')
    await loadDetail()
  } catch {
    // 取消或请求失败
  }
}

async function addChannel() {
  if (!activeGroup.value) return
  if (!channelForm.channelType) {
    ElMessage.error('请选择要添加的渠道')
    return
  }
  if (!channelForm.accountId) {
    ElMessage.error('请选择该渠道的发送账号')
    return
  }
  await saveGroupChannel({
    groupId: activeGroup.value.id,
    channelType: channelForm.channelType,
    accountId: channelForm.accountId,
    priority: channelForm.priority ?? 0,
    status: 0
  })
  ElMessage.success('渠道已添加')
  channelForm.accountId = ''
  channelForm.priority = 0
  await loadDetail()
}

async function removeChannel(row) {
  try {
    await ElMessageBox.confirm(
      `确定移除渠道「${dict.label.msg_channel_type[row.channelType] || row.channelType} · ${accountName(row.accountId)}」吗？本组将不再通过该渠道发送。`,
      '移除渠道',
      {
        type: 'warning',
        confirmButtonText: '移除',
        cancelButtonText: '取消'
      }
    )
    await deleteGroupChannels([row.id])
    ElMessage.success('渠道已移除')
    await loadDetail()
  } catch {
    // 取消或请求失败
  }
}

async function savePolicy() {
  if (!activeGroup.value) return
  const hasStart = !!policyForm.silentStartTime
  const hasEnd = !!policyForm.silentEndTime
  if (hasStart !== hasEnd) {
    ElMessage.error('静默时段需同时填写开始和结束时间')
    return
  }
  if (hasStart && policyForm.silentStartTime === policyForm.silentEndTime) {
    ElMessage.error('静默开始与结束时间不能相同')
    return
  }
  const hasCount = policyForm.rateLimitCount !== null && policyForm.rateLimitCount !== undefined && policyForm.rateLimitCount !== ''
  const hasWindow = policyForm.rateLimitWindow !== null && policyForm.rateLimitWindow !== undefined && policyForm.rateLimitWindow !== ''
  if (hasCount !== hasWindow) {
    ElMessage.error('限流需要同时填写条数和时间窗口')
    return
  }
  await updateNotifyGroup({
    id: activeGroup.value.id,
    groupCode: activeGroup.value.groupCode,
    groupName: activeGroup.value.groupName,
    description: activeGroup.value.description || '',
    silentStartTime: hasStart ? policyForm.silentStartTime : null,
    silentEndTime: hasEnd ? policyForm.silentEndTime : null,
    rateLimitCount: hasCount ? policyForm.rateLimitCount : null,
    rateLimitWindow: hasWindow ? policyForm.rateLimitWindow : null,
    status: policyForm.status
  })
  ElMessage.success('已保存静默与限流策略')
  const row = list.value.find(item => item.id === activeGroup.value.id)
  if (row) {
    row.silentStartTime = hasStart ? policyForm.silentStartTime : null
    row.silentEndTime = hasEnd ? policyForm.silentEndTime : null
    row.rateLimitCount = hasCount ? policyForm.rateLimitCount : null
    row.rateLimitWindow = hasWindow ? policyForm.rateLimitWindow : null
    row.status = policyForm.status
    activeGroup.value = row
  }
}

async function bindEvent() {
  if (!activeGroup.value) return
  if (!bindForm.eventCode) {
    ElMessage.error('请选择要绑定的事件')
    return
  }
  await saveGroupEvent({
    groupId: activeGroup.value.id,
    eventCode: bindForm.eventCode,
    status: 0
  })
  ElMessage.success('事件已绑定')
  bindForm.eventCode = ''
  await loadDetail()
}

async function unbindEvent(row) {
  try {
    await ElMessageBox.confirm(`确定解绑事件「${row.eventCode}」吗？解绑后本组不再接收该事件的通知。`, '解绑事件', {
      type: 'warning',
      confirmButtonText: '解绑',
      cancelButtonText: '取消'
    })
    await deleteGroupEvents([row.id])
    ElMessage.success('事件已解绑')
    await loadDetail()
  } catch {
    // 取消或请求失败
  }
}

/** 初始化：加载列表、下拉数据与渠道账号强制绑定规则 */
onMounted(() => {
  getList()
  loadMeta()
  loadAccountRequiredChannels().then(channels => {
    accountRequiredChannels.value = channels
  })
})
</script>

<style lang="scss" scoped>
@use "@/assets/styles/message-center.scss" as *;
</style>
