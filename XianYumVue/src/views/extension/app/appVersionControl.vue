<template>
  <div class="app-container">
    <!-- 查询表单 -->
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="70px">
      <el-form-item label="应用ID" prop="appId">
        <el-input
          v-model="queryParams.appId"
          placeholder="请输入应用id"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :icon="Search" size="small" @click="handleQuery">搜索</el-button>
        <el-button :icon="Refresh" size="small" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <!-- 操作按钮 -->
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
          type="primary"
          plain
          :icon="Plus"
          size="small"
          @click="handleAdd"
          v-hasPermi="['app:version_control:save']"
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
          v-hasPermi="['app:version_control:update']"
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
          v-hasPermi="['app:version_control:delete']"
        >删除
        </el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <!-- 数据表格 -->
    <el-table v-loading="loading" :data="appVersionList" @selection-change="handleSelectionChange">

      <el-table-column type="expand" width="50">
        <template #default="scope">
          <div class="expand-panel">
            <template v-if="(scope.row.updateLog && scope.row.updateLog.trim()) || (scope.row.remark && scope.row.remark.trim())">
              <!-- 更新日志：适配\n换行，为空不显示 -->
              <div class="expand-item" v-if="scope.row.updateLog && scope.row.updateLog.trim()">
                <div class="expand-label">
                  <el-icon><Document /></el-icon>
                  <span>更新日志</span>
                </div>
                <!-- 双重兼容：replace转<br/> + white-space: pre-wrap兜底 -->
                <div class="expand-content log-content" v-html="formatLineBreak(scope.row.updateLog)"></div>
              </div>

              <!-- 备注：为空不显示 -->
              <div class="expand-item" v-if="scope.row.remark && scope.row.remark.trim()">
                <div class="expand-label">
                  <el-icon><InfoFilled /></el-icon>
                  <span>备注</span>
                </div>
                <div class="expand-content remark-content">{{ scope.row.remark }}</div>
              </div>
            </template>
            <div class="expand-empty" v-else>暂无更多信息</div>
          </div>
        </template>
      </el-table-column>

      <el-table-column type="selection" width="55" align="center"/>
      <el-table-column label="序号" type="index" align="center" width="50"/>
      <el-table-column label="应用ID" align="center" prop="appId"/>
      <el-table-column label="版本号" align="center" prop="version"/>
      <el-table-column label="更新包类型" align="center" prop="packageType">
        <template v-slot="scope">
          <el-tag v-if="scope.row.packageType === 1" effect="plain" type="success">热更新包(wgt)</el-tag>
          <el-tag v-else type="primary" effect="plain">整包安装包(apk)</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="更新标题" align="center" prop="updateTitle" :show-overflow-tooltip="true"/>
      <el-table-column label="强制更新" align="center" prop="isForceUpdate">
        <template v-slot="scope">
          <el-tag v-if="scope.row.isForceUpdate === 0" effect="plain" type="danger">是</el-tag>
          <el-tag v-else type="success" effect="plain">否</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
        <template v-slot="scope">
          <el-button
            size="small"
            type="primary"
            link
            :icon="Edit"
            @click="handleUpdate(scope.row)"
            v-hasPermi="['app:version_control:update']"
          >修改
          </el-button>
          <el-button
            size="small"
            type="primary"
            link
            :icon="Delete"
            @click="handleDelete(scope.row)"
            v-hasPermi="['app:version_control:delete']"
          >删除
          </el-button>
          <el-button
            size="small"
            type="primary"
            link
            :icon="Download"
            @click="handleDownload(scope.row)"
          >下载
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 分页组件 -->
    <pagination
      v-show="total>0"
      :total="total"
      v-model:page="queryParams.pageNum"
      v-model:limit="queryParams.pageSize"
      @pagination="getList"
    />

    <!-- 新增/修改对话框 -->
    <el-dialog :title="title" v-model="open" width="800px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="120px">
        <!-- 第一行：应用ID + 版本号 -->
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="应用ID" prop="appId">
              <el-input v-model="form.appId" :disabled="true" placeholder="请输入应用id"/>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="版本号" prop="version">
              <el-input v-model="form.version" placeholder="请输入版本号（如1.0.1）"/>
            </el-form-item>
          </el-col>
        </el-row>

        <!-- 第二行：更新包类型 + 强制更新 -->
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="更新包类型" prop="packageType">
              <el-select v-model="form.packageType" placeholder="请选择更新包类型">
                <el-option label="热更新包(wgt)" :value="1"/>
                <el-option label="整包安装包(apk)" :value="2"/>
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="强制更新" prop="isForceUpdate">
              <el-radio-group v-model="form.isForceUpdate" style="width: 100%">
                <el-radio :value="0" style="margin-right: 20px;">是</el-radio>
                <el-radio :value="1">否</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>

        <!-- 第三行：更新包文件（独占一行） -->
        <el-form-item label="更新包文件" prop="packageFileId">
          <el-upload
            ref="upload"
            :limit="1"
            accept=".wgt,.apk"
            :file-list="fileList"
            action="#"
            :disabled="uploading"
            :http-request="handleUploadRequest"
            :on-success="handleFileSuccess"
            :on-error="handleFileError"
            :on-remove="handleFileRemove"
            :before-upload="beforeUpload"
            drag
            class="package-upload"
            style="width: 100%"
          >
            <el-icon><UploadFilled /></el-icon>
            <div class="el-upload__text">
              将文件拖到此处，或<em>点击上传</em>
            </div>
            <template #tip>
              <div class="el-upload__tip">
                提示：仅支持上传.wgt/.apk格式文件，单个文件大小不超过100MB
              </div>
            </template>
          </el-upload>
        </el-form-item>

        <!-- 第四行：更新标题（独占一行） -->
        <el-form-item label="更新标题" prop="updateTitle">
          <el-input v-model="form.updateTitle" placeholder="请输入更新标题（如V1.0.1 功能优化）"/>
        </el-form-item>

        <!-- 第五行：更新日志（独占一行） -->
        <el-form-item label="更新日志" prop="updateLog">
          <el-input
            v-model="form.updateLog"
            type="textarea"
            :rows="5"
            @keydown.enter="handleLogEnter"
            placeholder="请输入更新日志内容（如1.修复XX问题；2.新增XX功能）"
          />
        </el-form-item>

        <!-- 第六行：备注（独占一行） -->
        <el-form-item label="备注" prop="remark">
          <el-input
            v-model="form.remark"
            type="textarea"
            :rows="3"
            placeholder="请输入备注信息（选填）"
          />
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

