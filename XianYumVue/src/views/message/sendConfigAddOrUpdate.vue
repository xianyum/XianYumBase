<template>
  <div class="app-container">
    <el-card style="width:100%; margin-top:10px; clear:both;">
      <template #header>
        <div class="clearfix">
          <span>{{ sendConfigTitle }}</span>
          <el-button style="float: right;" :icon="DocumentChecked" size="small" type="primary" @click="saveOrUpdateSendConfig">
            {{ saveOrUpdateTitle }}
          </el-button>
        </div>
      </template>
      <div>
        <el-form :inline="true" :model="dataForm" :rules="dataFormRule" ref="dataForm" label-width="80px">
          <el-form-item label="消息类型" prop="messageCode" style="width: 30%">
            <el-select v-model="dataForm.messageCode" placeholder="请选择消息类型配置" filterable :disabled="dataForm.id" style="width: 100%">
              <el-option
                v-for="item in messageTypeList"
                :key="item.messageCode"
                :label="`${item.messageCode}---${item.description}`"
                :value="item.messageCode"
              >
              </el-option>
            </el-select>
          </el-form-item>
          <el-form-item label="消息标题" prop="messageTitle" style="width: 30%">
            <el-input v-model="dataForm.messageTitle" placeholder="消息标题" style="width: 100%"></el-input>
          </el-form-item>
          <el-form-item label="启用状态" prop="status">
            <el-switch
              v-model="dataForm.status"
              active-color="#13ce66"
              inactive-color="#ff4949"
              active-text="启用"
              inactive-text="禁用"
              :active-value=0
              :inactive-value=1
            >
            </el-switch>
          </el-form-item>
          <el-form-item label="限制时间" prop="time">
            <el-time-picker
              is-range
              v-model="dataForm.time"
              range-separator="至"
              start-placeholder="开始时间"
              end-placeholder="结束时间"
              placeholder="选择时间范围"
            >
            </el-time-picker>
          </el-form-item>
        </el-form>
      </div>
      <div>
        <el-divider>账户配置详情</el-divider>
        <el-form :inline="true" :model="messageRelationForm" ref="messageRelationForm"
                 @keyup.enter="getMessageRelationList"
        >
          <el-form-item prop="messageAccountType">
            <el-select v-model="messageRelationForm.messageAccountType" placeholder="请选择消息账户类型" filterable
                       clearable
                       style="width: 200px"
            >
              <el-option
                v-for="item in messageAccountTypeList"
                :key="item.code"
                :label="item.name"
                :value="item.code"
              >
              </el-option>
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :icon="Search" size="small"  @click="getMessageRelationList" >查询</el-button>
            <el-button type="success" :icon="Plus" size="small"  @click="addOrUpdateMR(undefined)" >新增</el-button>
          </el-form-item>
        </el-form>

        <el-table
          :data="dataList"
          border
          stripe
          v-loading="dataListLoading"
          style="width: 100%"
          @row-click="handleRowClick"
        >
          <el-table-column
            label="序号"
            type="index"
            align="center"
            width="50"
          >
          </el-table-column>
          <el-table-column
            prop="messageConfigDescription"
            header-align="center"
            align="center"
            label="账户配置描述"
          >
          </el-table-column>
          <el-table-column
            prop="messageAccountType"
            header-align="center"
            align="center"
            label="消息账户类型"
            :formatter="formatMessageAccountType"
          >
          </el-table-column>
          <el-table-column
            prop="toUser"
            header-align="center"
            align="center"
            label="发送用户"
          >
          </el-table-column>
          <el-table-column
            fixed="right"
            header-align="center"
            align="center"
            width="240"
            class-name="operation-col"
            label="操作"
          >
            <template #default="{ row }">
              <el-button :icon="View" type="primary" link size="small" @click="queryMessageConfig(row)">查看账户</el-button>
              <el-button :icon="Edit" type="primary" link size="small" @click="addOrUpdateMR(row.id)">修改</el-button>
              <el-button :icon="Delete" type="primary" link size="small" @click="deleteMessageRelation(row.id)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
        <pagination
          v-show="totalPage>0"
          :total="totalPage"
          v-model:page="pageIndex"
          v-model:limit="pageSize"
          @pagination="getMessageRelationList"
        />
      </div>
    </el-card>


    <el-dialog
      :title="messageConfigDialog"
      :close-on-click-modal="false"
      v-model="messageConfigVisible"
      width="40%"
      center
    >
      <div v-show="messageConfigDialogForm.messageAccountType === 'wechat'">
        <el-divider>微信配置详情</el-divider>
        <span>企业id: {{ messageConfigDialogForm.corpId }}</span>
        <el-divider></el-divider>
        <span>应用秘钥: {{ messageConfigDialogForm.corpSecret }}</span>
        <el-divider></el-divider>
        <span>应用id: {{ messageConfigDialogForm.agentId }}</span>
        <el-divider></el-divider>
        <span>配置描述: {{ messageConfigDialogForm.description }}</span>
      </div>
      <div v-show="messageConfigDialogForm.messageAccountType === 'email'">
        <el-divider>邮箱配置详情</el-divider>
        <span>smtp地址: {{ messageConfigDialogForm.emailSmtp }}</span>
        <el-divider></el-divider>
        <span>邮箱账号: {{ messageConfigDialogForm.emailUserName }}</span>
        <el-divider></el-divider>
        <span>邮箱密码: {{ messageConfigDialogForm.emailUserPassword }}</span>
        <el-divider></el-divider>
        <span>配置描述: {{ messageConfigDialogForm.description }}</span>
      </div>
      <div v-show="messageConfigDialogForm.messageAccountType.includes('webhook')">
        <el-divider>webhook配置详情</el-divider>
        <span>webHook地址: {{ messageConfigDialogForm.webHookUrl }}</span>
        <el-divider></el-divider>
        <span>秘钥: {{ messageConfigDialogForm.webHookSecret }}</span>
        <el-divider></el-divider>
        <span>消息类型: {{ messageConfigDialogForm.messageAccountType }}</span>
        <el-divider></el-divider>
        <span>配置描述: {{ messageConfigDialogForm.description }}</span>
      </div>
    </el-dialog>





    <!-- 添加或修改客户端管理对话框 -->
    <el-dialog
      :title="!messageRelationData.id ? '账户配置详情新增' : '账户配置详情修改'"
      v-model="open" width="500px" append-to-body>
      <el-form ref="messageRelationData" :model="messageRelationData" :rules="messageRelationDataRules" label-width="95px">
        <el-form-item label="账户类型" prop="messageAccountType" v-show="!messageRelationData.id">
          <el-select @change="messageAccountChange(messageRelationData.messageAccountType)" v-model="messageRelationData.messageAccountType" placeholder="请选择账户类型" filterable clearable>
            <el-option
              v-for="item in messageAccountTypeList"
              :key="item.code"
              :label="item.name"
              :value="item.code"
            >
            </el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="发送账户" prop="messageConfigId" v-show="!messageRelationData.id">
          <el-select v-model="messageRelationData.messageConfigId" placeholder="请选择发送账户" filterable clearable>
            <el-option
              v-for="item in messageConfigList"
              :key="item.id"
              :label="item.description"
              :value="item.id"
            >
            </el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="消息发送人" prop="toUser">
          <el-input  type="textarea" :rows="2" v-model="messageRelationData.toUser" placeholder="消息发送人"></el-input>
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitMessageRelationData">确 定</el-button>
          <el-button @click="cancel">取 消</el-button>
        </div>
      </template>
    </el-dialog>

  </div>
