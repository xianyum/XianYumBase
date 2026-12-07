<template>
  <div class="app-container">
    <query-form
      v-model="queryParams"
      v-model:show-search="showSearch"
      :fields="queryFields"
      :loading="loading"
      label-width="70px"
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
          v-hasPermi="['sev-drive-records:save']"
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
          v-hasPermi="['ev-drive-records:update']"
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
          v-hasPermi="['ev-drive-records:delete']"
        >删除
        </el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="evDriveList" show-summary :summary-method="summaryMethod"
              @selection-change="handleSelectionChange"
    >
      <el-table-column type="selection" width="55" align="center"/>
      <el-table-column label="序号" type="index" align="center" width="60"/>
      <el-table-column label="驾驶日期" align="center" prop="driveDate" width="180">
        <template #default="{ row }">
          <span>{{ parseTime(row.driveDate, '{y}-{m}-{d}') }}</span>
        </template>
      </el-table-column>
      <!--      <el-table-column label="车牌号" align="center" prop="vehicleNo"/>-->
      <el-table-column label="行驶公里数(km)" align="center" prop="distanceKm"/>
      <el-table-column label="消耗电量(kWh)" align="center" prop="electricityConsumed"/>
      <el-table-column label="每公里电量消耗(kWh/km)" align="center" prop="electricityPerKm"/>
      <el-table-column label="能耗状态" align="center" prop="status">
        <template #default="{ row }">
          <el-tag v-if="row.status === 0" effect="plain" type="success">正常</el-tag>
          <el-tag v-else type="danger" effect="plain">能耗异常</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="事项" align="center" prop="matter">
        <template #default="{ row }">
          <dict-tag :options="dict.type.ev_drive_matter" :value="row.matter"/>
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
            v-hasPermi="['ev-drive-records:update']"
          >修改
          </el-button>
          <el-button
            size="small"
            type="primary"
            link
            :icon="Delete"
            @click="handleDelete(row)"
            v-hasPermi="['ev-drive-records:delete']"
          >删除
          </el-button>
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

    <!-- 添加或修改行驶记录对话框 -->
    <el-dialog :title="title" v-model="open" :width="dialogWidth" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="130px">
        <el-form-item label="驾驶日期" prop="driveDate">
          <el-date-picker
            v-model="form.driveDate"
            type="date"
            placeholder="选择驾驶日期"
            :style="{ width: datePickerWidth }"
          />
        </el-form-item>
        <el-form-item label="行驶公里数(km)" prop="distanceKm">
          <el-input v-model="form.distanceKm" placeholder="请输入行驶公里数(km)"/>
        </el-form-item>
        <el-form-item label="消耗电量(kWh)" prop="electricityConsumed">
          <el-input v-model="form.electricityConsumed" placeholder="请输入消耗电量(kWh)"/>
        </el-form-item>
        <el-form-item label="事项" prop="matter">
          <el-select v-model="form.matter" placeholder="请选择事项" multiple  collapse-tags clearable>
            <el-option
              v-for="dict in dict.type.ev_drive_matter"
              :key="dict.value"
              :label="dict.label"
              :value="dict.value"
            />
          </el-select>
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

<style scoped>
:deep(.el-table__footer-wrapper .cell) {
  white-space: nowrap;
}
</style>

<script setup>
import { computed, onMounted, onUnmounted, ref, useTemplateRef } from 'vue'
import {
  getEvDriveRecordsPage,
  saveEvDriveRecords,
  updateEvDriveRecords,
  delEvDriveRecords,
  getEvDriveRecords
} from '@/api/extension/evDriveRecords'
import useDict from '@/utils/dict/useDict'
import modal from '@/plugins/modal'
import { addDateRange, parseTime } from '@/utils/ruoyi'
import { Plus, Edit, Delete } from '@element-plus/icons-vue'

defineOptions({ name: 'evDriveRecords' })

const dict = useDict('ev_drive_matter')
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
const statusList = [{
  value: 0,
  label: '正常'
  }, {
  value: 1,
  label: '能耗异常'
}]
const dialogWidth = ref('800px') // 默认宽度
const datePickerWidth = ref('100%')
const evDriveList = ref([])
// 弹出层标题
const title = ref('')
// 是否显示弹出层
const open = ref(false)
// 查询参数
const queryParams = ref({
  pageNum: 1,
  pageSize: 10,
  dateRange: [
    parseTime(new Date(new Date().getFullYear(), new Date().getMonth(), 1, 0, 0, 0)),
    parseTime(new Date())
  ],
  status: undefined,
  vehicleNo: undefined,
  matter: undefined
})
const shortcuts = [
  {
    text: '上个月',
    value: () => {
      const end = new Date(); // 当前日期
      const start = new Date();
      console.log(start)
      // 设置上个月的最后一天
      end.setMonth(end.getMonth()); // 上个月
      end.setDate(0); // 上个月的最后一天
      end.setHours(23)
      end.setMinutes(59)
      end.setSeconds(59)
      // 设置上个月的第一天
      start.setMonth(end.getMonth()); // 上个月
      start.setDate(1); // 上个月的1号
      start.setHours(0)
      start.setMinutes(0)
      start.setSeconds(0)
      return [start, end];
    }
  }, {
    text: '近三个月',
    value: () => {
      const end = new Date()
      const start = new Date()
      start.setMonth(start.getMonth() - 3)
      return [start, end]
    }
  }, {
    text: '近半年',
    value: () => {
      const end = new Date()
      const start = new Date()
      start.setMonth(start.getMonth() - 6)
      return [start, end]
    }
  }, {
    text: '今年',
    value: () => {
      const end = new Date()
      const start = new Date()
      start.setMonth(0)  // 今年的1月1日
      start.setDate(1)   // 今年的1月1日
      start.setHours(0)
      start.setMinutes(0)
      start.setSeconds(0)
      return [start, end]
    }
  }, {
    text: '去年',
    value: () => {
      const end = new Date()
      const start = new Date()
      start.setFullYear(start.getFullYear() - 1)  // 去年
      start.setMonth(0)  // 去年的1月1日
      start.setDate(1)   // 去年的1月1日
      start.setHours(0)
      start.setMinutes(0)
      start.setSeconds(0)
      end.setFullYear(end.getFullYear() - 1)  // 去年的12月31日
      end.setMonth(11)   // 去年的12月
      end.setDate(31)    // 去年的12月31日
      end.setHours(23)
      end.setMinutes(59)
      end.setSeconds(59)
      return [start, end]
    }
  }
]
// 表单参数
const form = ref({
  id: undefined,
  vehicleNo: undefined,
  //   driveDate: undefined,
  distanceKm: undefined,
  electricityConsumed: undefined,
  matter: ['10'],
  driveDate: new Date().toISOString().split('T')[0]
})
// 表单汇总数据
const summaryInfo = ref({
  totalDistanceKm: null,
  totalElectricityConsumed: null,
  electricityPerKm: null
})
// 临时存储驾驶日期
const templateDriverDate = ref(undefined)
// 表单校验
const rules = {
  driveDate: [
    { required: true, message: '驾驶日期不能为空', trigger: 'blur' }
  ],
  distanceKm: [
    { required: true, message: '行驶公里数不能为空', trigger: 'blur' }
  ],
  electricityConsumed: [
    { required: true, message: '消耗电量不能为空', trigger: 'blur' }
  ]
}

