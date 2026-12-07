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
          v-hasPermi="['system:user:save']"
        >新增
        </el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="success"
          plain
          :icon="Edit"
          size="small"
          :disabled="single"
          @click="handleUpdate"
          v-hasPermi="['system:user:update']"
        >修改
        </el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          :icon="Delete"
          size="small"
          :disabled="multiple"
          @click="handleDelete"
          v-hasPermi="['system:user:delete']"
        >删除
        </el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList" :columns="columns"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="userList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center"/>
      <el-table-column label="序号" type="index" width="50" v-if="columns[0].visible"/>
      <el-table-column label="登录账号" align="center" prop="username" v-if="columns[1].visible"/>
      <el-table-column label="用户名称" align="center" prop="nickName" v-if="columns[7].visible"/>
      <el-table-column label="用户角色" align="center" prop="groupRoleName" v-if="columns[5].visible">
      </el-table-column>
      <el-table-column label="手机号" align="center" prop="mobile" v-if="columns[2].visible"/>
      <el-table-column label="邮箱" align="center" prop="email" v-if="columns[3].visible"/>
<!--      <el-table-column label="账号类型" align="center" prop="accountType" v-if="columns[8].visible">-->
<!--        <template v-slot="scope">-->
<!--          <dict-tag :options="dict.type.sys_user_account_type" :value="scope.row.accountType"/>-->
<!--        </template>-->
<!--      </el-table-column>-->
      <el-table-column label="状态" align="center" prop="status" v-if="columns[4].visible">
        <template #default="{ row }">
          <el-switch
            v-model="row.status"
            :active-value=0
            :inactive-value=1
            @change="handleStatusChange(row)"
          ></el-switch>
        </template>
      </el-table-column>

      <el-table-column label="创建时间" align="center" prop="createTime" v-if="columns[6].visible" width="160">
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
            :icon="Edit"
            @click="handleUpdate(row)"
            v-hasPermi="['system:user:update']"
          >修改
          </el-button>
          <el-button
            size="small"
            type="primary"
            link
            :icon="Delete"
            @click="handleDelete(row)"
            v-hasPermi="['system:user:delete']"
          >删除
          </el-button>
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

    <!-- 添加或修改【请填写功能名称】对话框 -->
    <el-dialog :title="title" v-model="open" width="600px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="登录账号" prop="username">
          <el-input v-model="form.username" placeholder="登录帐号"></el-input>
        </el-form-item>
        <el-form-item label="用户名称" prop="nickName">
          <el-input v-model="form.nickName" placeholder="用户名称"></el-input>
        </el-form-item>
        <el-form-item label="密码" prop="password" :class="{ 'is-required': !form.id }">
          <el-input v-model="form.password" type="password" placeholder="密码"></el-input>
        </el-form-item>
        <el-form-item label="确认密码" prop="confirmPassword" :class="{ 'is-required': !form.id }">
          <el-input v-model="form.confirmPassword" type="password" placeholder="确认密码" @input="changeInput"></el-input>
        </el-form-item>
        <el-form-item label="邮箱" prop="email">
          <el-input v-model="form.email" placeholder="邮箱"></el-input>
        </el-form-item>
        <el-form-item label="手机号" prop="mobile">
          <el-input v-model="form.mobile" placeholder="手机号"></el-input>
        </el-form-item>
        <el-form-item label="用户角色" prop="roleIds">
          <el-select v-model="form.roleIds" multiple placeholder="请选择用户角色" clearable>
            <el-option
              v-for="item in roleList"
              :key="item.id"
              :label="item.roleName+'('+item.roleCode+')'"
              :value="item.id">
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
  </div>
</template>

<script setup>
import { computed, getCurrentInstance, ref, useTemplateRef } from 'vue'
import { listUser, getUser, delUser, addUser, updateUser, changeUserStatus } from '@/api/system/user'
import { getRoleList as getRoleOptions } from '@/api/system/role'
import modal from '@/plugins/modal'
import { parseTime } from '@/utils/ruoyi'
import { Plus, Edit, Delete } from '@element-plus/icons-vue'

defineOptions({ name: 'User' })

