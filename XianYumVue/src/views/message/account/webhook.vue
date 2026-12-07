<template>
  <div class="app-container">
    <query-form
      v-model="queryParams"
      v-model:show-search="showSearch"
      :fields="queryFields"
      :loading="loading"
      label-width="68px"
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
          v-hasPermi="['message:webhook:save']"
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
          v-hasPermi="['message:webhook:update']"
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
          v-hasPermi="['message:webhook:delete']"
        >删除</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="proxyList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="序号" type="index" align="center" width="50" />
      <el-table-column label="配置描述" align="center" prop="description" />
      <el-table-column label="账户类型" align="center" prop="messageAccountType" :formatter="formatMessageAccountType"/>
      <el-table-column label="WebHook地址" align="center" prop="webHookUrl" :show-overflow-tooltip="true"/>
      <el-table-column label="秘钥" align="center" prop="webHookSecret" :show-overflow-tooltip="true"/>
      <el-table-column label="创建日期" align="center" prop="createTime" width="180">
        <template #default="{ row }">
          <span>{{ parseTime(row.createTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
        <template #default="{ row }">
          <el-button
            size="small"
            type="primary"
            link
            :icon="Flag"
            @click="openSendWebhookDrawer(row)"
            v-hasPermi="['message:webhook:test-send']"
          >测试</el-button>
          <el-button
            size="small"
            type="primary"
            link
            :icon="Edit"
            @click="handleUpdate(row)"
            v-hasPermi="['message:webhook:update']"
          >修改</el-button>
          <el-button
            size="small"
            type="primary"
            link
            :icon="Delete"
            @click="handleDelete(row)"
            v-hasPermi="['message:webhook:delete']"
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

    <!-- 添加或修改客户端管理对话框 -->
    <el-dialog :title="title" v-model="open" width="700px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="115px">
        <el-form-item label="配置描述" prop="description">
          <el-input v-model="form.description" placeholder="请输入配置描述" />
        </el-form-item>
        <el-form-item label="WebHook地址" prop="webHookUrl">
          <el-input v-model="form.webHookUrl" placeholder="请输入webHook地址" />
        </el-form-item>
        <el-form-item label="秘钥" prop="webHookSecret">
          <el-input v-model="form.webHookSecret" placeholder="请输入秘钥" />
        </el-form-item>
        <el-form-item label="账户类型" prop="messageAccountType">
          <el-select v-model="form.messageAccountType" placeholder="请选择账户类型" filterable clearable>
            <el-option
              v-for="item in messageAccountTypeList"
              :key="item.code"
              :label="item.name"
              :value="item.code"
            >
            </el-option>
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitForm">确 定</el-button>
          <el-button @click="cancel">取 消</el-button>
        </div>
      </template>
    </el-dialog>

<!--    webhook账户发信测试-->
    <el-drawer
      title="webhook账户发信测试"
      v-model="drawer"
      :direction="direction">
      <el-form :model="webhookForm" :rules="webhookFormRule" ref="webhookForm"
               @keyup.enter="sendWebhook()" label-width="120px" style="width: 85%">
        <el-form-item label="消息编码" prop="messageCode">
          <el-input v-model="webhookForm.messageCode" placeholder="消息编码"></el-input>
        </el-form-item>
        <el-form-item label="发送标题" prop="title">
          <el-input v-model="webhookForm.title" placeholder="发送标题"></el-input>
        </el-form-item>
        <el-form-item label="发送内容" prop="content">
          <el-input type="textarea" :rows="5" v-model="webhookForm.content" placeholder="发送内容"></el-input>
        </el-form-item>
      </el-form>

      <div style="position: absolute;bottom: 0;width: 100%;height: 100px;clear:both;">
        <el-divider></el-divider>
        <div style="float: right;padding-right:20px">
          <el-button type="primary" :loading= 'sendWebhookLoading' @click="sendWebhook()">测试</el-button>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, ref, useTemplateRef } from 'vue'
import { getMessageConfigWebhookPage,
  getMessageConfigWebhookById, addMessageConfigWebhook,
  updateMessageConfigWebhook, delMessageConfigWebhook, sendWebhook as sendWebhookApi } from '@/api/message/webhook'
import { getPublicSystemConstant } from '@/api/common/systemConstant'
import modal from '@/plugins/modal'
import { parseTime } from '@/utils/ruoyi'
import { Plus, Edit, Delete, Flag } from '@element-plus/icons-vue'

defineOptions({ name: 'Wechat' })

const formRef = useTemplateRef('form')
const webhookFormRef = useTemplateRef('webhookForm')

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
// 客户端管理表格数据
const proxyList = ref([])
// 弹出层标题
const title = ref('')
// 是否显示弹出层
const open = ref(false)
const drawer = ref(false)
const sendWebhookLoading = ref(false)
const direction = ref('rtl')
const webhookForm = ref({
  title: '',
  content: '',
  messageCode: 'SYSTEM_TEST_NOTIFY'
})
// 查询参数
const queryParams = ref({
  pageNum: 1,
  pageSize: 10,
  messageAccountType: undefined,
  description: undefined
})
// 账户类型
const messageAccountTypeList = ref([])
// 表单参数
const form = ref({})
// 表单校验
const rules = {
  webHookUrl: [
    {required: true, message: 'webHook地址不能为空', trigger: 'blur'}
  ],
  webHookSecret: [
    {required: true, message: '秘钥不能为空', trigger: 'blur'}
  ],
  messageAccountType: [
    {required: true, message: '账户类型不能为空', trigger: 'blur'}
  ],
  description: [
    {required: true, message: '配置描述不能为空', trigger: 'blur'}
  ]
}
const webhookFormRule = {
  title: [
    {required: true, message: '发送标题不能为空', trigger: 'blur'}
  ],
  content: [
    {required: true, message: '发送内容不能为空', trigger: 'blur'}
  ],
  messageCode: [
    {required: true, message: '消息编码不能为空', trigger: 'blur'}
  ]
}
// 查询字段配置
const queryFields = computed(() => [
  { prop: 'description', label: '配置描述', placeholder: '请输入配置描述' },
  {
    prop: 'messageAccountType',
    label: '账户类型',
    type: 'select',
    placeholder: '请选择账户类型',
    options: messageAccountTypeList.value,
    labelKey: 'name',
    valueKey: 'code',
    attrs: { filterable: true }
  }
])

function sendWebhook() {
  webhookFormRef.value.validate(valid => {
    if (valid) {
      sendWebhookLoading.value = true
      sendWebhookApi(webhookForm.value).then(res => {
        modal.msgSuccess('执行成功，请看收信');
      }).finally(() => {
        // 最后一定会执行的代码
        sendWebhookLoading.value = false;
      });
    }
  });
}

function openSendWebhookDrawer(row) {
  webhookFormRef.value?.resetFields();
  webhookForm.value.messageCode = 'SYSTEM_TEST_NOTIFY'
  drawer.value = true
  sendWebhookLoading.value = false
  webhookForm.value.messageConfigId = row.id
  webhookForm.value.messageAccountType = row.messageAccountType
}

function getMessageAccountTypeList() {
  getPublicSystemConstant('message_account_type').then(res => {
    let dataList = JSON.parse(res.data.constantValue)
    messageAccountTypeList.value = dataList.filter(item => item.type === 'webhook');
  });
}

/** 查询客户端管理列表 */
function getList() {
  loading.value = true;
  getMessageConfigWebhookPage(queryParams.value).then(response => {
    proxyList.value = response.data;
    total.value = response.total;
    loading.value = false;
  });
}

// 取消按钮
function cancel() {
  open.value = false;
  reset();
}

// 表单重置
function reset() {
  form.value = {
    id: undefined,
    corpId: undefined,
    corpSecret: undefined,
    agentId: undefined,
    description: undefined
  };
  formRef.value?.resetFields();
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.value.pageNum = 1;
  getList();
}

/** 重置按钮操作 */
function resetQuery() {
  handleQuery();
}

// 多选框选中数据
function handleSelectionChange(selection) {
  ids.value = selection.map(item => item.id)
  single.value = selection.length!==1
  multiple.value = !selection.length
}

/** 新增按钮操作 */
function handleAdd() {
  reset();
  open.value = true;
  title.value = '添加消息类型配置';
}

/** 修改按钮操作 */
function handleUpdate(row) {
  reset();
  const id = row.id || ids.value
  getMessageConfigWebhookById(id).then(response => {
    form.value = response.data;
    open.value = true;
    title.value = '修改消息类型配置';
  });
}

/** 提交按钮 */
function submitForm() {
  formRef.value.validate(valid => {
    if (valid) {
      if (form.value.id != null) {
        updateMessageConfigWebhook(form.value).then(response => {
          modal.msgSuccess('修改成功');
          open.value = false;
          getList();
        });
      } else {
        addMessageConfigWebhook(form.value).then(response => {
          modal.msgSuccess('新增成功');
          open.value = false;
          getList();
        });
      }
    }
  });
}

/** 删除按钮操作 */
function handleDelete(row) {
  const deleteIds = row.id ? [row.id] : ids.value;
  modal.confirm('是否确认删除Webhook配置数据？').then(() => {
    return delMessageConfigWebhook(deleteIds);
  }).then(() => {
    getList();
    modal.msgSuccess('删除成功');
  }).catch(() => {});
}

function formatMessageAccountType(row, column, cell) {
  if (!cell) {
    return ''
  }
  let name = cell;
  messageAccountTypeList.value.filter(function (item) {
    if (item.code === cell) {
      name = item.name
    }
  })
  return name
}

getMessageAccountTypeList()
getList();
</script>