const queryFields = computed(() => [
  {
    prop: 'dateRange',
    label: '驾驶日期',
    type: 'daterange',
    width: 240,
    valueFormat: 'YYYY-MM-DD HH:mm:ss',
    startPlaceholder: '开始日期',
    endPlaceholder: '结束日期',
    defaultTime: [new Date(2000, 0, 1, 0, 0, 0), new Date(2000, 0, 1, 23, 59, 59)],
    attrs: { shortcuts: shortcuts }
  },
  { prop: 'status', label: '状态', type: 'select', placeholder: '请选择状态', options: statusList },
  { prop: 'matter', label: '事项', type: 'select', placeholder: '请选择事项', multiple: true, options: dict.type.ev_drive_matter }
])

function summaryMethod({ columns, data }) {
  const sums = []
  sums[0] = '-'
  sums[1] = '合计'
  sums[2] = '-'
  sums[3] = summaryInfo.value.totalDistanceKm
  sums[4] = summaryInfo.value.totalElectricityConsumed
  sums[5] = summaryInfo.value.electricityPerKm
  sums[6] = '-'
  return sums
}

function adjustDialogWidth() {
  // 根据屏幕宽度调整对话框宽度
  const screenWidth = window.innerWidth
  if (screenWidth <= 768) { // 手机屏幕
    dialogWidth.value = '90%'  // 让宽度占据90%的屏幕宽度
  } else {
    dialogWidth.value = '800px'  // 大屏幕的默认宽度
  }
}

/** 查询客户端管理列表 */
function getList() {
  loading.value = true
  getEvDriveRecordsPage(addDateRange(queryParams.value, queryParams.value.dateRange)).then(response => {
    evDriveList.value = response.data
    summaryInfo.value = response.otherInfo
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
  // 确保 formRef 在执行时已正确引用
  if (formRef.value) {
    formRef.value.resetFields();
  }
  form.value = {
    id: undefined,
    vehicleNo: undefined,
    //   driveDate: undefined,
    distanceKm: undefined,
    electricityConsumed: undefined,
    matter: ['10'],
    driveDate: new Date().toISOString().split('T')[0]
  }
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

/** 重置按钮操作 */
function resetQuery() {
  queryParams.value.dateRange = [
    parseTime(new Date(new Date().getFullYear(), new Date().getMonth(), 1, 0, 0, 0)),
    parseTime(new Date())
  ]
  queryParams.value.status = undefined
  handleQuery()
}

// 多选框选中数据
function handleSelectionChange(selection) {
  ids.value = selection.map(item => item.id)
  single.value = selection.length !== 1
  multiple.value = !selection.length
}

/** 新增按钮操作 */
function handleAdd() {
  reset()
  open.value = true
  title.value = '添加车辆行驶记录'
  if(!templateDriverDate.value){
    form.value.driveDate = new Date().toISOString().split('T')[0]
  }else{
    form.value.driveDate = templateDriverDate.value
  }
}

/** 修改按钮操作 */
function handleUpdate(row) {
  reset()
  const id = row.id || ids.value
  getEvDriveRecords(id).then(response => {
    form.value = response.data
    open.value = true
    title.value = '修改车辆行驶记录'
  })
}

/** 提交按钮 */
function submitForm() {
  formRef.value.validate(valid => {
    if (valid) {
      if (form.value.id != null) {
        updateEvDriveRecords(form.value).then(response => {
          modal.msgSuccess('修改成功')
          open.value = false
          getList()
          templateDriverDate.value = form.value.driveDate
        })
      } else {
        saveEvDriveRecords(form.value).then(response => {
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
  const deleteIds = row.id ? [row.id] : ids.value
  modal.confirm('是否确认删除车辆行驶记录？').then(function() {
    return delEvDriveRecords(deleteIds)
  }).then(() => {
    getList()
    modal.msgSuccess('删除成功')
  }).catch(() => {
  })
}

onMounted(() => {
  adjustDialogWidth()
  window.addEventListener('resize', adjustDialogWidth) // 响应式处理
})

onUnmounted(() => {
  window.removeEventListener('resize', adjustDialogWidth)
})

getList()
</script>