<script>
import {getAppVersionControlPage, updateAppVersionControl, saveAppVersionControl, delAppVersionControl, getAppVersionControl} from '@/api/extension/appVersionControl'
import {presignedFileUrl} from "@/api/system/file";
import {uploadFileDirectly} from "@/utils/upload";
import { Search, Refresh, Plus, Edit, Delete, Download, UploadFilled, Document, InfoFilled } from '@element-plus/icons-vue'

export default {
  name: 'appVersion',
  components: { UploadFilled, Document, InfoFilled },
  data() {
    return {
      Search,
      Refresh,
      Plus,
      Edit,
      Delete,
      Download,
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
      // 版本列表数据
      appVersionList: [],
      // 弹出层标题
      title: '',
      // 是否显示弹出层
      open: false,
      // 文件上传相关
      fileList: [],
      // 上传中
      uploading: false,
      // 查询参数
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        appId: undefined
      },
      // 表单参数
      form: {
        id: undefined,
        appId: '__UNI__B40ED08',
        version: undefined,
        packageType: 1,
        packageFileId: undefined,
        updateLog: undefined,
        updateTitle: undefined,
        isForceUpdate: 0, // 默认非强制更新
        remark: undefined
      },
      // 表单校验规则
      rules: {
        appId: [
          { required: true, message: '应用ID不能为空', trigger: 'blur' }
        ],
        version: [
          { required: true, message: '版本号不能为空', trigger: 'blur' }
        ],
        packageType: [
          { required: true, message: '更新包类型不能为空', trigger: 'change' }
        ],
        packageFileId: [
          { required: true, message: '请上传更新包文件', trigger: 'change' }
        ],
        updateTitle: [
          { required: true, message: '更新标题不能为空', trigger: 'blur' }
        ],
        isForceUpdate: [
          { required: true, message: '请选择是否强制更新', trigger: 'change' }
        ],
        updateLog: [
          { required: true, message: '更新日志不能为空', trigger: 'blur' }
        ]
      }
    }
  },
  created() {
    this.getList()
  },
  methods: {
    handleDownload(row) {
      // 无文件ID直接提示
      if (!row.packageFileId) {
        this.$modal.msgError('该版本未上传更新包，无法下载');
        return;
      }
      // 加载提示
      this.$modal.loading("正在获取下载地址...");

      // 调用接口获取预签名URL
      presignedFileUrl(row.packageFileId).then(response => {
        this.$modal.closeLoading();
        const fileUrl = response.data && response.data.fileUrl;
        if (response.code !== 200 || !fileUrl) {
          this.$modal.msgError('获取下载地址失败');
          return;
        }
        // 预签名地址为跨域 CDN 地址且未开启 CORS，用 XHR 拉流会被浏览器拦截（浏览器直接访问却正常），
        // 因此直接交给浏览器导航下载；referrerPolicy=no-referrer 避免被 CDN 防盗链拦截
        const a = document.createElement('a');
        a.href = fileUrl;
        // 同源时生效，跨域时浏览器会忽略并使用响应头中的文件名
        a.download = response.data.originalFilename || '';
        a.referrerPolicy = 'no-referrer';
        a.style.display = 'none';
        document.body.appendChild(a);
        a.click();
        document.body.removeChild(a);
      }).catch(() => {
        this.$modal.closeLoading();
        this.$modal.msgError('获取下载地址异常，请重试');
      });
    },
    formatLineBreak(text) {
      if (!text) return '';
      // 先替换\r\n（Windows换行），再替换\n（Unix换行），最后处理转义的\\n
      return text.replace(/\r\n/g, '<br/>').replace(/\n/g, '<br/>').replace(/\\n/g, '<br/>');
    },
    handleLogEnter(e) {
      // 阻止回车触发表单提交
      e.preventDefault();
      // 在光标位置插入换行符
      const el = e.target;
      const start = el.selectionStart;
      const end = el.selectionEnd;
      this.form.updateLog =
        this.form.updateLog.substring(0, start) +
        '\n' +
        this.form.updateLog.substring(end);
      // 重置光标位置
      el.selectionStart = el.selectionEnd = start + 1;
    },
    /** 查询APP版本列表 */
    getList() {
      this.loading = true
      getAppVersionControlPage(this.queryParams).then(response => {
        this.appVersionList = response.data
        this.total = response.total
        this.loading = false
      })
    },

    /** 文件上传前置校验 */
    beforeUpload(file) {
      // 校验文件类型
      const fileName = file.name
      const fileExt = fileName.substring(fileName.lastIndexOf('.') + 1).toLowerCase()
      if (fileExt !== 'wgt' && fileExt !== 'apk') {
        this.$modal.msgError('仅支持上传.wgt/.apk格式的文件！')
        return false
      }
      // 校验文件大小（100MB）
      const isLt100M = file.size / 1024 / 1024 < 100
      if (!isLt100M) {
        this.$modal.msgError('上传文件大小不能超过100MB！')
        return false
      }
      return true
    },

    /**
     * 自定义上传：调用通用直传工具，上传成功后写入 fileId
     */
    handleUploadRequest(options) {
      this.uploading = true
      uploadFileDirectly(options.file, {
        onProgress: percent => options.onProgress({ percent })
      }).then(presign => {
        options.onSuccess(presign)
      }).catch(error => {
        this.uploading = false
        options.onError(error)
        this.$modal.msgError('文件上传失败：' + (error && error.message ? error.message : '请重试'))
      })
    },

    /** 文件上传成功回调 */
    handleFileSuccess(presign) {
      this.uploading = false
      this.form.packageFileId = presign.fileId
      this.fileList = [{
        name: presign.originalFilename,
        url: ''
      }]
      if (this.$refs['form']) {
        this.$refs['form'].validateField('packageFileId')
      }
      this.$modal.msgSuccess('文件上传成功！')
    },

    /** 文件上传失败回调 */
    handleFileError() {
      this.uploading = false
      // 清理失败项，便于重新选择文件
      if (this.$refs['upload']) {
        this.$refs['upload'].clearFiles()
      }
    },

    /** 移除文件时清空文件ID */
    handleFileRemove() {
      this.form.packageFileId = undefined
      this.fileList = []
    },

    // 取消按钮
    cancel() {
      this.open = false
      this.reset()
      // 清空文件上传列表
      this.fileList = []
    },

    // 表单重置
    reset() {
      this.form = {
        id: undefined,
        appId: '__UNI__B40ED08',
        version: undefined,
        packageType: 1,
        packageFileId: undefined,
        updateLog: undefined,
        updateTitle: undefined,
        isForceUpdate: 0,
        remark: undefined
      }
      if (this.$refs['form']) {
        this.$refs['form'].resetFields()
      }
      // 清空文件上传组件
      if (this.$refs['upload']) {
        this.$refs['upload'].clearFiles()
      }
    },

    /** 搜索按钮操作 */
    handleQuery() {
      this.queryParams.pageNum = 1
      this.getList()
    },

    /** 重置按钮操作 */
    resetQuery() {
      this.resetForm('queryForm')
      this.queryParams.appId = undefined
      this.handleQuery()
    },

    // 多选框选中数据
    handleSelectionChange(selection) {
      this.ids = selection.map(item => item.id)
      this.single = selection.length !== 1
      this.multiple = !selection.length
    },

    /** 新增按钮操作 */
    handleAdd() {
      this.reset()
      this.open = true
      this.title = '新增APP版本'
      // 清空文件列表
      this.fileList = []
    },

    /** 修改按钮操作 */
    handleUpdate(row) {
      this.reset()
      const id = row.id || this.ids
      getAppVersionControl(id).then(response => {
        this.form = response.data
        // 回显文件列表（如果有文件ID）
        if (this.form.packageFileId && this.form.fileInfo) {
          this.fileList = [{
            name: this.form.fileInfo.originalFilename,
            url: this.form.fileInfo.fileUrl
          }]
        }else{
          this.fileList = []
        }
        this.open = true
        this.title = '修改APP版本'
      })
    },
    /** 提交按钮 */
    submitForm() {
      if (this.uploading) {
        this.$modal.msgError('文件正在上传中，请稍候')
        return
      }
      this.$refs['form'].validate(valid => {
        if (valid) {
          // 转换强制更新为数字类型
          this.form.isForceUpdate = parseInt(this.form.isForceUpdate)

          if (this.form.id != null) {
            updateAppVersionControl(this.form).then(response => {
              this.$modal.msgSuccess('修改成功')
              this.open = false
              this.getList()
            })
          } else {
            saveAppVersionControl(this.form).then(response => {
              this.$modal.msgSuccess('新增成功')
              this.open = false
              this.getList()
            })
          }
        }
      })
    },

    /** 删除按钮操作 */
    handleDelete(row) {
      const ids = row.id ? [row.id] : this.ids
      this.$modal.confirm('是否确认删除所选APP版本记录？').then(() => {
        return delAppVersionControl(ids)
      }).then(() => {
        this.getList()
        this.$modal.msgSuccess('删除成功')
      }).catch(() => {})
    }
  }
}
</script>

