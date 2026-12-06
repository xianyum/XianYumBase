<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="85px">
      <el-form-item label="任务名称" prop="jobName">
        <el-input
          v-model="queryParams.jobName"
          placeholder="请输入任务名称"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="JobHandler" prop="jobHandler">
        <el-input
          v-model="queryParams.jobHandler"
          placeholder="请输入JobHandler"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :icon="Search" size="small" @click="handleQuery">搜索</el-button>
        <el-button :icon="Refresh" size="small" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
          type="primary"
          plain
          :icon="Plus"
          size="small"
          @click="handleAdd"
          v-hasPermi="['job:mange:save']"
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
          v-hasPermi="['job:mange:update']"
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
          v-hasPermi="['job:mange:delete']"
        >删除</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="jobList" @selection-change="handleSelectionChange" @row-click="handleRowClick">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="序号" type="index" align="center" width="50" />
      <el-table-column label="任务名称" align="center" prop="jobName" width="400" />
      <el-table-column label="JobHandler" width="400" align="center" prop="jobHandler" />
      <el-table-column label="cron执行表达式" align="center" prop="cronExpression" :show-overflow-tooltip="true" />
      <el-table-column label="状态" align="center">
        <template v-slot="scope">
          <el-switch
            v-model="scope.row.status"
            active-value="0"
            inactive-value="1"
            @change="handleStatusChange(scope.row)"
          ></el-switch>
        </template>
      </el-table-column>
      <el-table-column label="创建日期" align="center" prop="createTime" width="180">
        <template v-slot="scope">
          <span>{{ parseTime(scope.row.createTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" width="200" class-name="small-padding fixed-width">
        <template v-slot="scope">
          <el-button
            size="small"
            type="primary"
            link
            :icon="Edit"
            @click="handleUpdate(scope.row)"
            v-hasPermi="['job:mange:update']"
          >修改</el-button>
          <el-button
            size="small"
            type="primary"
            link
            :icon="Delete"
            @click="handleDelete(scope.row)"
            v-hasPermi="['job:mange:delete']"
          >删除</el-button>
          <el-dropdown size="small" style="margin-left: 12px; vertical-align: middle" @command="(command) => handleCommand(command, scope.row)">
            <el-button size="small" type="primary" link :icon="DArrowRight">更多</el-button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="handleRun" :icon="CaretRight" v-hasPermi="['job:mange:once']">执行一次</el-dropdown-item>
                <el-dropdown-item command="handleView" :icon="View" v-hasPermi="['job:mange:query']">任务详细</el-dropdown-item>
                <el-dropdown-item command="handleJobLog" :icon="Operation" v-hasPermi="['job:log:page']">调度日志</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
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

    <!-- 添加或修改定时任务对话框 -->
    <el-dialog :title="title" v-model="open" width="800px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="125px">
        <el-row>
          <el-col :span="24">
            <el-form-item label="任务名称" prop="jobName">
              <el-input v-model="form.jobName" placeholder="请输入任务名称"/>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item prop="jobHandler">
              <template #label>
                JobHandler
                <el-tooltip placement="top">
                  <template #content>
                    使用示例：java注解@JobHandler("testJob")
                    <br/>必须实现IJobHandler类，重写execute方法
                  </template>
                  <el-icon><QuestionFilled /></el-icon>
                </el-tooltip>
              </template>
              <el-input v-model="form.jobHandler" placeholder="请输入JobHandler(spring bean名称)"/>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="cron表达式" prop="cronExpression">
              <el-input v-model="form.cronExpression" placeholder="请输入cron执行表达式">
                <template #append>
                  <el-button type="primary" @click="handleShowCron">
                    生成表达式
                    <el-icon class="el-icon--right"><Timer /></el-icon>
                  </el-button>
                </template>
              </el-input>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item prop="jobParams">
              <template #label>
                任务参数
                <el-tooltip placement="top">
                  <template #content>
                    使用示例：可以在execute方法里直接用jobMapParams进行使用
                    <br/>格式必须为JSON，value为字符串
                  </template>
                  <el-icon><QuestionFilled /></el-icon>
                </el-tooltip>
              </template>
              <el-input v-model="form.jobParams" placeholder="任务参数（json格式）"></el-input>
            </el-form-item>
          </el-col>

          <el-col :span="24">
            <el-form-item label="执行策略" prop="misfirePolicy">
              <el-radio-group v-model="form.misfirePolicy" size="small">
                <el-radio-button :value="0">默认策略</el-radio-button>
                <el-radio-button :value="1">立即执行</el-radio-button>
                <el-radio-button :value="2">执行一次</el-radio-button>
                <el-radio-button :value="3">放弃执行</el-radio-button>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="是否并发" prop="concurrent">
              <el-radio-group v-model="form.concurrent" size="small">
                <el-radio-button value="0">允许</el-radio-button>
                <el-radio-button value="1">禁止</el-radio-button>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态" prop="status">
              <el-radio-group v-model="form.status" size="small">
                <el-radio value=0>正常</el-radio>
                <el-radio value=1>暂停</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="告警通知" prop="messageCode">
              <el-select v-model="form.messageCode" placeholder="请选择消息类型通知" filterable clearable>
                <el-option
                  v-for="item in messageTypeList"
                  :key="item.messageCode"
                  :label="`${item.messageCode}---${item.description}`"
                  :value="item.messageCode"
                >
                </el-option>
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="任务备注" prop="remark">
              <el-input v-model="form.remark" placeholder="任务备注"></el-input>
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

    <el-dialog title="Cron表达式生成器" v-model="openCron" append-to-body destroy-on-close class="scrollbar">
      <crontab @hide="openCron=false" @fill="crontabFill" :expression="expression"></crontab>
    </el-dialog>

    <!-- 任务详细 -->
    <el-dialog title="任务详细" v-model="openView" width="720px" append-to-body class="job-detail-dialog">
      <div class="job-detail">
        <section class="job-detail__section">
          <h4 class="job-detail__title">基础信息</h4>
          <div class="job-detail__grid">
            <div class="job-detail__item">
              <span class="job-detail__label">任务编号</span>
              <span class="job-detail__value">{{ form.jobId || '-' }}</span>
            </div>
            <div class="job-detail__item">
              <span class="job-detail__label">任务名称</span>
              <span class="job-detail__value">{{ form.jobName || '-' }}</span>
            </div>
            <div class="job-detail__item">
              <span class="job-detail__label">告警消息编码</span>
              <span class="job-detail__value">{{ form.messageCode || '-' }}</span>
            </div>
            <div class="job-detail__item">
              <span class="job-detail__label">创建时间</span>
              <span class="job-detail__value">{{ form.createTime ? parseTime(form.createTime) : '-' }}</span>
            </div>
          </div>
        </section>

        <section class="job-detail__section">
          <h4 class="job-detail__title">调度配置</h4>
          <div class="job-detail__grid">
            <div class="job-detail__item">
              <span class="job-detail__label">cron 表达式</span>
              <span class="job-detail__value">{{ form.cronExpression || '-' }}</span>
            </div>
            <div class="job-detail__item">
              <span class="job-detail__label">下次执行时间</span>
              <span class="job-detail__value">{{ form.nextValidTime ? parseTime(form.nextValidTime) : '-' }}</span>
            </div>
            <div class="job-detail__item">
              <span class="job-detail__label">JobHandler</span>
              <span class="job-detail__value">{{ form.jobHandler || '-' }}</span>
            </div>
            <div class="job-detail__item">
              <span class="job-detail__label">任务状态</span>
              <span class="job-detail__value">
                <el-tag size="small" :type="form.status == 0 ? 'success' : 'warning'" effect="plain">
                  {{ form.status == 0 ? '正常' : '暂停' }}
                </el-tag>
              </span>
            </div>
            <div class="job-detail__item">
              <span class="job-detail__label">是否并发</span>
              <span class="job-detail__value">{{ form.concurrent == 0 ? '允许' : '禁止' }}</span>
            </div>
            <div class="job-detail__item">
              <span class="job-detail__label">执行策略</span>
              <span class="job-detail__value">{{ ['默认策略', '立即执行', '执行一次', '放弃执行'][form.misfirePolicy] || '-' }}</span>
            </div>
          </div>
        </section>

        <section class="job-detail__section" v-if="form.jobParams">
          <h4 class="job-detail__title">任务参数</h4>
          <pre class="job-detail__code">{{ form.jobParams }}</pre>
        </section>

        <section class="job-detail__section" v-if="form.remark">
          <h4 class="job-detail__title">任务备注</h4>
          <div class="job-detail__text">{{ form.remark }}</div>
        </section>
      </div>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="openView = false">关 闭</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script>
import { listJob, getJob, delJob, addJob, updateJob, runJob, changeJobStatus } from "@/api/job/job";
import Crontab from '@/components/Crontab'
import { getMessageTypeList } from '@/api/message/messageTypeConfig'
import { Search, Refresh, Plus, Edit, Delete, DArrowRight, CaretRight, View, Operation, QuestionFilled, Timer } from '@element-plus/icons-vue'

export default {
  components: { Crontab, QuestionFilled, Timer },
  name: "Job",
  data() {
    return {
      Search,
      Refresh,
      Plus,
      Edit,
      Delete,
      DArrowRight,
      CaretRight,
      View,
      Operation,
      messageTypeList: [],
      // 遮罩层
      loading: true,
      // 选中数组
      ids: [],
      // 非单个禁用
      single: true,
      // 非多个禁用
      multiple: true,
      // 显示搜索条件
      showSearch: true,
      // 总条数
      total: 0,
      // 定时任务表格数据
      jobList: [],
      // 弹出层标题
      title: "",
      // 是否显示弹出层
      open: false,
      // 是否显示详细弹出层
      openView: false,
      // 是否显示Cron表达式弹出层
      openCron: false,
      // 传入的表达式
      expression: "",
      // 查询参数
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        jobName: undefined,
        jobHandler: undefined
      },
      // 表单参数
      form: {},
      // 表单校验
      rules: {
        jobName: [
          { required: true, message: "任务名称不能为空", trigger: "blur" }
        ],
        jobHandler: [
          { required: true, message: "JobHandler不能为空", trigger: "blur" }
        ],
        cronExpression: [
          { required: true, message: "cron执行表达式不能为空", trigger: "blur" }
        ]
      }
    };
  },
  created() {
    this.getList();
    this.getMessageTypeList();
  },
  methods: {
    getMessageTypeList(){
      getMessageTypeList().then(response => {
        this.messageTypeList = response.data
      });
    },
    /** 查询定时任务列表 */
    getList() {
      this.loading = true;
      listJob(this.queryParams).then(response => {
        this.jobList = response.data;
        this.total = response.total;
        this.loading = false;
      });
    },
    // 取消按钮
    cancel() {
      this.open = false;
      this.reset();
    },
    // 表单重置
    reset() {
      this.form = {
        messageCode: undefined,
        remark: '',
        jobParams: '',
        jobId: undefined,
        jobName: undefined,
        jobHandler: undefined,
        invokeTarget: undefined,
        cronExpression: undefined,
        misfirePolicy: '0',
        concurrent: 1,
        status: '0'
      };
      this.resetForm("form");
    },
    /** 搜索按钮操作 */
    handleQuery() {
      this.queryParams.pageNum = 1;
      this.getList();
    },
    /** 重置按钮操作 */
    resetQuery() {
      this.resetForm("queryForm");
      this.handleQuery();
    },
    // 多选框选中数据
    handleSelectionChange(selection) {
      this.ids = selection.map(item => item.jobId);
      this.single = selection.length != 1;
      this.multiple = !selection.length;
    },
    // 更多操作触发
    handleCommand(command, row) {
      switch (command) {
        case "handleRun":
          this.handleRun(row);
          break;
        case "handleView":
          this.handleView(row);
          break;
        case "handleJobLog":
          this.handleJobLog(row);
          break;
        default:
          break;
      }
    },
    // 任务状态修改
    handleStatusChange(row) {
      let text = row.status === "0" ? "启用" : "停用";
      this.$modal.confirm('确认要"' + text + '""' + row.jobName + '"任务吗？').then(function() {
        return changeJobStatus(row);
      }).then(() => {
        this.$modal.msgSuccess(text + "成功");
      }).catch(function() {
        row.status = row.status === "0" ? "1" : "0";
      });
    },
    /* 立即执行一次 */
    handleRun(row) {
      this.$modal.confirm('确认要立即执行一次"' + row.jobName + '"任务吗？').then(function() {
        return runJob(row.jobId);
      }).then(() => {
        this.$modal.msgSuccess("执行成功");
      }).catch(() => {});
    },
    /** 任务详细信息 */
    handleView(row) {
      getJob(row.jobId).then(response => {
        this.form = response.data;
        this.openView = true;
      });
    },
    /** 点击行打开任务详细（忽略按钮、勾选、开关等操作元素） */
    handleRowClick(row, column, event) {
      if (event?.target?.closest?.('.el-button, .el-checkbox, .el-switch, .el-dropdown, .el-input, .el-select, a')) {
        return;
      }
      this.handleView(row);
    },
    /** cron表达式按钮操作 */
    handleShowCron() {
      this.expression = this.form.cronExpression;
      this.openCron = true;
    },
    /** 确定后回传值 */
    crontabFill(value) {
      this.form.cronExpression = value;
    },
    /** 任务日志列表查询 */
    handleJobLog(row) {
      this.$router.push({
        name: "Log",
        params: { jobHandler: row.jobHandler }
      });
    },
    /** 新增按钮操作 */
    handleAdd() {
      this.reset();
      this.open = true;
      this.title = "添加调度任务";
    },
    /** 修改按钮操作 */
    handleUpdate(row) {
      this.reset();
      const jobId = row.jobId || this.ids;
      getJob(jobId).then(response => {
        this.form = response.data;
        this.open = true;
        this.title = "修改调度任务";
      });
    },
    /** 提交按钮 */
    submitForm: function() {
      this.$refs["form"].validate(valid => {
        if (valid) {
          if (this.form.jobId != undefined) {
            updateJob(this.form).then(response => {
              this.$modal.msgSuccess("修改成功");
              this.open = false;
              this.getList();
            });
          } else {
            addJob(this.form).then(response => {
              this.$modal.msgSuccess("新增成功");
              this.open = false;
              this.getList();
            });
          }
        }
      });
    },
    /** 删除按钮操作 */
    handleDelete(row) {
      const jobIds = row.jobId?[row.jobId]:this.ids;
      this.$modal.confirm('请谨慎做删除操作，确定要删除定时任务数据吗?').then(function() {
        return delJob(jobIds);
      }).then(() => {
        this.getList();
        this.$modal.msgSuccess("删除成功");
      }).catch(() => {});
    }
  }
};
</script>

<style scoped>
.job-detail-dialog :deep(.el-dialog__body) {
  padding: 4px 24px 8px;
  max-height: 66vh;
  overflow-y: auto;
}

.job-detail__section {
  padding: 14px 0;
  border-bottom: 1px solid #f2f3f5;
}

.job-detail__section:last-child {
  border-bottom: none;
}

.job-detail__title {
  position: relative;
  margin: 0 0 12px;
  padding-left: 9px;
  font-size: 14px;
  font-weight: 600;
  line-height: 20px;
  color: #1f2329;
}

.job-detail__title::before {
  content: "";
  position: absolute;
  top: 2px;
  bottom: 2px;
  left: 0;
  width: 3px;
  border-radius: 2px;
  background: #409eff;
}

.job-detail__grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px 24px;
}

.job-detail__item {
  display: flex;
  flex-direction: column;
  gap: 5px;
  min-width: 0;
}

.job-detail__label {
  font-size: 13px;
  line-height: 20px;
  color: #909399;
}

.job-detail__value {
  font-size: 14px;
  line-height: 22px;
  color: #303133;
  word-break: break-all;
}

.job-detail__code {
  margin: 0;
  padding: 10px 12px;
  max-height: 26vh;
  overflow: auto;
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  font-size: 13px;
  line-height: 21px;
  color: #4e5969;
  background: #f7f8fa;
  border: 1px solid #eef0f3;
  border-radius: 6px;
  white-space: pre-wrap;
  word-break: break-all;
}

.job-detail__text {
  padding: 10px 12px;
  font-size: 14px;
  line-height: 22px;
  color: #303133;
  background: #f7f8fa;
  border: 1px solid #eef0f3;
  border-radius: 6px;
  white-space: pre-wrap;
  word-break: break-all;
}
</style>
