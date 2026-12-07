<template>
  <div class="app-container">
    <query-form
      v-model="queryParams"
      v-model:show-search="showSearch"
      :fields="queryFields"
      :loading="loading"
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
          v-hasPermi="['system:role:save']"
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
          v-hasPermi="['system:role:update']"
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
          v-hasPermi="['system:role:delete']"
        >删除
        </el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="roleList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center"/>
      <el-table-column label="角色编码" prop="roleCode"/>
      <el-table-column label="角色名称" prop="roleName"/>
      <el-table-column label="数据范围" prop="dataScope">
        <template #default="{ row }">
          <dict-tag :options="dict.type.sys_data_scope" :value="row.dataScope"/>
        </template>
      </el-table-column>
      <el-table-column label="显示顺序" prop="roleSort"/>
      <el-table-column label="状态" align="center">
        <template #default="{ row }">
          <el-switch
            v-model="row.status"
            :active-value=0
            :inactive-value=1
            @change="handleStatusChange(row)"
          ></el-switch>
        </template>
      </el-table-column>
      <el-table-column label="备注" prop="remark" :show-overflow-tooltip="true"/>
      <el-table-column label="创建时间" align="center" prop="createTime" width="180">
        <template #default="{ row }">
          <span>{{ parseTime(row.createTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="250px">
        <template #default="{ row }">
          <el-button
            size="small"
            type="primary"
            link
            :icon="CirclePlus"
            @click="authorizeRole(row)"
            v-if="row.roleCode !== 'admin'"
            v-hasPermi="['system:role:authorize']"
          >授权
          </el-button>
          <el-popover
            placement="left"
            :width="320"
            trigger="click">
            <el-table :data="userData">
              <el-table-column width="100" property="username" label="账号"></el-table-column>
              <el-table-column width="170" property="nickName" label="用户名称"></el-table-column>
            </el-table>
            <template #reference>
              <el-button style="margin-left: 6px" v-hasPermi="['system:role:user']" size="small"
                         type="primary"
                         link :icon="User" @click="getUser(row)">已分配用户</el-button>
            </template>
          </el-popover>
          <el-button
            style="margin-left: 6px"
            size="small"
            type="primary"
            link
            :icon="Edit"
            @click="handleUpdate(row)"
            v-hasPermi="['system:role:update']"
            v-if="row.roleCode !== 'admin'"
          >修改
          </el-button>
          <el-button
            size="small"
            type="primary"
            link
            :icon="Delete"
            @click="handleDelete(row)"
            v-hasPermi="['system:role:delete']"
            v-if="row.roleCode !== 'admin'"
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

    <!-- 添加或修改角色配置对话框 -->
    <el-dialog :title="title" v-model="open" width="500px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="100px">
        <el-form-item prop="roleCode">
          <template #label>
            <span class="role-code-label">
              <el-tooltip content="用于接口和按钮权限控制字符！" placement="top">
                <el-icon><QuestionFilled /></el-icon>
              </el-tooltip>
              角色编码
            </span>
          </template>
          <el-input v-model="form.roleCode" placeholder="请输入角色编码"/>
        </el-form-item>
        <el-form-item label="角色名称" prop="roleName">
          <el-input v-model="form.roleName" placeholder="请输入角色名称"/>
        </el-form-item>
        <el-form-item label="角色顺序" prop="roleSort">
          <el-input-number v-model="form.roleSort" controls-position="right" :min="0"/>
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio
              v-for="dict in dict.type.sys_normal_disable"
              :key="dict.value"
              :value="dict.value"
            >{{ dict.label }}
            </el-radio>
          </el-radio-group>
        </el-form-item>
        <!--        <el-form-item label="菜单权限">-->
        <!--          <el-checkbox v-model="menuExpand" @change="handleCheckedTreeExpand($event, 'menu')">展开/折叠</el-checkbox>-->
        <!--          <el-checkbox v-model="menuNodeAll" @change="handleCheckedTreeNodeAll($event, 'menu')">全选/全不选</el-checkbox>-->
        <!--          <el-tree-->
        <!--            class="tree-border"-->
        <!--            :data="menuOptions"-->
        <!--            show-checkbox-->
        <!--            ref="menu"-->
        <!--            node-key="id"-->
        <!--            empty-text="加载中，请稍候"-->
        <!--            :props="defaultProps"-->
        <!--          ></el-tree>-->
        <!--        </el-form-item>-->
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" placeholder="请输入内容"></el-input>
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitForm">确 定</el-button>
          <el-button @click="cancel">取 消</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 添加或修改角色配置对话框 -->
    <el-dialog title="角色授权" v-model="authorizeRoleTag" width="800px" append-to-body>
      <el-tabs class="auth-tabs" tab-position="left" v-model="activeName" @tab-click="handleMenuOrDataPermissionClick">
        <el-tab-pane label="菜单权限" name="menuPermissionTab">
          <el-form ref="menuPermissionForm" :model="menuPermissionForm">
            <el-form-item>
              <el-checkbox v-model="menuExpand" @change="handleCheckedTreeExpand($event, 'menu')">展开/折叠
              </el-checkbox>
              <el-checkbox v-model="menuNodeAll" @change="handleCheckedTreeNodeAll($event, 'menu')">全选/全不选
              </el-checkbox>
              <el-checkbox v-model="menuCheckStrictly" @change="handleCheckedTreeConnect($event, 'menu')">父子联动
              </el-checkbox>
              <el-tree
                class="tree-border"
                :data="menuOptions"
                show-checkbox
                :check-strictly="!menuCheckStrictly"
                ref="menu"
                node-key="id"
                empty-text="加载中，请稍候"
                :props="defaultProps"
              ></el-tree>
            </el-form-item>
          </el-form>
        </el-tab-pane>
        <el-tab-pane label="数据权限" name="dataPermissionTab">
          <el-form ref="dataPermissionForm" :model="dataPermissionForm">
            <el-form-item>
              <el-radio-group  v-model="dataPermissionForm.dataScope">
                <el-radio
                  v-for="dict in dict.type.sys_data_scope"
                  :key="dict.value"
                  :value="dict.value"
                >{{ dict.label }}
                </el-radio>
              </el-radio-group>
            </el-form-item>
          </el-form>
        </el-tab-pane>
      </el-tabs>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="saveMenuOrDataPermission">确 定</el-button>
          <el-button @click="cancelAuthorizeRoleTag">取 消</el-button>
        </div>
      </template>
    </el-dialog>


  </div>
</template>

<script setup>
import { computed, nextTick, ref, useTemplateRef } from 'vue'
import { listRole, getRole, delRole, addRole, updateRole, changeRoleStatus, changeDataScope, authorizationMenu, getUserByRoleId } from '@/api/system/role'
import { roleMenuTreeselect } from '@/api/system/menu'
import useDict from '@/utils/dict/useDict'
import modal from '@/plugins/modal'
import { parseTime, addDateRange } from '@/utils/ruoyi'
import { Plus, Edit, Delete, CirclePlus, User, QuestionFilled } from '@element-plus/icons-vue'

defineOptions({ name: 'Role' })

const dict = useDict('sys_normal_disable', 'sys_data_scope')
const formRef = useTemplateRef('form')
const menuRef = useTemplateRef('menu')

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
// 角色表格数据
const roleList = ref([])
// 弹出层标题
const title = ref('')
// 是否显示弹出层
const open = ref(false)
const authorizeRoleTag = ref(false)
const activeName = ref('menuPermissionTab')
const menuExpand = ref(false)
const menuNodeAll = ref(false)
const menuCheckStrictly = ref(true)
const deptExpand = ref(true)
const deptNodeAll = ref(false)
// 日期范围
const dateRange = ref([])
// 菜单列表
const menuOptions = ref([])
// 已分配用户数据
const userData = ref([])
// 查询参数
const queryParams = ref({
  pageNum: 1,
  pageSize: 10,
  roleName: undefined,
  roleCode: undefined,
  status: undefined
})
const dataPermissionForm = ref({
  id: undefined,
  dataScope: undefined
})
const menuPermissionForm = ref({
  menuIds: [],
  id: undefined
})
// 表单参数
const form = ref({})
const defaultProps = {
  children: 'children',
  label: 'label'
}
// 表单校验
const rules = {
  roleName: [
    { required: true, message: '角色名称不能为空', trigger: 'blur' }
  ],
  roleCode: [
    { required: true, message: '角色编码不能为空', trigger: 'blur' }
  ],
  roleSort: [
    { required: true, message: '角色顺序不能为空', trigger: 'blur' }
  ]
}

const queryFields = computed(() => [
  { prop: 'roleName', label: '角色名称', placeholder: '请输入角色名称', width: 200 },
  { prop: 'roleCode', label: '角色编码', placeholder: '请输入角色编码', width: 200 },
  { prop: 'status', label: '状态', type: 'select', placeholder: '角色状态', width: 200, options: dict.type.sys_normal_disable }
])

function getUser(row) {
  getUserByRoleId(row.id).then(response => {
    userData.value = response.data
  })
}

// 树权限（父子联动）
function handleCheckedTreeConnect(value, type) {
  if (type == 'menu') {
    menuCheckStrictly.value = value ? true : false
  }
}

function saveMenuOrDataPermission() {
  if (activeName.value === 'menuPermissionTab') {
    // 提交菜单权限
    submitMenuPermission()
  } else if (activeName.value === 'dataPermissionTab') {
    // 提交数据权限
    submitDataPermission()
  } else {
    modal.msgError('暂不支持此权限类型！')
  }
}

function submitMenuPermission() {
  menuPermissionForm.value.menuIds = getMenuAllCheckedKeys()
  authorizationMenu(menuPermissionForm.value).then(response => {
    modal.msgSuccess('授权菜单权限成功')
    authorizeRoleTag.value = false
    menuCheckStrictly.value = true
    getList()
  })
}

function submitDataPermission() {
  changeDataScope(dataPermissionForm.value).then(response => {
    modal.msgSuccess('授权数据权限成功')
    authorizeRoleTag.value = false
    menuCheckStrictly.value = true
    getList()
  })
}

function cancelAuthorizeRoleTag() {
  menuCheckStrictly.value = true
  authorizeRoleTag.value = false
  resetMenuPermissionForm()
  resetDataPermissionForm()
}

function handleMenuOrDataPermissionClick(tab, event) {

}

function authorizeRole(row) {
  const roleMenu = getRoleMenuTreeselect(row.id)
  getRole(row.id).then(response => {
    dataPermissionForm.value.dataScope = response.data.dataScope
    dataPermissionForm.value.id = response.data.id
    menuPermissionForm.value.id = response.data.id
    authorizeRoleTag.value = true
    nextTick(() => {
      roleMenu.then(res => {
        let checkedKeys = res.data.checkedKeys
        checkedKeys.forEach((v) => {
          nextTick(() => {
            menuRef.value.setChecked(v, true, false)
          })
        })
      })
    })
  })
}

/** 查询角色列表 */
function getList() {
  loading.value = true
  listRole(addDateRange(queryParams.value, dateRange.value)).then(response => {
    roleList.value = response.data
    total.value = response.total
    loading.value = false
  })
}

// 所有菜单节点数据
function getMenuAllCheckedKeys() {
  // 目前被选中的菜单节点
  let checkedKeys = menuRef.value.getCheckedKeys()
  // 半选中的菜单节点
  let halfCheckedKeys = menuRef.value.getHalfCheckedKeys()
  checkedKeys.unshift.apply(checkedKeys, halfCheckedKeys)
  return checkedKeys
}

/** 根据角色ID查询菜单树结构 */
function getRoleMenuTreeselect(roleId) {
  return roleMenuTreeselect(roleId).then(response => {
    menuOptions.value = response.data.menus
    return response
  })
}

function resetDataPermissionForm() {
  dataPermissionForm.value = {
    id: undefined,
    dataScope: undefined
  }
}

function resetMenuPermissionForm() {
  if (menuRef.value != undefined) {
    menuRef.value.setCheckedKeys([])
  }
  menuPermissionForm.value = {
    menuIds: [],
    id: undefined
  }
}

// 角色状态修改
function handleStatusChange(row) {
  let text = row.status === 0 ? '启用' : '停用'
  modal.confirm('确认要' + text + '【' + row.roleName + '】角色吗？').then(function () {
    return changeRoleStatus(row.id, row.status)
  }).then(() => {
    modal.msgSuccess(text + '成功')
  }).catch(function () {
    row.status = row.status === 0 ? 1 : 0
  })
}

// 取消按钮
function cancel() {
  open.value = false
  reset()
}

// 表单重置
function reset() {
  if (menuRef.value != undefined) {
    menuRef.value.setCheckedKeys([])
  }
  menuExpand.value = false
  menuNodeAll.value = false
  deptExpand.value = true
  deptNodeAll.value = false
  form.value = {
    id: undefined,
    roleName: undefined,
    roleCode: undefined,
    roleSort: 0,
    status: '0',
    menuIds: [],
    deptIds: [],
    menuCheckStrictly: true,
    deptCheckStrictly: true,
    remark: undefined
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
  dateRange.value = []
  handleQuery()
}

// 多选框选中数据
function handleSelectionChange(selection) {
  ids.value = selection.map(item => item.id)
  single.value = selection.length != 1
  multiple.value = !selection.length
}

// 树权限（展开/折叠）
function handleCheckedTreeExpand(value, type) {
  if (type == 'menu') {
    let treeList = menuOptions.value
    for (let i = 0; i < treeList.length; i++) {
      menuRef.value.store.nodesMap[treeList[i].id].expanded = value
    }
  }
}

// 树权限（全选/全不选）
function handleCheckedTreeNodeAll(value, type) {
  if (type == 'menu') {
    menuRef.value.setCheckedNodes(value ? menuOptions.value : [])
  }
}

/** 新增按钮操作 */
function handleAdd() {
  reset()
  open.value = true
  title.value = '添加角色'
}

/** 修改按钮操作 */
function handleUpdate(row) {
  reset()
  const roleId = row.id || ids.value
  // const roleMenu = this.getRoleMenuTreeselect(roleId);
  getRole(roleId).then(response => {
    if (response.data) {
      response.data.status = response.data.status.toString()
    }
    form.value = response.data
    open.value = true
    // this.$nextTick(() => {
    //   roleMenu.then(res => {
    //     let checkedKeys = res.checkedKeys
    //     checkedKeys.forEach((v) => {
    //         this.$nextTick(()=>{
    //             this.$refs.menu.setChecked(v, true ,false);
    //         })
    //     })
    //   });
    // });
    title.value = '修改角色'
  })
}

/** 提交按钮 */
function submitForm() {
  formRef.value.validate(valid => {
    if (valid) {
      if (form.value.id != undefined) {
        // this.form.menuIds = this.getMenuAllCheckedKeys();
        updateRole(form.value).then(response => {
          modal.msgSuccess('修改成功')
          open.value = false
          getList()
        })
      } else {
        // this.form.menuIds = this.getMenuAllCheckedKeys();
        addRole(form.value).then(response => {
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
  const roleIds = row.id ? [row.id] : ids.value
  modal.confirm('是否确认删除角色数据？').then(function () {
    return delRole(roleIds)
  }).then(() => {
    getList()
    modal.msgSuccess('删除成功')
  }).catch(() => {
  })
}

getList()
</script>

<style scoped>
.role-code-label {
  display: inline-flex;
  align-items: center;
}

.role-code-label .el-icon {
  margin-right: 3px;
}

.auth-tabs :deep(.el-form-item__content) {
  display: block;
}

.auth-tabs :deep(.tree-border) {
  width: 100%;
  max-height: 400px;
  overflow: auto;
}
</style>