<style scoped lang="scss">
/* 展开行：内容区留白收紧，改为浅灰底 + 白色信息卡片 */
:deep(.el-table__expanded-cell) {
  padding: 12px 16px 16px;
  background-color: var(--el-fill-color-lighter);
}

.expand-panel {
  padding: 14px 18px;
  background-color: #fff;
  border: 1px solid var(--el-border-color-lighter);
  border-left: 3px solid var(--el-color-primary);
  border-radius: 4px;
  box-shadow: 0 1px 2px rgba(0, 0, 0, 0.03);
}

.expand-item {
  display: flex;
  align-items: flex-start;
  gap: 12px;

  & + .expand-item {
    margin-top: 12px;
    padding-top: 12px;
    border-top: 1px dashed var(--el-border-color-lighter);
  }
}

.expand-label {
  display: flex;
  flex: 0 0 84px;
  align-items: center;
  gap: 4px;
  font-size: 13px;
  line-height: 22px;
  color: var(--el-text-color-secondary);

  .el-icon {
    font-size: 14px;
  }
}

.expand-content {
  flex: 1;
  min-width: 0;
  font-size: 13px;
  line-height: 22px;
  color: var(--el-text-color-regular);
  word-break: break-word;
  white-space: pre-wrap;
}

.expand-empty {
  font-size: 13px;
  line-height: 22px;
  color: var(--el-text-color-placeholder);
}

/* 上传拖拽区域默认上下内边距 40px，高度过大，这里收紧为紧凑样式 */
.package-upload {
  :deep(.el-upload-dragger) {
    padding: 16px 0;
  }

  :deep(.el-icon) {
    font-size: 32px;
    color: var(--el-text-color-secondary);
  }

  :deep(.el-upload__text) {
    margin-top: 6px;
    font-size: 13px;
    line-height: 20px;
  }

  :deep(.el-upload__tip) {
    margin-top: 6px;
    line-height: 18px;
  }
}
</style>
