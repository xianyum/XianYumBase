<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="85px">
      <el-form-item label="账号" prop="userName">
        <el-input
          v-model="queryParams.userName"
          placeholder="请输入账号"
          clearable
          style="width: 150px;"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="模块名" prop="module">
        <el-input
          v-model="queryParams.module"
          placeholder="请输入模块名"
          clearable
          style="width: 200px;"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="操作类型" prop="operTypeList">
        <el-select
          v-model="queryParams.operTypeList"
          placeholder="请选择操作类型"
          clearable
          multiple
          collapse-tags
          style="width: 130px"
        >
          <el-option
            v-for="dict in dict.type.user_oper_type"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="操作状态" prop="status">
        <el-select
          v-model="queryParams.status"
          placeholder="请选择操作状态"
          clearable
          style="width: 130px"
        >
          <el-option label="成功" :value="1" />
          <el-option label="失败" :value="0" />
        </el-select>
      </el-form-item>
      <el-form-item label="操作时间" prop="dateRange">
        <el-date-picker
          v-model="dateRange"
          style="width: 240px"
          value-format="yyyy-MM-dd HH:mm:ss"
          type="daterange"
          range-separator="-"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          :default-time="['00:00:00', '23:59:59']"
        ></el-date-picker>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :icon="Search" size="small" @click="handleQuery">搜索</el-button>
        <el-button :icon="Refresh" size="small" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          :icon="Delete"
          size="small"
          :disabled="multiple"
          @click="handleDelete"
          v-hasPermi="['monitor:operlog:delete']"
        >删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          :icon="Delete"
          size="small"
          @click="handleClean"
          v-hasPermi="['monitor:operlog:delete']"
        >清空</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table ref="tables" v-loading="loading" :data="list" @selection-change="handleSelectionChange" @row-click="handleRowClick">
      <el-table-column type="selection" width="50" align="center" />
      <el-table-column label="日志编号" align="center" prop="id" width="80"/>
      <el-table-column label="账号" align="center" prop="userName" width="100"/>
      <el-table-column label="模块" align="center" prop="module" width="120" :show-overflow-tooltip="true"/>
      <el-table-column label="操作类型" align="center" prop="operType" width="100">
        <template v-slot="scope">
          <dict-tag :options="dict.type.user_oper_type" :value="scope.row.operType"/>
        </template>
      </el-table-column>
      <el-table-column label="操作描述" align="center" prop="operDesc" :show-overflow-tooltip="true"/>
      <el-table-column label="请求方式" align="center" prop="requestMethod" width="90"/>
      <el-table-column label="请求URL" align="center" prop="requestUrl" :show-overflow-tooltip="true"/>
      <el-table-column label="IP地址" align="center" prop="ipAddress" width="130"/>
      <el-table-column label="IP归属地" align="center" prop="location" width="160" :show-overflow-tooltip="true"/>
      <el-table-column label="操作状态" align="center" prop="status" width="90">
        <template v-slot="scope">
          <el-tag v-if="scope.row.status === 1" size="small" type="success">成功</el-tag>
          <el-tag v-else size="small" type="danger">失败</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="耗时" align="center" prop="costTime" width="90">
        <template v-slot="scope">
          <span>{{ scope.row.costTime }}ms</span>
        </template>
      </el-table-column>
      <el-table-column label="操作时间" align="center" prop="createTime" width="170">
        <template v-slot="scope">
          <span>{{ parseTime(scope.row.createTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="150" fixed="right">
        <template v-slot="scope">
          <el-button
            size="small"
            type="primary"
            link
            :icon="View"
            @click="handleView(scope.row)"
          >详细</el-button>
          <el-button
            size="small"
            type="primary"
            link
            :icon="Delete"
            @click="handleDelete(scope.row)"
            v-hasPermi="['monitor:operlog:delete']"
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

    <el-dialog
      v-model="open"
      width="880px"
      append-to-body
      destroy-on-close
      class="operlog-detail-dialog"
    >
      <template #header>
        <div class="dlg-head">
          <div class="dlg-head__row">
            <span class="dlg-head__dot" :class="form.status === 1 ? 'is-ok' : 'is-fail'"></span>
            <span class="dlg-head__title">{{ form.module || '操作日志详情' }}</span>
            <el-tag v-if="form.status === 1" size="small" type="success" effect="plain">成功</el-tag>
            <el-tag v-else size="small" type="danger" effect="plain">失败</el-tag>
          </div>
          <div class="dlg-head__desc">{{ form.operDesc || '暂无操作描述' }}</div>
        </div>
      </template>

      <div class="dlg-body">
        <section class="dlg-section">
          <h4 class="dlg-section__title">基础信息</h4>
          <div class="dlg-grid">
            <div class="dlg-item">
              <span class="dlg-item__label">日志编号</span>
              <span class="dlg-item__value">{{ showValue(form.id) }}</span>
            </div>
            <div class="dlg-item">
              <span class="dlg-item__label">操作账号</span>
              <span class="dlg-item__value">{{ showValue(form.userName) }}</span>
            </div>
            <div class="dlg-item">
              <span class="dlg-item__label">操作模块</span>
              <span class="dlg-item__value">{{ showValue(form.module) }}</span>
            </div>
            <div class="dlg-item">
              <span class="dlg-item__label">操作类型</span>
              <span class="dlg-item__value">
                <dict-tag :options="dict.type.user_oper_type" :value="form.operType" />
              </span>
            </div>
            <div class="dlg-item">
              <span class="dlg-item__label">执行耗时</span>
              <span class="dlg-item__value">
                <template v-if="form.costTime !== null && form.costTime !== undefined">
                  <span class="dlg-cost">{{ form.costTime }}<em>ms</em></span>
                </template>
                <template v-else>—</template>
              </span>
            </div>
            <div class="dlg-item">
              <span class="dlg-item__label">操作时间</span>
              <span class="dlg-item__value">{{ form.createTime ? parseTime(form.createTime) : '—' }}</span>
            </div>
          </div>
        </section>

        <section class="dlg-section">
          <h4 class="dlg-section__title">请求信息</h4>
          <div class="dlg-grid">
            <div class="dlg-item">
              <span class="dlg-item__label">请求方式</span>
              <span class="dlg-item__value">
                <span v-if="form.requestMethod" class="dlg-method">{{ form.requestMethod }}</span>
                <template v-else>—</template>
              </span>
            </div>
            <div class="dlg-item">
              <span class="dlg-item__label">IP 地址</span>
              <span class="dlg-item__value">{{ showValue(form.ipAddress) }}</span>
            </div>
            <div class="dlg-item">
              <span class="dlg-item__label">IP 归属地</span>
              <span class="dlg-item__value">{{ showValue(form.location) }}</span>
            </div>
            <div class="dlg-item dlg-item--full">
              <span class="dlg-item__label">请求 URL</span>
              <span class="dlg-item__value dlg-item__value--mono">{{ showValue(form.requestUrl) }}</span>
            </div>
            <div class="dlg-item dlg-item--span2">
              <span class="dlg-item__label">类名</span>
              <span class="dlg-item__value dlg-item__value--mono">{{ showValue(form.className) }}</span>
            </div>
            <div class="dlg-item">
              <span class="dlg-item__label">方法名</span>
              <span class="dlg-item__value dlg-item__value--mono">{{ showValue(form.methodName) }}</span>
            </div>
          </div>
        </section>

        <section class="dlg-section" v-if="form.errorMsg">
          <h4 class="dlg-section__title">错误信息</h4>
          <div class="dlg-error">{{ form.errorMsg }}</div>
        </section>

        <section class="dlg-section" v-if="form.requestParams">
          <h4 class="dlg-section__title">请求参数</h4>
          <div class="dlg-code">
            <json-viewer
              :value="parseJson(form.requestParams)"
              :expand-depth=3
              copyable
              boxed
              sort></json-viewer>
          </div>
        </section>

        <section class="dlg-section" v-if="form.responseResult">
          <h4 class="dlg-section__title">响应结果</h4>
          <div class="dlg-code">
            <json-viewer
              :value="parseJson(form.responseResult)"
              :expand-depth=3
              copyable
              boxed
              sort></json-viewer>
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

<script>
import { list, delOperLog, cleanOperLog } from "@/api/monitor/operlog";
import { JsonViewer } from 'vue3-json-viewer';
import 'vue3-json-viewer/dist/vue3-json-viewer.css';
import { Search, Refresh, Delete, View } from '@element-plus/icons-vue'

export default {
  name: "Operlog",
  dicts: ['user_oper_type'],
  components: { JsonViewer },
  data() {
    return {
      Search,
      Refresh,
      Delete,
      View,
      loading: true,
      ids: [],
      multiple: true,
      showSearch: true,
      total: 0,
      list: [],
      open: false,
      form: {},
      dateRange: [],
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        userName: undefined,
        module: undefined,
        operTypeList: [],
        status: undefined
      }
    };
  },
  created() {
    this.getList();
  },
  methods: {
    getList() {
      this.loading = true;
      const params = this.addDateRange(this.queryParams, this.dateRange);
      list(params).then(response => {
        this.list = response.data;
        this.total = response.total;
        this.loading = false;
      });
    },
    handleQuery() {
      this.queryParams.pageNum = 1;
      this.getList();
    },
    resetQuery() {
      this.dateRange = [];
      this.resetForm("queryForm");
      this.queryParams.pageNum = 1;
      this.handleQuery();
    },
    handleSelectionChange(selection) {
      this.ids = selection.map(item => item.id);
      this.multiple = !selection.length;
    },
    handleView(row) {
      this.open = true;
      this.form = row;
    },
    /** 点击行打开操作日志详细（忽略按钮、勾选等操作元素） */
    handleRowClick(row, column, event) {
      if (event?.target?.closest?.('.el-button, .el-checkbox, .el-switch, .el-dropdown, .el-input, .el-select, a')) {
        return;
      }
      this.handleView(row);
    },
    showValue(val) {
      return val === null || val === undefined || val === '' ? '—' : val;
    },
    parseJson(str) {
      if (!str) return {};
      if (typeof str === 'object') return str;
      try {
        return JSON.parse(str);
      } catch {
        return str;
      }
    },
    handleDelete(row) {
      const operIds = row.id ? [row.id] : this.ids;
      this.$modal.confirm('是否确认删除日志编号为"' + operIds + '"的数据项？').then(function() {
        return delOperLog(operIds);
      }).then(() => {
        this.getList();
        this.$modal.msgSuccess("删除成功");
      }).catch(() => {});
    },
    handleClean() {
      this.$modal.confirm('是否确认清空所有操作日志数据项？').then(function() {
        return cleanOperLog();
      }).then(() => {
        this.getList();
        this.$modal.msgSuccess("清空成功");
      }).catch(() => {});
    }
  }
};
</script>

<style scoped>
/* ========== 操作日志详情弹窗 ========== */
.operlog-detail-dialog {
  padding: 0;
  border-radius: 10px;
  overflow: hidden;
}

.operlog-detail-dialog :deep(.el-dialog__header) {
  margin: 0;
  padding: 20px 24px 16px;
  border-bottom: 1px solid #f0f2f5;
}

.operlog-detail-dialog :deep(.el-dialog__headerbtn) {
  top: 18px;
  right: 18px;
}

.operlog-detail-dialog :deep(.el-dialog__body) {
  padding: 2px 24px 6px;
  max-height: 66vh;
  overflow-y: auto;
}

.operlog-detail-dialog :deep(.el-dialog__footer) {
  padding: 12px 24px 16px;
  border-top: 1px solid #f0f2f5;
}

/* 头部 */
.dlg-head__row {
  display: flex;
  align-items: center;
  gap: 8px;
  padding-right: 24px;
}

.dlg-head__dot {
  flex: 0 0 auto;
  width: 8px;
  height: 8px;
  border-radius: 50%;
}

.dlg-head__dot.is-ok {
  background: #67c23a;
  box-shadow: 0 0 0 3px rgba(103, 194, 58, 0.12);
}

.dlg-head__dot.is-fail {
  background: #f56c6c;
  box-shadow: 0 0 0 3px rgba(245, 108, 108, 0.12);
}

.dlg-head__title {
  font-size: 16px;
  font-weight: 600;
  line-height: 24px;
  color: #1f2329;
}

.dlg-head__desc {
  margin-top: 6px;
  font-size: 13px;
  line-height: 20px;
  color: #8f959e;
  word-break: break-all;
}

/* 分区 */
.dlg-section {
  padding: 18px 0;
  border-bottom: 1px solid #f2f3f5;
}

.dlg-section:last-child {
  border-bottom: none;
}

.dlg-section__title {
  position: relative;
  margin: 0 0 14px;
  padding-left: 9px;
  font-size: 13px;
  font-weight: 600;
  line-height: 18px;
  color: #1f2329;
}

.dlg-section__title::before {
  content: "";
  position: absolute;
  top: 2px;
  bottom: 2px;
  left: 0;
  width: 3px;
  border-radius: 2px;
  background: #409eff;
}

/* 信息网格 */
.dlg-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px 24px;
}

.dlg-item {
  display: flex;
  flex-direction: column;
  gap: 5px;
  min-width: 0;
}

.dlg-item--full {
  grid-column: 1 / -1;
}

.dlg-item--span2 {
  grid-column: span 2;
}

.dlg-item__label {
  font-size: 12px;
  line-height: 18px;
  color: #909399;
}

.dlg-item__value {
  font-size: 13px;
  line-height: 20px;
  color: #303133;
  word-break: break-all;
}

.dlg-item__value--mono {
  padding: 5px 8px;
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  font-size: 12.5px;
  color: #4e5969;
  background: #f7f8fa;
  border: 1px solid #eef0f3;
  border-radius: 5px;
}

.dlg-cost {
  font-weight: 600;
  color: #303133;
}

.dlg-cost em {
  margin-left: 2px;
  font-style: normal;
  font-size: 11px;
  font-weight: 400;
  color: #909399;
}

.dlg-method {
  display: inline-block;
  padding: 1px 8px;
  font-size: 12px;
  font-weight: 600;
  line-height: 18px;
  color: #409eff;
  background: #ecf5ff;
  border-radius: 4px;
}

/* 错误信息 */
.dlg-error {
  padding: 10px 12px;
  font-size: 12.5px;
  line-height: 20px;
  color: #d93026;
  background: #fef6f6;
  border: 1px solid #fde2e2;
  border-radius: 6px;
  word-break: break-all;
}

/* JSON 代码块 */
.dlg-code {
  overflow: hidden;
  border: 1px solid #eef0f3;
  border-radius: 6px;
}

.dlg-code :deep(.jv-container.boxed),
.dlg-code :deep(.jv-container.boxed:hover) {
  border: none;
  background: #fff;
  box-shadow: none;
}

.dlg-code :deep(.jv-code) {
  padding: 10px 12px;
  font-size: 12.5px;
}

@media (max-width: 900px) {
  .dlg-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>
