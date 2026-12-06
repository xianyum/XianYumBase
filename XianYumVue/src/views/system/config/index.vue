<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="100px">
      <el-form-item label="系统常量键" prop="constantKey">
        <el-input
          v-model="queryParams.constantKey"
          placeholder="请输入系统常量键"
          clearable
          style="width: 200px"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="系统常量描述" prop="constantDescribe">
        <el-input
          v-model="queryParams.constantDescribe"
          placeholder="请输入系统常量描述"
          clearable
          style="width: 200px"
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
        <template v-slot="scope">
          <dict-tag :options="dict.type.sys_constant_visable" :value="scope.row.constantVisible"/>
        </template>
      </el-table-column>
      <el-table-column label="创建时间" align="center" prop="createTime" width="180">
        <template v-slot="scope">
          <span>{{ parseTime(scope.row.createTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
        <template v-slot="scope">
          <el-button
            size="small"
            type="primary"
            link
            :icon="Search"
            @click="getValueByKey(scope.row.constantKey)"
            v-hasPermi="['system:config:cache']"
          >查看缓存</el-button>
          <el-button
            size="small"
            type="primary"
            link
            :icon="Edit"
            @click="handleUpdate(scope.row)"
            v-hasPermi="['system:config:update']"
          >修改</el-button>
          <el-button
            size="small"
            type="primary"
            link
            :icon="Delete"
            @click="handleDelete(scope.row)"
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

<script>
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
import { JsonViewer } from 'vue3-json-viewer';
import 'vue3-json-viewer/dist/vue3-json-viewer.css';
import { Search, Refresh, Plus, Edit, Delete } from '@element-plus/icons-vue'

export default {
  name: "Config",
  dicts: ['sys_constant_visable'],
  data() {
    return {
      Search,
      Refresh,
      Plus,
      Edit,
      Delete,
      redisData: {},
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
      redisVisible: false,
      // 总条数
      total: 0,
      // 参数表格数据
      configList: [],
      // 弹出层标题
      title: "",
      // 是否显示弹出层
      open: false,
      // 日期范围
      dateRange: [],
      // 查询参数
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        constantKey: undefined,
        constantDescribe: undefined
      },
      // 表单参数
      form: {
        constantVisible: "0"
      },
      // 表单校验
      rules: {
        configName: [
          { required: true, message: "参数名称不能为空", trigger: "blur" }
        ],
        configKey: [
          { required: true, message: "参数键名不能为空", trigger: "blur" }
        ],
        configValue: [
          { required: true, message: "参数键值不能为空", trigger: "blur" }
        ]
      }
    };
  },
  components: { JsonViewer },
  created() {
    this.getList();
  },
  methods: {
    dataFormRedisByKey(key){
      deleteConfigByCache({"key":key}).then(res=>{
        this.$modal.msgSuccess("删除缓存成功");
        this.cancelRedisForm();
      })
    },
    getValueByKey(key){
      getConfigByCache({"key":key}).then(res=>{
        if(!res.data){
          this.$modal.msgWarning('暂时没有缓存数据')
        }else{
          this.showRedisData(res.data)
        }
      })
    },
    cancelRedisForm() {
      this.redisData = {}
      this.redisVisible = false
    },
    showRedisData(data) {
      this.redisVisible = true
      this.redisData = data
    },
    /** 查询参数列表 */
    getList() {
      this.loading = true;
      listConfig(this.addDateRange(this.queryParams, this.dateRange)).then(response => {
          this.configList = response.data
          this.total = response.total
          this.loading = false;
        }
      );
    },
    // 取消按钮
    cancel() {
      this.open = false;
      this.reset();
    },
    // 表单重置
    reset() {
      this.form = {
        id: undefined,
        constantKey: undefined,
        constantValue: undefined,
        constantDescribe: undefined,
        constantVisible: "0"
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
      this.dateRange = [];
      this.resetForm("queryForm");
      this.handleQuery();
    },
    /** 新增按钮操作 */
    handleAdd() {
      this.reset();
      this.open = true;
      this.title = "添加系统常量";
    },
    // 多选框选中数据
    handleSelectionChange(selection) {
      this.ids = selection.map(item => item.id)
      this.single = selection.length!=1
      this.multiple = !selection.length
    },
    /** 修改按钮操作 */
    handleUpdate(row) {
      this.reset();
      const configId = row.id || this.ids
      getConfig(configId).then(response => {
        this.form = response.data;
        this.form.constantVisible = this.form.constantVisible.toString()
        this.open = true;
        this.title = "修改系统常量";
      });
    },
    /** 提交按钮 */
    submitForm: function() {
      this.$refs["form"].validate(valid => {
        if (valid) {
          if (this.form.id != undefined) {
            updateConfig(this.form).then(response => {
              this.$modal.msgSuccess("修改成功");
              this.open = false;
              this.getList();
            });
          } else {
            addConfig(this.form).then(response => {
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
      const configIds = row.constantKey;
      this.$modal.confirm('是否确认删除系统常量键为"' + row.constantKey + '"的数据项？').then(function() {
          return delConfig(configIds);
        }).then(() => {
          this.getList();
          this.$modal.msgSuccess("删除成功");
        }).catch(() => {});
    },
    /** 刷新缓存按钮操作 */
    handleRefreshCache() {
      refreshCache().then(() => {
        this.$modal.msgSuccess("刷新成功");
      });
    }
  }
};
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