const instance = getCurrentInstance()
const formRef = useTemplateRef('form')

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
// 【请填写功能名称】表格数据
const userList = ref([])
// 弹出层标题
const title = ref('')
// 是否显示弹出层
const open = ref(false)
const roleList = ref([])
// 查询参数
const queryParams = ref({
  pageNum: 1,
  pageSize: 10,
  username: null
})
// 列信息
const columns = [
  { key: 0, label: `序号`, visible: true },
  { key: 1, label: `登录账号`, visible: true },
  { key: 7, label: `用户名称`, visible: true },
  { key: 2, label: `手机号`, visible: true },
  { key: 3, label: `邮箱`, visible: true },
  { key: 4, label: `状态`, visible: true },
  { key: 5, label: `用户权限`, visible: true },
  { key: 6, label: `创建时间`, visible: true }
]
// 表单参数
const form = ref({
})

const validatePassword = (rule, value, callback) => {
  if (!form.value.id && !/\S/.test(value)) {
    callback(new Error('密码不能为空'))
  } else {
    callback()
  }
}

const validateConfirmPassword = (rule, value, callback) => {
  if (!form.value.id && !/\S/.test(value)) {
    callback(new Error('确认密码不能为空'))
  } else if (form.value.password !== value) {
    callback(new Error('确认密码与密码输入不一致'))
  } else {
    callback()
  }
}

// 表单校验
const rules = {
  nickName: [
    { required: true, message: '用户名称不能为空', trigger: 'blur' }
  ],
  username: [
    { required: true, message: '登录账号不能为空', trigger: 'blur' }
  ],
  roleIds: [
    { required: true, message: '请选择用户角色', trigger: 'blur' }
  ],
  password: [
    { validator: validatePassword, trigger: 'blur' }
  ],
  confirmPassword: [
    { validator: validateConfirmPassword, trigger: 'blur' }
  ],
  email: [{
    required: true,
    type: 'email',
    message: '请输入正确的邮箱地址',
    trigger: ['blur', 'change']
  }
  ],
  mobile: [{
    required: true,
    pattern: /^1[3|4|5|6|7|8|9][0-9]\d{8}$/,
    message: '请输入正确的手机号码',
    trigger: 'blur'
  }
  ]
}

// 查询字段配置
const queryFields = computed(() => [
  { prop: 'username', label: '用户名' },
  { prop: 'mobile', label: '手机号' }
])

function handleStatusChange(row) {
  let text = row.status === '0' ? '启用' : '停用'
  modal.confirm('确认要' + text + '【' + row.username + '】用户吗？').then(function() {
    return changeUserStatus(row.id, row.status)
  }).then(() => {
    modal.msgSuccess('账户' + text + '成功')
  }).catch(function() {
    row.status = row.status === 0 ? 1 : 0
  })
}

function changeInput() {
  instance.proxy.$forceUpdate()
}

function getRoleList() {
  getRoleOptions().then(response => {
    roleList.value = response.data
  })
}

/** 查询列表 */
function getList() {
  loading.value = true
  listUser(queryParams.value).then(response => {
    userList.value = response.data
    total.value = response.total
    loading.value = false
  })
}

// 取消按钮
function cancel() {
  open.value = false
  reset()
}

// 表单重置
function reset() {
  form.value = {
    id: null,
    username: null,
    password: null,
    nickName: null,
    confirmPassword: null,
    email: null,
    mobile: null,
    status: null,
    createTime: null,
    delTag: null,
    permission: null,
    sex: null,
    avatar: null,
    roleIds: []
  }
  formRef.value?.resetFields()
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

/** 重置按钮操作 */
function resetQuery() {
  handleQuery()
}

// 多选框选中数据
function handleSelectionChange(selection) {
  ids.value = selection.map(item => item.id)
  single.value = selection.length !== 1
  multiple.value = !selection.length
}

/** 新增按钮操作 */
function handleAdd() {
  reset()
  getRoleList()
  open.value = true
  title.value = '添加用户'
}

/** 修改按钮操作 */
function handleUpdate(row) {
  reset()
  getRoleList()
  const id = row.id || ids.value[0]
  getUser(id).then(response => {
    form.value = response.data
    open.value = true
    title.value = '修改用户'
  })
}

/** 提交按钮 */
function submitForm() {
  formRef.value.validate(valid => {
    if (valid) {
      if (form.value.id != null) {
        updateUser(form.value).then(response => {
          modal.msgSuccess('修改成功')
          open.value = false
          getList()
        })
      } else {
        addUser(form.value).then(response => {
          modal.msgSuccess('新增成功')
          open.value = false
          getList()
        })
      }
    }
  })
}

/** 删除按钮操作 */
function handleDelete(row) {
  const userIds = [row.id]
  modal.confirm('是否确认删除数据吗？').then(function() {
    return delUser(userIds)
  }).then(() => {
    getList()
    modal.msgSuccess('删除成功')
  }).catch(() => {
  })
}

getList()
</script>
