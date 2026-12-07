<template>
  <div class="app-container">
    <query-form
      v-model="queryParams"
      v-model:show-search="showSearch"
      :fields="queryFields"
      :loading="loading"
      label-width="100px"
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
          v-hasPermi="['system:config:save']"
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
          v-hasPermi="['system:config:update']"
        >修改</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          :icon="Refresh"
          size="small"
          @click="handleRefreshCache"
          v-hasPermi="['system:config:cache']"
        >刷新缓存</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="configList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="序号" type="index" align="center" width="50" />
      <el-table-column label="系统常量键" align="center" prop="constantKey" :show-overflow-tooltip="true"/>
      <el-table-column label="系统常量值" align="center" prop="constantValue" :show-overflow-tooltip="true" />
      <el-table-column label="系统常量描述" align="center" prop="constantDescribe" :show-overflow-tooltip="true" />
      <el-table-column label="可见性" align="center" prop="constantVisible">
        <template #default="{ row }">
          <dict-tag :options="dict.type.sys_constant_visable" :value="row.constantVisible"/>
        </template>
      </el-table-column>
      <el-table-column label="创建时间" align="center" prop="createTime" width="180">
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
            :icon="Search"
            @click="getValueByKey(row.constantKey)"
            v-hasPermi="['system:config:cache']"
          >查看缓存</el-button>
          <el-button
            size="small"
            type="primary"
            link
            :icon="Edit"
            @click="handleUpdate(row)"
            v-hasPermi="['system:config:update']"
          >修改</el-button>
          <el-button
            size="small"
            type="primary"
            link
            :icon="Delete"
            @click="handleDelete(row)"
            v-hasPermi="['system:config:save']"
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

    <!-- 添加或修改参数配置对话框 -->
    <el-dialog :title="title" v-model="open" width="800px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="120px">
        <el-form-item label="系统常量键" prop="constantKey">
          <el-input v-model="form.constantKey" placeholder="请输入系统常量键" />
        </el-form-item>
        <el-form-item label="系统常量值" prop="constantValue">
          <el-input type="textarea" :rows="4" v-model="form.constantValue" placeholder="请输入系统常量值" />
        </el-form-item>
        <el-form-item label="可见性" prop="constantVisible">
          <el-radio-group v-model="form.constantVisible">
            <el-radio
              v-for="dict in dict.type.sys_constant_visable"
              :key="dict.value"
              :value="dict.value"
            >{{dict.label}}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="系统常量描述" prop="constantDescribe">
          <el-input v-model="form.constantDescribe" placeholder="请输入系统常量描述" />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitForm">确 定</el-button>
          <el-button @click="cancel">取 消</el-button>
        </div>
      </template>
    </el-dialog>



    <!-- redis缓存数据查看 -->
    <el-dialog
      title="缓存数据"
      :close-on-click-modal="false"
      :before-close="cancelRedisForm"
      width="700px"
      v-model="redisVisible"
      append-to-body
      class="cache-detail-dialog">
      <div class="cache-detail">
        <section class="cache-detail__section">
          <h4 class="cache-detail__title">缓存内容</h4>
          <div class="cache-detail__code">
            <json-viewer
              :value="redisData"
              :expand-depth="5"
              copyable
              boxed
              sort />
          </div>
        </section>
      </div>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="cancelRedisForm" plain>取消</el-button>
          <el-button type="primary" plain @click="dataFormRedisByKey(redisData.constantKey)">删除缓存</el-button>
        </span>
      </template>
    </el-dialog>

  </div>
</template>

<script setup>
import { computed, ref, useTemplateRef } from 'vue'
import {
  listConfig,
  getConfig,
  delConfig,
  addConfig,
  updateConfig,
  refreshCache,
  getConfigByCache,
  deleteConfigByCache
} from '@/api/system/config'
import { JsonViewer } from 'vue3-json-viewer'
import 'vue3-json-viewer/dist/vue3-json-viewer.css'
import useDict from '@/utils/dict/useDict'
import modal from '@/plugins/modal'
import { parseTime, addDateRange } from '@/utils/ruoyi'
import { Search, Refresh, Plus, Edit, Delete } from '@element-plus/icons-vue'

defineOptions({ name: 'Config' })

const dict = useDict('sys_constant_visable')
const formRef = useTemplateRef('form')

