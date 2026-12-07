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
    >
      <template #field-dateRange>
        <el-date-picker
          v-model="dateRange"
          style="width: 240px"
          value-format="YYYY-MM-DD HH:mm:ss"
          type="daterange"
          range-separator="-"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          :default-time="[new Date(2000, 0, 1, 0, 0, 0), new Date(2000, 0, 1, 23, 59, 59)]"
        />
      </template>
    </query-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          :icon="Delete"
          size="small"
          :disabled="multiple"
          @click="handleDelete"
          v-hasPermi="['message:monitor:delete']"
        >删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          :icon="Delete"
          size="small"
          @click="handleClean"
          v-hasPermi="['message:monitor:delete']"
        >清空</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="jobLogList" @selection-change="handleSelectionChange" @row-click="handleRowClick">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="序号" type="index" width="50" />
      <el-table-column label="MID" width="280" align="center" prop="id" />
      <el-table-column label="消息标题" align="center" prop="messageTitle" width="280" />
      <el-table-column label="消息内容" align="center" prop="messageContent" :show-overflow-tooltip="true" />
      <el-table-column label="消息类型"  align="center" prop="messageType" :formatter="formatMessageAccountType"/>
      <el-table-column label="推送结果" align="center" prop="messageResponse" :show-overflow-tooltip="true" />
      <el-table-column label="发送人" align="center" prop="toUser" :show-overflow-tooltip="true" />
      <el-table-column label="推送时间" align="center" prop="createTime" width="180">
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
            :icon="View"
            @click="handleView(row)"
          >查看推送</el-button>
          <el-button
            size="small"
            type="primary"
            link
            :icon="Delete"
            @click="handleDelete(row)"
            v-hasPermi="['message:monitor:delete']"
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

    <!-- 消息监控日志详细 -->
    <el-dialog title="推送详情" v-model="open" width="700px" append-to-body class="message-detail-dialog">
      <div class="msg-detail">
        <section class="msg-detail__section">
          <h4 class="msg-detail__title">推送内容</h4>
          <div class="msg-detail__code">
            <json-viewer
              :value="formDetails.messageContent"
              :expand-depth="6"
              copyable
              boxed
              sort />
          </div>
        </section>
        <section class="msg-detail__section">
          <h4 class="msg-detail__title">推送结果</h4>
          <div class="msg-detail__code">
            <json-viewer
              :value="formDetails.messageResponse"
              :expand-depth="6"
              copyable
              boxed
              sort />
          </div>
        </section>
      </div>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="open = false">关 闭</el-button>
        </div>
      </template>
    </el-dialog>

  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { getPageList , delMessageMonitor ,cleanMessageMonitor} from "@/api/message/monitor";
import { JsonViewer } from 'vue3-json-viewer';
import 'vue3-json-viewer/dist/vue3-json-viewer.css';
import { Delete, View } from '@element-plus/icons-vue'
import { getMessageTypeList as getMessageTypeListApi } from '@/api/message/messageTypeConfig'
import { getPublicSystemConstant } from '@/api/common/systemConstant'
import { addDateRange, parseTime } from '@/utils/ruoyi'
import modal from '@/plugins/modal'

defineOptions({ name: 'MessageMonitor' })

const messageTypeList = ref([])
const messageAccountTypeList = ref([])
// 遮罩层
const loading = ref(true)
// 选中数组
const ids = ref([])
// 非多个禁用
const multiple = ref(true)
// 显示搜索条件
const showSearch = ref(true)
// 总条数
const total = ref(0)
// 调度日志表格数据
const jobLogList = ref([])
// 是否显示弹出层
const open = ref(false)
// 日期范围
const dateRange = ref([])
const formDetails = ref({})
// 查询参数
const queryParams = ref({
  pageNum: 1,
  pageSize: 10,
  messageCode: undefined,
  messageType: undefined,
  id: undefined,
  messageTitle: undefined
})
// 查询字段配置
const queryFields = computed(() => [
  { prop: 'id', label: 'MID', placeholder: 'MID', width: 200 },
  {
    prop: 'messageType',
    label: '账户类型',
    type: 'select',
    placeholder: '请选择账户类型',
    options: messageAccountTypeList.value,
    labelKey: 'name',
    valueKey: 'code',
    attrs: { filterable: true }
  },
  {
    prop: 'messageCode',
    label: '消息类型',
    type: 'select',
    placeholder: '请选择消息类型',
    options: messageTypeList.value.map(item => ({
      label: `${item.messageCode}---${item.description}`,
      value: item.messageCode
    })),
    attrs: { filterable: true }
  },
  { prop: 'messageTitle', label: '消息标题', placeholder: '消息标题', width: 200 },
  { prop: 'dateRange', label: '操作时间' }
])

