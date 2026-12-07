<template>
  <div class="app-container">
    <query-form
      v-model="queryParams"
      v-model:show-search="showSearch"
      :fields="queryFields"
      :loading="loading"
      label-width="83px"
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
          v-hasPermi="['message:type-config:save']"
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
          v-hasPermi="['message:type-config:update']"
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
          v-hasPermi="['message:type-config:delete']"
        >删除</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="proxyList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="序号" type="index" align="center" width="50" />
      <el-table-column label="消息编码" align="center" prop="messageCode" width="400"/>
      <el-table-column label="类型描述" align="center" prop="description" />
      <el-table-column label="发送量" align="center" prop="sendCount" />
      <el-table-column label="echarts" align="center" prop="echartsTag" >
        <template #default="{ row }">
          <el-tag v-if="row.echartsTag === 0" size="small" type="warning">隐藏</el-tag>
          <el-tag  v-else type="success" size="small">显示</el-tag >
        </template>
      </el-table-column>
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
            :icon="Edit"
            @click="handleUpdate(row)"
            v-hasPermi="['message:type-config:update']"
          >修改</el-button>
          <el-button
            size="small"
            type="primary"
            link
            :icon="Delete"
            @click="handleDelete(row)"
            v-hasPermi="['message:type-config:delete']"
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
      <el-form ref="form" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="消息编码" prop="messageCode">
          <el-input v-model="form.messageCode" placeholder="请输入消息编码" :disabled="form.id"/>
        </el-form-item>
        <el-form-item label="类型描述" prop="description">
          <el-input v-model="form.description" placeholder="请输入类型描述" />
        </el-form-item>
        <el-form-item label="echarts状态" prop="echartsTag">
          <el-radio-group v-model="form.echartsTag">
            <el-radio :value=1>显示</el-radio>
            <el-radio :value=0>隐藏</el-radio>
          </el-radio-group>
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
import { computed, ref, useTemplateRef } from 'vue'
import { getMessageTypeConfigPage, getMessageTypeConfigById, addMessageTypeConfig, updateMessageTypeConfig, delMessageTypeConfig } from '@/api/message/messageTypeConfig'
import modal from '@/plugins/modal'
import { parseTime } from '@/utils/ruoyi'
import { Plus, Edit, Delete } from '@element-plus/icons-vue'

defineOptions({ name: 'Proxy' })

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
  messageCode: undefined,
  description: undefined
})
// 表单参数
const form = ref({})
// 表单校验
const rules = {
  messageCode: [
    {required: true, message: '消息编码名称不能为空', trigger: 'blur'}
  ],
  description: [
    {required: true, message: '类型描述名称不能为空', trigger: 'blur'}
  ],
  echartsTag: [
    {required: true, message: 'echarts状态不能为空', trigger: 'blur'}
  ]
}
const queryFields = computed(() => [
  { prop: 'messageCode', label: '消息编码', placeholder: '请输入消息编码' },
  { prop: 'description', label: '消息描述', placeholder: '请输入消息描述' }
])

/** 查询客户端管理列表 */
function getList() {
  loading.value = true;
  getMessageTypeConfigPage(queryParams.value).then(response => {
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
    messageCode: undefined,
    description: undefined,
    echartsTag: 1,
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
  getMessageTypeConfigById(id).then(response => {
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
        updateMessageTypeConfig(form.value).then(response => {
          modal.msgSuccess('修改成功');
          open.value = false;
          getList();
        });
      } else {
        addMessageTypeConfig(form.value).then(response => {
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
  modal.confirm('是否确认删除消息类型配置数据？').then(() => {
    return delMessageTypeConfig(deleteIds);
  }).then(() => {
    getList();
    modal.msgSuccess('删除成功');
  }).catch(() => {});
}

getList();
</script>