const redisData = ref({})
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
const redisVisible = ref(false)
// 总条数
const total = ref(0)
// 参数表格数据
const configList = ref([])
// 弹出层标题
const title = ref('')
// 是否显示弹出层
const open = ref(false)
// 日期范围
const dateRange = ref([])
// 查询参数
const queryParams = ref({
  pageNum: 1,
  pageSize: 10,
  constantKey: undefined,
  constantDescribe: undefined
})
// 表单参数
const form = ref({
  constantVisible: '0'
})
// 表单校验
const rules = {
  configName: [
    { required: true, message: '参数名称不能为空', trigger: 'blur' }
  ],
  configKey: [
    { required: true, message: '参数键名不能为空', trigger: 'blur' }
  ],
  configValue: [
    { required: true, message: '参数键值不能为空', trigger: 'blur' }
  ]
}

const queryFields = computed(() => [
  { prop: 'constantKey', label: '系统常量键', placeholder: '请输入系统常量键', width: 200 },
  { prop: 'constantDescribe', label: '系统常量描述', placeholder: '请输入系统常量描述', width: 200 }
])

function dataFormRedisByKey(key) {
  deleteConfigByCache({ 'key': key }).then(res => {
    modal.msgSuccess('删除缓存成功')
    cancelRedisForm()
  })
}

function getValueByKey(key) {
  getConfigByCache({ 'key': key }).then(res => {
    if (!res.data) {
      modal.msgWarning('暂时没有缓存数据')
    } else {
      showRedisData(res.data)
    }
  })
}

function cancelRedisForm() {
  redisData.value = {}
  redisVisible.value = false
}

function showRedisData(data) {
  redisVisible.value = true
  redisData.value = data
}

/** 查询参数列表 */
function getList() {
  loading.value = true
  listConfig(addDateRange(queryParams.value, dateRange.value)).then(response => {
    configList.value = response.data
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
    id: undefined,
    constantKey: undefined,
    constantValue: undefined,
    constantDescribe: undefined,
    constantVisible: '0'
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

/** 新增按钮操作 */
function handleAdd() {
  reset()
  open.value = true
  title.value = '添加系统常量'
}

// 多选框选中数据
function handleSelectionChange(selection) {
  ids.value = selection.map(item => item.id)
  single.value = selection.length != 1
  multiple.value = !selection.length
}

/** 修改按钮操作 */
function handleUpdate(row) {
  reset()
  const configId = row.id || ids.value
  getConfig(configId).then(response => {
    form.value = response.data
    form.value.constantVisible = form.value.constantVisible.toString()
    open.value = true
    title.value = '修改系统常量'
  })
}

/** 提交按钮 */
function submitForm() {
  formRef.value.validate(valid => {
    if (valid) {
      if (form.value.id != undefined) {
        updateConfig(form.value).then(response => {
          modal.msgSuccess('修改成功')
          open.value = false
          getList()
        })
      } else {
        addConfig(form.value).then(response => {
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
  const configIds = row.constantKey
  modal.confirm('是否确认删除系统常量键为"' + row.constantKey + '"的数据项？').then(function() {
    return delConfig(configIds)
  }).then(() => {
    getList()
    modal.msgSuccess('删除成功')
  }).catch(() => {})
}

/** 刷新缓存按钮操作 */
function handleRefreshCache() {
  refreshCache().then(() => {
    modal.msgSuccess('刷新成功')
  })
}

getList()
</script>

<style scoped>
.cache-detail-dialog :deep(.el-dialog__body) {
  padding: 4px 24px 8px;
  max-height: 66vh;
  overflow-y: auto;
}

.cache-detail__section {
  padding: 14px 0;
}

.cache-detail__title {
  position: relative;
  margin: 0 0 10px;
  padding-left: 9px;
  font-size: 13px;
  font-weight: 600;
  line-height: 18px;
  color: #1f2329;
}

.cache-detail__title::before {
  content: "";
  position: absolute;
  top: 2px;
  bottom: 2px;
  left: 0;
  width: 3px;
  border-radius: 2px;
  background: #409eff;
}

.cache-detail__code {
  max-height: 52vh;
  overflow: auto;
  border: 1px solid #eef0f3;
  border-radius: 6px;
}

.cache-detail__code :deep(.jv-container.boxed),
.cache-detail__code :deep(.jv-container.boxed:hover) {
  border: none;
  background: #fff;
  box-shadow: none;
}

.cache-detail__code :deep(.jv-code) {
  padding: 10px 12px;
  font-size: 12.5px;
}
</style>