</template>

<script setup>
import { ref, useTemplateRef } from 'vue'
import { useRoute } from 'vue-router'
import { getMessageTypeList as getMessageTypeListApi } from '@/api/message/messageTypeConfig'
import {
  addMessageSendRelationConfig,
  deleteMessageRelationById,
  getMessageConfigByAccountType, getMessageRelationById,
  getMessageSendConfigById,
  getMessageSendRelationPage,
  saveOrUpdateSendConfig as saveOrUpdateSendConfigApi, updateMessageSendRelationConfig
} from '@/api/message/messageSendConfig'
import { Search, Plus, Edit, Delete, View, DocumentChecked } from '@element-plus/icons-vue'
import { getPublicSystemConstant } from '@/api/common/systemConstant'
import modal from '@/plugins/modal'

defineOptions({ name: 'sendConfigAddOrUpdate' })

const route = useRoute()
const dataFormRef = useTemplateRef('dataForm')
const messageRelationDataRef = useTemplateRef('messageRelationData')

const open = ref(false)
const messageRelationData = ref({})
const messageConfigDialogForm = ref({
  messageAccountType: ''
})
const messageConfigVisible = ref(false)
const pageIndex = ref(1)
const pageSize = ref(10)
const totalPage = ref(0)
const dataList = ref([])
const messageConfigDialog = ref('')
const dataListLoading = ref(false)
const messageAccountTypeList = ref([])
const messageTypeList = ref([])
const sendConfigTitle = ref('')
const saveOrUpdateTitle = ref('')
const messageRelationForm = ref({
  messageAccountType: '',
  messageSendId: '',
  messageConfigId: '',
  toUser: ''
})
const messageConfigList = ref([])
const dataForm = ref({
  id: '',
  status: 0,
  messageCode: '',
  messageTitle: '',
  time: [],
  limitSendStartTime: '',
  limitSendEndTime: ''
})
const messageRelationDataRules = {
  messageConfigId: [
    {required: true, message: '发送账户不能为空', trigger: 'blur'}
  ],
  messageAccountType: [
    {required: true, message: '账户类型不能为空', trigger: 'blur'}
  ]
}
const dataFormRule = {
  messageCode: [
    { required: true, message: '消息编码不能为空', trigger: 'change' }
  ],
  messageTitle: [
    { required: true, message: '消息标题不能为空', trigger: 'change' }
  ],
  status: [
    { required: true, message: '启用状态不能为空', trigger: 'blur' }
  ]
}