function getMessageTypeList() {
  getMessageTypeListApi().then(response => {
    messageTypeList.value = response.data
  });
}

function getMessageAccountTypeList() {
  getPublicSystemConstant('message_account_type').then(res => {
    messageAccountTypeList.value = JSON.parse(res.data.constantValue)
  });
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

/** 查询调度日志列表 */
function getList() {
  loading.value = true;
  getPageList(addDateRange(queryParams.value, dateRange.value)).then(response => {
      jobLogList.value = response.data;
      total.value = response.total;
      loading.value = false;
    }
  );
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.value.pageNum = 1;
  queryParams.value.jobId = undefined;
  getList();
}

/** 重置按钮操作 */
function resetQuery() {
  dateRange.value = [];
  queryParams.value.jobId = undefined
  handleQuery();
}

// 多选框选中数据
function handleSelectionChange(selection) {
  ids.value = selection.map(item => item.id);
  multiple.value = !selection.length;
}

/** 详细按钮操作 */
function handleView(row) {
  open.value = true;
  try {
    formDetails.value.messageContent = JSON.parse(row.messageContent);
  } catch {
    formDetails.value.messageContent = row.messageContent
  }
  try {
    formDetails.value.messageResponse = JSON.parse(row.messageResponse);
  } catch {
    formDetails.value.messageResponse = row.messageResponse
  }
}

/** 点击行打开推送详情（忽略按钮、勾选等操作元素） */
function handleRowClick(row, column, event) {
  if (event?.target?.closest?.('.el-button, .el-checkbox, .el-switch, .el-dropdown, .el-input, .el-select, a')) {
    return;
  }
  handleView(row);
}

/** 删除按钮操作 */
function handleDelete(row) {
  const jobLogIds = row.id ? [row.id] : ids.value;
  modal.confirm('是否确认删除消息监控数据？').then(() => {
    return delMessageMonitor(jobLogIds);
  }).then(() => {
    getList();
    modal.msgSuccess('删除成功');
  }).catch(() => {
  });
}

/** 清空按钮操作 */
function handleClean() {
  modal.confirm('是否确认清空所有消息监控数据项？').then(() => {
    return cleanMessageMonitor();
  }).then(() => {
    getList();
    modal.msgSuccess('清空成功');
  }).catch(() => {
  });
}

getMessageAccountTypeList()
getMessageTypeList()
getList();
</script>

<style scoped>
.message-detail-dialog :deep(.el-dialog__body) {
  padding: 4px 24px 8px;
  max-height: 66vh;
  overflow-y: auto;
}

.msg-detail__section {
  padding: 14px 0;
  border-bottom: 1px solid #f2f3f5;
}

.msg-detail__section:last-child {
  border-bottom: none;
}

.msg-detail__title {
  position: relative;
  margin: 0 0 10px;
  padding-left: 9px;
  font-size: 13px;
  font-weight: 600;
  line-height: 18px;
  color: #1f2329;
}

.msg-detail__title::before {
  content: "";
  position: absolute;
  top: 2px;
  bottom: 2px;
  left: 0;
  width: 3px;
  border-radius: 2px;
  background: #409eff;
}

.msg-detail__code {
  max-height: 36vh;
  overflow: auto;
  border: 1px solid #eef0f3;
  border-radius: 6px;
}

.msg-detail__code :deep(.jv-container.boxed),
.msg-detail__code :deep(.jv-container.boxed:hover) {
  border: none;
  background: #fff;
  box-shadow: none;
}

.msg-detail__code :deep(.jv-code) {
  padding: 10px 12px;
  font-size: 12.5px;
}
</style>
