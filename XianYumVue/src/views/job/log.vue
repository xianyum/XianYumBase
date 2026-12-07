<template>
  <div class="app-container">
    <query-form
      v-model="queryParams"
      v-model:show-search="showSearch"
      :fields="queryFields"
      :loading="loading"
      label-width="85px"
      @query="handleQuery"
      @reset="resetQuery"
    />

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          :icon="Delete"
          size="small"
          :disabled="multiple"
          @click="handleDelete"
          v-hasPermi="['job:log:delete']"
        >删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          :icon="Delete"
          size="small"
          @click="handleClean"
          v-hasPermi="['job:log:delete']"
        >清空</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="jobLogList" @selection-change="handleSelectionChange" @row-click="handleRowClick">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="日志编号" width="80" align="center" prop="id" />
      <el-table-column label="任务名称" align="center" prop="jobName" :show-overflow-tooltip="true" />
      <el-table-column label="JobHandler" align="center" prop="jobHandler" :show-overflow-tooltip="true" />
      <el-table-column label="执行状态" align="center" prop="status">
        <template #default="{ row }">
          <el-tag v-if="row.status == 1" size="small" type="danger">失败</el-tag>
          <el-tag v-else type="success" size="small">正常</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="执行耗时" align="center" prop="jobRunTime" width="180">
        <template #default="{ row }">
          <span>{{ formatDuration(row.jobRunTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="执行ip" align="center" prop="executeIp"/>
      <el-table-column label="开始时间" align="center" prop="startTime" width="180">
        <template #default="{ row }">
          <span>{{ parseTime(row.startTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="结束时间" align="center" prop="stopTime" width="180">
        <template #default="{ row }">
          <span>{{ parseTime(row.stopTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="异常信息  " align="center" prop="exceptionInfo" :show-overflow-tooltip="true" width="100"/>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
        <template #default="{ row }">
          <el-button
            size="small"
            type="primary"
            link
            :icon="View"
            @click="handleView(row)"
          >详情</el-button>
          <el-button
            size="small"
            type="primary"
            link
            :icon="Delete"
            @click="handleDelete(row)"
            v-hasPermi="['job:log:delete']"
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

    <!-- 调度日志详细 -->
    <el-dialog
      title="执行日志详情"
      v-model="open"
      width="1000px"
      top="6vh"
      append-to-body
      class="job-log-detail-dialog"
    >
      <div v-loading="detailLoading" class="job-log-detail">
        <el-descriptions :column="2" border class="basic-info">
          <el-descriptions-item label="任务名称">{{ form.jobName || '-' }}</el-descriptions-item>
          <el-descriptions-item label="任务Handler">{{ form.jobHandler || '-' }}</el-descriptions-item>
          <el-descriptions-item label="执行状态">
            <el-tag v-if="form.status == 1" size="small" type="danger">失败</el-tag>
            <el-tag v-else size="small" type="success">正常</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="执行IP">{{ form.executeIp || '-' }}</el-descriptions-item>
          <el-descriptions-item label="开始时间">{{ parseTime(form.startTime) || '-' }}</el-descriptions-item>
          <el-descriptions-item label="结束时间">{{ parseTime(form.stopTime) || '-' }}</el-descriptions-item>
          <el-descriptions-item label="执行耗时">{{ formatDuration(form.jobRunTime) }}</el-descriptions-item>
        </el-descriptions>

        <div v-if="form.exceptionInfo" class="exception-block">
          <div class="exception-header">
            <el-icon><WarningFilled /></el-icon>
            <span>异常信息</span>
          </div>
          <pre class="exception-content">{{ form.exceptionInfo }}</pre>
        </div>

        <div v-if="form.logMessage" class="log-block">
          <div class="log-header">
            <span><el-icon><Document /></el-icon> 执行日志</span>
            <el-button
              type="primary"
              link
              size="small"
              :icon="DocumentCopy"
              @click="handleCopyLog"
            >复制日志</el-button>
          </div>
          <pre class="log-content">{{ form.logMessage }}</pre>
        </div>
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
import { useRoute } from 'vue-router'
import { listJobLog, getJobLog, delJobLog, cleanJobLog } from "@/api/job/jobLog";
import modal from '@/plugins/modal'
import { parseTime } from '@/utils/ruoyi'
import { Delete, View, DocumentCopy, WarningFilled, Document } from "@element-plus/icons-vue";

defineOptions({ name: "JobLog" })

const route = useRoute()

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
// 详情加载状态
const detailLoading = ref(false)
// 日期范围
const dateRange = ref([])
// 表单参数
const form = ref({})
// 查询参数
const queryParams = ref({
  pageNum: 1,
  pageSize: 10,
  jobId: undefined,
  jobName: undefined,
  jobHandler: undefined,
  status: undefined
})
const logStatusList = [
  {
    'code': 0,
    'name': '正常'
  }, {
    'code': 1,
    'name': '失败'
  }
]

// 查询字段配置
const queryFields = computed(() => [
  { prop: 'jobName', label: '任务名称', placeholder: '请输入任务名称', width: 200 },
  { prop: 'jobHandler', label: 'JobHandler', placeholder: '请输入JobHandler', width: 200 },
  {
    prop: 'status',
    label: '执行状态',
    type: 'select',
    placeholder: '请选择执行状态',
    width: 200,
    options: logStatusList,
    labelKey: 'name',
    valueKey: 'code'
  }
])

/** 查询调度日志列表 */
function getList() {
  loading.value = true;
  listJobLog(queryParams.value).then(response => {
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
  queryParams.value.jobId = undefined;
  queryParams.value.jobName = undefined;
  queryParams.value.jobHandler = undefined;
  handleQuery();
}

// 多选框选中数据
function handleSelectionChange(selection) {
  ids.value = selection.map(item => item.id);
  multiple.value = !selection.length;
}

/** 详情按钮操作（含执行日志） */
function handleView(row) {
  open.value = true;
  detailLoading.value = true;
  // 先用列表数据兜底展示，详情接口返回后以详情数据为准
  form.value = Object.assign({}, row, { logMessage: null });
  getJobLog(row.id).then(response => {
    form.value = response.data || {};
    detailLoading.value = false;
  }).catch(() => {
    detailLoading.value = false;
  });
}

/** 点击行打开执行日志详情（忽略按钮、勾选等操作元素） */
function handleRowClick(row, column, event) {
  if (event?.target?.closest?.('.el-button, .el-checkbox, .el-switch, .el-dropdown, .el-input, .el-select, a')) {
    return;
  }
  handleView(row);
}

/** 执行耗时格式化：毫秒转可读文本 */
function formatDuration(value) {
  if (value === null || value === undefined || value === '') {
    return '-';
  }
  const ms = Number(value);
  if (isNaN(ms)) {
    return '-';
  }
  return ms < 1000 ? ms + ' ms' : (ms / 1000).toFixed(1) + ' s';
}

/** 复制执行日志 */
function handleCopyLog() {
  const text = form.value.logMessage || '';
  if (!text) {
    modal.msgWarning('暂无执行日志');
    return;
  }
  const success = () => modal.msgSuccess('日志已复制到剪贴板');
  if (navigator.clipboard && window.isSecureContext) {
    navigator.clipboard.writeText(text).then(success).catch(() => fallbackCopy(text, success));
  } else {
    fallbackCopy(text, success);
  }
}

/** 剪贴板降级方案 */
function fallbackCopy(text, success) {
  const textarea = document.createElement('textarea');
  textarea.value = text;
  textarea.style.position = 'fixed';
  textarea.style.top = '-9999px';
  textarea.style.opacity = '0';
  document.body.appendChild(textarea);
  textarea.select();
  try {
    document.execCommand('copy');
    success();
  } catch {
    modal.msgError('复制失败，请手动选择日志复制');
  }
  document.body.removeChild(textarea);
}

/** 删除按钮操作 */
function handleDelete(row) {
  const jobLogIds = row.id ? [row.id] : ids.value;
  modal.confirm('是否确认删除调度日志数据？').then(function() {
    return delJobLog(jobLogIds);
  }).then(() => {
    getList();
    modal.msgSuccess("删除成功");
  }).catch(() => {
  });
}

/** 清空按钮操作 */
function handleClean() {
  modal.confirm('是否确认清空所有调度日志数据项？').then(function() {
    return cleanJobLog();
  }).then(() => {
    getList();
    modal.msgSuccess("清空成功");
  }).catch(() => {
  });
}

// 从任务列表点击「调度日志」进入时，回显 JobHandler 查询条件
const routeParams = route.params || {};
const routeQuery = route.query || {};
queryParams.value.jobHandler = routeParams.jobHandler || routeQuery.jobHandler;
getList();
</script>

<style scoped>
.job-log-detail .basic-info {
  margin-bottom: 16px;
}

.job-log-detail .exception-block {
  margin-bottom: 16px;
  border: 1px solid #fbc4c4;
  border-radius: 4px;
  background: #fef0f0;
  overflow: hidden;
}

.job-log-detail .exception-header {
  display: flex;
  align-items: center;
  padding: 8px 12px;
  font-size: 13px;
  font-weight: 600;
  color: #f56c6c;
  border-bottom: 1px solid #fbc4c4;
}

.job-log-detail .exception-header i {
  margin-right: 6px;
}

.job-log-detail .exception-content {
  margin: 0;
  padding: 12px;
  max-height: 240px;
  overflow: auto;
  font-family: Consolas, Monaco, "Courier New", monospace;
  font-size: 13px;
  line-height: 1.7;
  color: #c45656;
  white-space: pre-wrap;
  word-break: break-all;
}

.job-log-detail .log-block {
  border: 1px solid #ebeef5;
  border-radius: 4px;
  overflow: hidden;
}

.job-log-detail .log-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 6px 12px;
  font-size: 13px;
  color: #303133;
  background: #f5f7fa;
  border-bottom: 1px solid #ebeef5;
}

.job-log-detail .log-header i {
  margin-right: 6px;
}

.job-log-detail .log-content {
  margin: 0;
  padding: 12px;
  max-height: 420px;
  overflow: auto;
  font-family: Consolas, Monaco, "Courier New", monospace;
  font-size: 13px;
  line-height: 1.7;
  color: #303133;
  background: #f7f8fa;
  white-space: pre-wrap;
  word-break: break-all;
}
</style>

<style>
@media (max-width: 1100px) {
  .job-log-detail-dialog {
    width: 92% !important;
    margin-top: 5vh !important;
  }
}
</style>
