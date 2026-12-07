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
        >新增</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="info"
          plain
          :icon="Sort"
          size="small"
          @click="toggleExpandAll"
        >展开/折叠</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table
      v-if="refreshTable"
      v-loading="loading"
      :data="menuList"
      row-key="menuId"
      :default-expand-all="isExpandAll"
      :tree-props="{children: 'children', hasChildren: 'hasChildren'}"
    >
      <el-table-column prop="menuName" label="菜单名称" :show-overflow-tooltip="true" width="180"></el-table-column>
      <el-table-column prop="icon" label="图标" align="center" >
        <template #default="{ row }">
          <template v-if="row.platformType !== '1'">
            <svg-icon :icon-class="row.icon" />
          </template>
          <template v-else>
            <svg-icon icon-class="uniapp" />
          </template>
        </template>
      </el-table-column>
      <el-table-column prop="platformType" label="平台类型">
        <template #default="{ row }">
          <dict-tag :options="dict.type.platform_type" :value="row.platformType"/>
        </template>
      </el-table-column>
      <el-table-column prop="menuType" label="菜单类型">
        <template #default="{ row }">
          <div v-if="row.menuType === 'M'" size="small" type="danger">目录</div>
          <div v-else-if="row.menuType === 'C'" size="small">菜单</div>
          <div v-else-if="row.menuType === 'F'" size="small">按钮</div>
        </template>
      </el-table-column>
      <el-table-column prop="orderNum" label="排序" width="60"></el-table-column>
      <el-table-column prop="perms" label="权限标识" :show-overflow-tooltip="true"></el-table-column>
      <el-table-column prop="component" label="组件路径" :show-overflow-tooltip="true"></el-table-column>
      <el-table-column prop="status" label="状态">
        <template #default="{ row }">
          <dict-tag :options="dict.type.sys_normal_disable" :value="row.status"/>
        </template>
      </el-table-column>
      <el-table-column label="创建时间" align="center" prop="createTime">
        <template #default="{ row }">
          <span>{{ parseTime(row.createTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" width="260" class-name="small-padding fixed-width">
        <template #default="{ row }">
          <el-button
            size="small"
            type="primary"
            link
            :icon="Edit"
            @click="handleUpdate(row)"
            v-hasPermi="['system:role:update']"
          >修改</el-button>
          <el-button
            size="small"
            type="primary"
            link
            :icon="Plus"
            @click="handleAdd(row)"
            v-hasPermi="['system:role:save']"
          >新增</el-button>
          <el-button
            size="small"
            type="primary"
            link
            :icon="DocumentCopy"
            @click="handleCopy(row)"
            v-hasPermi="['system:role:save']"
          >复制</el-button>
          <el-button
            size="small"
            type="primary"
            link
            :icon="Delete"
            @click="handleDelete(row)"
            v-hasPermi="['system:role:delete']"
          >删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 添加或修改菜单对话框 -->
    <el-dialog :title="title" v-model="open" width="680px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="100px">
        <el-row>
          <el-col :span="24">
            <el-form-item label="上级菜单" prop="parentId">
              <el-tree-select
                v-model="form.parentId"
                :data="menuOptions"
                :props="{ value: 'menuId', label: 'menuName', children: 'children' }"
                check-strictly
                :render-after-expand="false"
                placeholder="选择上级菜单"
              />
            </el-form-item>
          </el-col>

          <el-col :span="12">
            <el-form-item label="菜单类型" prop="menuType">
              <el-radio-group v-model="form.menuType">
                <el-radio value="M">目录</el-radio>
                <el-radio value="C">菜单</el-radio>
                <el-radio value="F">按钮</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>

          <el-col :span="12">
            <el-form-item label="平台类型" prop="platformType">
              <el-select
                v-model="form.platformType"
                placeholder="请选择平台类型"
                collapse-tags
              >
                <el-option
                  v-for="dict in dict.type.platform_type"
                  :key="dict.value"
                  :label="dict.label"
                  :value="dict.value"
                />
              </el-select>
            </el-form-item>
          </el-col>

          <el-col :span="24" v-if="form.menuType != 'F'">
            <el-form-item label="菜单图标" prop="icon">
              <el-popover
                placement="bottom-start"
                width="460"
                trigger="click"
                @show="iconSelectRef?.reset()"
              >
                <IconSelect ref="iconSelect" @selected="selected" :active-icon="form.icon" />
                <template #reference>
                  <el-input v-model="form.icon" placeholder="点击选择图标">
                    <template #prefix>
                      <svg-icon
                        v-if="form.icon"
                        :icon-class="form.icon"
                        style="width: 25px;"
                      />
                      <el-icon v-else><Search /></el-icon>
                    </template>
                  </el-input>
                </template>
              </el-popover>
            </el-form-item>
          </el-col>

          <el-col :span="12">
            <el-form-item label="菜单名称" prop="menuName">
              <el-input v-model="form.menuName" placeholder="请输入菜单名称" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="显示排序" prop="orderNum">
              <el-input-number v-model="form.orderNum" controls-position="right" :min="0" />
            </el-form-item>
          </el-col>

          <el-col :span="12" v-if="form.menuType != 'F'">
            <el-form-item prop="isFrame">
          <template #label>
            <el-tooltip content="选择是外链则路由地址需要以`http(s)://`开头" placement="top">
            <el-icon><QuestionFilled /></el-icon>
            </el-tooltip>
            是否外链
          </template>
              <el-radio-group v-model="form.isFrame">
                <el-radio value="0">是</el-radio>
                <el-radio value="1">否</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12" v-if="form.menuType != 'F'">
            <el-form-item prop="path">
          <template #label>
            <el-tooltip content="访问的路由地址，如：`user`，如外网地址需内链访问则以`http(s)://`开头" placement="top">
            <el-icon><QuestionFilled /></el-icon>
            </el-tooltip>
            路由地址
          </template>
              <el-input v-model="form.path" placeholder="请输入路由地址" />
            </el-form-item>
          </el-col>

          <el-col :span="12" v-if="form.menuType == 'C'">
            <el-form-item prop="component">
          <template #label>
            <el-tooltip content="访问的组件路径，如：`system/user/index`，默认在`views`目录下" placement="top">
            <el-icon><QuestionFilled /></el-icon>
            </el-tooltip>
            组件路径
          </template>
              <el-input v-model="form.component" placeholder="请输入组件路径" />
            </el-form-item>
          </el-col>
          <el-col :span="12" v-if="form.menuType != 'M'">
            <el-form-item prop="perms">
              <el-input v-model="form.perms" placeholder="请输入权限标识" maxlength="100" />
              <template #label>
            <el-tooltip content="控制器中定义的权限字符" placement="top">
            <el-icon><QuestionFilled /></el-icon>
            </el-tooltip>
            权限字符
          </template>
            </el-form-item>
          </el-col>

          <el-col :span="12" v-if="form.menuType == 'C'">
            <el-form-item prop="query">
              <el-input v-model="form.query" placeholder="请输入路由参数" maxlength="255" />
              <template #label>
            <el-tooltip content='访问路由的默认传递参数，如：`{"id": 1, "name": "ry"}`' placement="top">
            <el-icon><QuestionFilled /></el-icon>
            </el-tooltip>
            路由参数
          </template>
            </el-form-item>
          </el-col>
          <el-col :span="12" v-if="form.menuType == 'C'">
            <el-form-item prop="isCache">
          <template #label>
            <el-tooltip content="选择是则会被`keep-alive`缓存，需要匹配组件的`name`和地址保持一致" placement="top">
            <el-icon><QuestionFilled /></el-icon>
            </el-tooltip>
            是否缓存
          </template>
              <el-radio-group v-model="form.isCache">
                <el-radio value="0">缓存</el-radio>
                <el-radio value="1">不缓存</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>

          <el-col :span="12" v-if="form.menuType != 'F'">
            <el-form-item prop="visible">
          <template #label>
            <el-tooltip content="选择隐藏则路由将不会出现在侧边栏，但仍然可以访问" placement="top">
            <el-icon><QuestionFilled /></el-icon>
            </el-tooltip>
            显示状态
          </template>
              <el-radio-group v-model="form.visible">
                <el-radio
                  v-for="dict in dict.type.sys_show_hide"
                  :key="dict.value"
                  :value="dict.value"
                >{{dict.label}}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item prop="status">
          <template #label>
            <el-tooltip content="选择停用则路由将不会出现在侧边栏，也不能被访问" placement="top">
            <el-icon><QuestionFilled /></el-icon>
            </el-tooltip>
            菜单状态
          </template>
              <el-radio-group v-model="form.status">
                <el-radio
                  v-for="dict in dict.type.sys_normal_disable"
                  :key="dict.value"
                  :value="dict.value"
                >{{dict.label}}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>

          <el-col :span="12" v-if="form.platformType === '1' && form.menuType === 'C'">
            <el-form-item label="图标背景色" prop="bgColor">
              <el-color-picker
                v-model="form.iconBgColor"
                format="hex"
                placeholder="选择APP图标背景色"
              ></el-color-picker>
            </el-form-item>
          </el-col>
        </el-row>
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
import { computed, nextTick, ref, useTemplateRef } from 'vue'
import { listMenu, getMenu, delMenu, addMenu, updateMenu } from '@/api/system/menu'
import IconSelect from '@/components/IconSelect'
import useDict from '@/utils/dict/useDict'
import modal from '@/plugins/modal'
import { parseTime, handleTree } from '@/utils/ruoyi'
import { Search, Plus, Edit, Delete, Sort, DocumentCopy, QuestionFilled } from '@element-plus/icons-vue'

defineOptions({ name: 'Menu' })

const dict = useDict('sys_show_hide', 'sys_normal_disable', 'platform_type')
const formRef = useTemplateRef('form')
const iconSelectRef = useTemplateRef('iconSelect')

// 遮罩层
const loading = ref(true)
// 显示搜索条件
const showSearch = ref(true)
// 菜单表格树数据
const menuList = ref([])
// 菜单树选项
const menuOptions = ref([])
// 弹出层标题
const title = ref('')
// 是否显示弹出层
const open = ref(false)
// 是否展开，默认全部折叠
const isExpandAll = ref(false)
// 重新渲染表格状态
const refreshTable = ref(true)
// 查询参数
const queryParams = ref({
  menuName: undefined,
  visible: undefined
})
// 表单参数
const form = ref({
})
// 表单校验
const rules = {
  menuName: [
    { required: true, message: '菜单名称不能为空', trigger: 'blur' }
  ],
  orderNum: [
    { required: true, message: '菜单顺序不能为空', trigger: 'blur' }
  ],
  path: [
    { required: true, message: '路由地址不能为空', trigger: 'blur' }
  ],
  platformType: [
    { required: true, message: '平台类型不能为空', trigger: 'change' }
  ]
}

const queryFields = computed(() => [
  { prop: 'menuName', label: '菜单名称', placeholder: '请输入菜单名称' },
  { prop: 'status', label: '状态', type: 'select', placeholder: '菜单状态', width: 200, options: dict.type.sys_normal_disable }
])

// 选择图标
function selected(name) {
  form.value.icon = name
}

/** 查询菜单列表 */
function getList() {
  loading.value = true
  listMenu(queryParams.value).then(response => {
    menuList.value = handleTree(response.data, 'menuId')
    loading.value = false
  })
}

/** 查询菜单下拉树结构 */
function getTreeSelect() {
  form.value.pageSize = 5000
  listMenu(form.value).then(response => {
    menuOptions.value = []
    const menu = { menuId: 0, menuName: '主类目', children: [] }
    menu.children = handleTree(response.data, 'menuId')
    menuOptions.value.push(menu)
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
    menuId: undefined,
    parentId: 0,
    menuName: undefined,
    icon: undefined,
    menuType: 'M',
    orderNum: undefined,
    isFrame: '1',
    isCache: '0',
    visible: '0',
    status: '0',
    platformType: '0',
    iconBgColor: ''
  }
  formRef.value?.resetFields()
}

/** 搜索按钮操作 */
function handleQuery() {
  getList()
}

/** 重置按钮操作 */
function resetQuery() {
  handleQuery()
}

/** 新增按钮操作 */
function handleAdd(row) {
  reset()
  getTreeSelect()
  if (row != null && row.menuId) {
    form.value.parentId = row.menuId
  } else {
    form.value.parentId = 0
  }
  open.value = true
  title.value = '添加菜单'
}

/** 展开/折叠操作 */
function toggleExpandAll() {
  refreshTable.value = false
  isExpandAll.value = !isExpandAll.value
  nextTick(() => {
    refreshTable.value = true
  })
}

/** 修改按钮操作 */
function handleUpdate(row) {
  reset()
  getTreeSelect()
  getMenu(row.menuId).then(response => {
    form.value = response.data
    open.value = true
    title.value = '修改菜单'
  })
}

/** 复制按钮操作 */
function handleCopy(row) {
  reset()
  getTreeSelect()
  getMenu(row.menuId).then(response => {
    const data = response.data || {}
    delete data.children
    delete data.createBy
    delete data.createTime
    delete data.updateBy
    delete data.updateTime
    form.value = {
      ...form.value,
      ...data,
      menuId: undefined,
      menuName: data.menuName + '_副本'
    }
    open.value = true
    title.value = '复制菜单'
  })
}

/** 提交按钮 */
function submitForm() {
  formRef.value.validate(valid => {
    if (valid) {
      if (form.value.menuId != undefined) {
        updateMenu(form.value).then(response => {
          modal.msgSuccess('修改成功')
          open.value = false
          getList()
        })
      } else {
        addMenu(form.value).then(response => {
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
  modal.confirm('是否确认删除名称为"' + row.menuName + '"的数据项？').then(function() {
    return delMenu(row.menuId)
  }).then(() => {
    getList()
    modal.msgSuccess('删除成功')
  }).catch(() => {})
}

getList()
</script>
