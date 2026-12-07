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
          v-hasPermi="['message:email:save']"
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
          v-hasPermi="['message:email:update']"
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
          v-hasPermi="['message:email:delete']"
        >删除</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="proxyList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="序号" type="index" align="center" width="50" />
      <el-table-column label="配置描述" align="center" prop="description" />
      <el-table-column label="邮箱账号" align="center" prop="emailUserName" />
      <el-table-column label="邮箱密码" align="center" prop="emailUserPassword" />
      <el-table-column label="smtp地址" align="center" prop="emailSmtp"/>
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
            @click="openSendEmailDrawer(row)"
            v-hasPermi="['message:email:test-send']"
          >测试</el-button>
          <el-button
            size="small"
            type="primary"
            link
            :icon="Edit"
            @click="handleUpdate(row)"
            v-hasPermi="['message:email:update']"
          >修改</el-button>
          <el-button
            size="small"
            type="primary"
            link
            :icon="Delete"
            @click="handleDelete(row)"
            v-hasPermi="['message:email:delete']"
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
    <el-dialog :title="title" v-model="open" width="500px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="95px">
        <el-form-item label="配置描述" prop="description">
          <el-input v-model="form.description" placeholder="请输入配置描述" />
        </el-form-item>
        <el-form-item label="邮箱账号" prop="emailUserName">
          <el-input v-model="form.emailUserName" placeholder="请输入应用ID" />
        </el-form-item>
        <el-form-item label="邮箱密码" prop="emailUserPassword">
          <el-input v-model="form.emailUserPassword" placeholder="请输入应用秘钥"/>
        </el-form-item>
        <el-form-item label="smtp地址" prop="emailSmtp">
          <el-input v-model="form.emailSmtp" placeholder="请输入smtp地址" />
        </el-form-item>

      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitForm">确 定</el-button>
          <el-button @click="cancel">取 消</el-button>
        </div>
      </template>
    </el-dialog>

    <!--    测试发送-->
    <el-drawer
      title="邮箱账户发信测试"
      v-model="drawer"
      :direction="direction">
      <el-form :model="emailForm" :rules="emailFormRule" ref="emailForm"
               @keyup.enter="sendEmail()" label-width="120px" style="width: 85%">
        <el-form-item label="消息编码" prop="messageCode">
          <el-input v-model="emailForm.messageCode" placeholder="消息编码"></el-input>
        </el-form-item>
        <el-form-item label="发送标题" prop="title">
          <el-input v-model="emailForm.title" placeholder="发送标题"></el-input>
        </el-form-item>
        <el-form-item label="发送内容" prop="content">
          <el-input type="textarea" :rows="5" v-model="emailForm.content" placeholder="发送内容"></el-input>
        </el-form-item>
        <el-form-item label="发送用户" prop="emailToUser">
          <el-input v-model="emailForm.emailToUser" placeholder="发送用户"></el-input>
        </el-form-item>
      </el-form>

      <div style="position: absolute;bottom: 0;width: 100%;height: 100px;clear:both;">
        <el-divider></el-divider>
        <div style="float: right;padding-right:20px">
          <el-button type="primary" :loading= 'sendEmailLoading' @click="sendEmail()">测试</el-button>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, ref, useTemplateRef } from 'vue'
import { getMessageEmailConfigPage,
  getMessageEmailConfigById, addMessageEmailConfig,
  updateMessageEmailConfig, delMessageEmailConfig, sendEmail as sendEmailApi } from '@/api/message/email'
import modal from '@/plugins/modal'
import { parseTime } from '@/utils/ruoyi'
import { Plus, Edit, Delete, Flag } from '@element-plus/icons-vue'

defineOptions({ name: 'Email' })

const formRef = useTemplateRef('form')
const emailFormRef = useTemplateRef('emailForm')

const sendEmailLoading = ref(false)
const drawer = ref(false)
const direction = ref('rtl')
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
// 查询参数
const queryParams = ref({
  pageNum: 1,
  pageSize: 10,
  emailUserName: undefined,
  description: undefined
})
const emailForm = ref({
  emailToUser: '',
  title: '',
  content: '',
  messageConfigId: '',
  messageCode: 'SYSTEM_TEST_NOTIFY'
})
// 表单参数
const form = ref({})
// 表单校验
const rules = {
  emailSmtp: [
    {required: true, message: 'smtp地址不能为空', trigger: 'blur'}
  ],
  emailUserName: [
    {required: true, message: '邮箱账号不能为空', trigger: 'blur'}
  ],
  emailUserPassword: [
    {required: true, message: '邮箱密码不能为空', trigger: 'blur'}
  ],
  description: [
    {required: true, message: '配置描述不能为空', trigger: 'blur'}
  ]
}
const emailFormRule = {
  title: [
    {required: true, message: '发送标题不能为空', trigger: 'blur'}
  ],
  content: [
    {required: true, message: '发送内容不能为空', trigger: 'blur'}
  ],
  emailToUser: [
    {required: true, message: '发送用户不能为空', trigger: 'blur'}
  ],
  messageCode: [
    {required: true, message: '消息编码不能为空', trigger: 'blur'}
  ]
}
// 查询字段配置
const queryFields = computed(() => [
  { prop: 'emailUserName', label: '邮箱账号', placeholder: '请输入邮箱账号' },
  { prop: 'description', label: '配置描述', placeholder: '请输入配置描述' }
])

function sendEmail() {
  emailFormRef.value.validate(valid => {
    if (valid) {
      sendEmailLoading.value = true
      sendEmailApi(emailForm.value).then(res => {
        modal.msgSuccess('执行成功，请看收信');
      }).finally(() => {
        // 最后一定会执行的代码
        sendEmailLoading.value = false;
      });
    }
  });
}

function openSendEmailDrawer(row) {
  emailFormRef.value?.resetFields();
  emailForm.value.messageCode = 'SYSTEM_TEST_NOTIFY'
  drawer.value = true
  sendEmailLoading.value = false
  emailForm.value.messageConfigId = row.id
}

/** 查询客户端管理列表 */
function getList() {
  loading.value = true;
  getMessageEmailConfigPage(queryParams.value).then(response => {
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
    emailUserName: undefined,
    emailUserPassword: undefined,
    emailSmtp: undefined,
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
  getMessageEmailConfigById(id).then(response => {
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
        updateMessageEmailConfig(form.value).then(response => {
          modal.msgSuccess('修改成功');
          open.value = false;
          getList();
        });
      } else {
        addMessageEmailConfig(form.value).then(response => {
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
  modal.confirm('是否确认删除邮箱配置数据？').then(() => {
    return delMessageEmailConfig(deleteIds);
  }).then(() => {
    getList();
    modal.msgSuccess('删除成功');
  }).catch(() => {});
}

getList();
</script>