function messageAccountChange(messageAccountType) {
  let requestForm = {
    'messageAccountType': messageAccountType
  }
  getMessageConfigByAccountType(requestForm).then(res => {
    messageConfigList.value = res.data
  });
}

function submitMessageRelationData() {
  messageRelationDataRef.value.validate(valid => {
    if (valid) {
      if (messageRelationData.value.id != null) {
        updateMessageSendRelationConfig(messageRelationData.value).then(response => {
          modal.msgSuccess('修改成功');
          open.value = false;
          getMessageRelationList();
        });
      } else {
        addMessageSendRelationConfig(messageRelationData.value).then(response => {
          modal.msgSuccess('新增成功');
          open.value = false;
          getMessageRelationList();
        });
      }
    }
  });
}

// 取消按钮
function cancel() {
  open.value = false;
  resetMessageRelation();
}

// 表单重置
function resetMessageRelation() {
  messageRelationData.value = {
    id: undefined,
    messageAccountType: undefined,
    messageConfigId: undefined,
    toUser: undefined,
    messageSendId: undefined
  };
  messageRelationDataRef.value?.resetFields();
}

function addOrUpdateMR(id) {
  let messageSendId = dataForm.value.id
  if (!messageSendId) {
    modal.msgError('需要先配置消息发送配置')
    return
  }
  resetMessageRelation()
  if(id){
    getMessageRelationById(id).then(res => {
      messageRelationData.value = res.data
    });
  }
  messageRelationData.value.messageSendId = messageSendId
  open.value = true
}

