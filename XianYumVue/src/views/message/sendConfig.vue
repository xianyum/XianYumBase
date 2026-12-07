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
          v-hasPermi="['message:send-config:save']"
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
          v-hasPermi="['message:send-config:update']"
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
          v-hasPermi="['message:send-config:delete']"
        >删除</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="proxyList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="序号" type="index" align="center" width="50" />
      <el-table-column label="消息标题" align="center" prop="messageTitle" />
      <el-table-column label="消息编码" align="center" prop="messageCode" width="400"/>
      <el-table-column label="消息类型描述" align="center" prop="messageTypeDescription" />
      <el-table-column label="状态" align="center" prop="status">
        <template #default="{ row }">
          <el-tag v-if="row.status === 1" size="small" type="danger">禁用</el-tag>
          <el-tag v-else type="success" size="small">启用</el-tag>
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
            v-hasPermi="['message:send-config:update']"
          >修改</el-button>
          <el-button
            size="small"
            type="primary"
            link
            :icon="Delete"
            @click="handleDelete(row)"
            v-hasPermi="['message:send-config:delete']"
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

  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getMessageEmailConfigPage, delMessageSendConfig } from '@/api/message/messageSendConfig'
import modal from '@/plugins/modal'
import { parseTime } from '@/utils/ruoyi'
import { Plus, Edit, Delete } from '@element-plus/icons-vue'

defineOptions({ name: 'Email' })

const router = useRouter()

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
// 查询参数
const queryParams = ref({
  pageNum: 1,
  pageSize: 10,
  messageCode: undefined,
  messageTitle: undefined
})
const queryFields = computed(() => [
  { prop: 'messageCode', label: '消息编码', placeholder: '请输入消息编码' },
  { prop: 'messageTitle', label: '消息标题', placeholder: '请输入消息标题' }
])

/** 查询客户端管理列表 */
function getList() {
  loading.value = true;
  getMessageEmailConfigPage(queryParams.value).then(response => {
    proxyList.value = response.data;
    total.value = response.total;
    loading.value = false;
  });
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
  router.push({ name: "SendConfigAddOrUpdate" });
}

/** 修改按钮操作 */
function handleUpdate(row) {
  const id = row.id || ids.value
  router.push({ name: "SendConfigAddOrUpdate", query: {'id': id} });
}

/** 删除按钮操作 */
function handleDelete(row) {
  const deleteIds = row.id ? [row.id] : ids.value;
  modal.confirm('是否确认删除发送配置数据？').then(() => {
    return delMessageSendConfig(deleteIds);
  }).then(() => {
    getList();
    modal.msgSuccess('删除成功');
  }).catch(() => {});
}

getList();
</script>