function saveOrUpdateSendConfig() {
  if (dataForm.value.time) {
    dataForm.value.limitSendStartTime = dataForm.value.time[0]
    dataForm.value.limitSendEndTime = dataForm.value.time[1]
  } else {
    dataForm.value.limitSendStartTime = null
    dataForm.value.limitSendEndTime = null
  }
  dataFormRef.value.validate(valid => {
    if (valid) {
      saveOrUpdateSendConfigApi(dataForm.value).then(res => {
        dataForm.value = res.data
        if (res.data.limitSendStartTime || res.data.limitSendEndTime) {
          let bindTime = [new Date(res.data.limitSendStartTime), new Date(res.data.limitSendEndTime)]
          dataForm.value.time = bindTime
        } else {
          dataForm.value.time = null
        }
        modal.msgSuccess('操作成功')
      })
    }
  })
}

function formatMessageAccountType(row, column, cell) {
  if (!cell) {
    return ''
  }
  let name = cell
  messageAccountTypeList.value.filter(function(item) {
    if (item.code === cell) {
      name = item.name
    }
  })
  return name
}

function getMessageTypeList() {
  getMessageTypeListApi().then(response => {
    messageTypeList.value = response.data
  })
}

function getMessageAccountTypeList() {
  getPublicSystemConstant('message_account_type').then(res => {
    messageAccountTypeList.value = JSON.parse(res.data.constantValue)
  })
}

function getSendConfigDetail(id) {
  getMessageSendConfigById(id).then(res => {
    dataForm.value = res.data
    if (dataForm.value.limitSendStartTime || dataForm.value.limitSendEndTime) {
      let bindTime = [new Date(dataForm.value.limitSendStartTime), new Date(dataForm.value.limitSendEndTime)]
      dataForm.value.time = bindTime
    }
  })
}

function getMessageRelationList() {
  dataListLoading.value = true
  let requestForm = {
    'messageSendId': dataForm.value.id,
    'messageAccountType': messageRelationForm.value.messageAccountType,
    'pageNum': pageIndex.value,
    'pageSize': pageSize.value
  }
  getMessageSendRelationPage(requestForm).then(res => {
    dataList.value = res.data
    totalPage.value = res.data
    dataListLoading.value = false
  })
}

function queryMessageConfig(row) {
  let requestForm = {
    'messageConfigId': row.messageConfigId,
    'messageAccountType': row.messageAccountType
  }
  messageConfigDialog.value = row.messageConfigDescription
  getMessageConfigByAccountType(requestForm).then(res => {
    messageConfigDialogForm.value = res.data[0]
    messageConfigDialogForm.value.messageAccountType = row.messageAccountType
    messageConfigVisible.value = true
  })
}

/** 点击行打开账户配置详情（忽略按钮、勾选等操作元素） */
function handleRowClick(row, column, event) {
  if (event?.target?.closest?.('.el-button, .el-checkbox, .el-switch, .el-dropdown, .el-input, .el-select, a')) {
    return;
  }
  queryMessageConfig(row)
}

function deleteMessageRelation(id) {
  modal.confirm('是否确认删除账户配置关系数据？').then(() => {
    return deleteMessageRelationById(id)
  }).then(() => {
    getMessageRelationList()
    modal.msgSuccess('删除成功')
  }).catch(() => {
  })
}

getMessageTypeList()
getMessageAccountTypeList()
dataForm.value.id = route.query.id
if (dataForm.value.id) {
  sendConfigTitle.value = '发送配置更新'
  saveOrUpdateTitle.value = '更新数据'
  getSendConfigDetail(dataForm.value.id)
  getMessageRelationList()
} else {
  sendConfigTitle.value = '发送配置保存'
  saveOrUpdateTitle.value = '保存数据'
}
</script>

<style scoped>
:deep(.operation-col .cell) {
  white-space: nowrap;
}
</style>
