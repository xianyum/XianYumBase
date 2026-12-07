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
    >
      <template #actions>
        <el-button type="success" :icon="Shop" size="small" @click="clickShop">号卡店铺</el-button>
      </template>
    </query-form>

    <el-table v-loading="loading" :data="dataList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="商品ID" width="80" align="center" prop="productID" />
      <el-table-column label="商品主图" align="center" prop="mainPic" >
        <template #default="{ row }">
          <el-image
            style="width: 100px; height: 100px"
            :src="row.mainPic"
            :preview-src-list="getPicList(row)"
            ></el-image>
        </template>
      </el-table-column>
      <el-table-column label="商品名称" align="center" prop="productName" >
        <template #default="{ row }">
          <div>{{row.productName}}</div>
          <div style="color: #7b00ff">年龄：{{row.age1}}-{{row.age2}}周岁 </div>
        </template>
      </el-table-column>
      <el-table-column label="运营商" align="center" prop="operator" />
      <el-table-column label="归属地" align="center" prop="area" />
      <el-table-column label="佣金" align="center" prop="sPrice" >
        <template #default="{ row }">
          <div v-if="row.sprice >= 100" style="color: #ff00b7">￥{{row.sprice}}</div>
          <div v-else >￥{{row.sprice}}</div>
        </template>
      </el-table-column>
      <el-table-column label="备注" align="center" prop="remark" >
        <template #default="{ row }">
          <div>{{row.remark}}</div>
          <div style="color: #FF0000">结算规则：{{row.rule}}</div>
        </template>
      </el-table-column>
      <el-table-column label="禁发区域" align="center" prop="disableArea" :show-overflow-tooltip="true" />
      <el-table-column label="添加时间" align="center" prop="startTime" width="180">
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
            :icon="Share"
            @click="goMyUrl(row)"
          >专属链接</el-button>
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
import { getHaoKaLotPage } from "@/api/monitor/haoKaLot.js";
import { parseTime } from '@/utils/ruoyi'
import { Shop, Share } from '@element-plus/icons-vue';

defineOptions({ name: 'JobLog' })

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
const dataList = ref([])
// 日期范围
const dateRange = ref([])
// 查询参数
const queryParams = ref({
  pageNum: 1,
  pageSize: 10,
  productName: undefined,
  operator: undefined
})
const operatorList = [
  {
    code: '移动'
  },
  {
    code: '电信'
  }, {
    code: '联通'
  }, {
    code: '广电'
  }
]

const queryFields = computed(() => [
  { prop: 'productName', label: '商品名称', placeholder: '请输入商品名称', width: 200 },
  { prop: 'operator', label: '运营商', type: 'select', placeholder: '请选择运营商', width: 200, options: operatorList, labelKey: 'code', valueKey: 'code' }
])

function clickShop(){
  const w = window.open("about:blank");
  w.location.href = 'https://haokawx.lot-ml.com/Product/Shop/134856'
}

function getPicList(row){
  let picList = []
  picList.push(row.mainPic)
  if(row.littlepicture){
    let littlePics = row.littlepicture.split('|')
    littlePics.forEach(item => {
      if(item && item != ''){
        picList.push(item)
      }
    })
  }
  return picList;
}

function goMyUrl(row){
  let url = `https://haokawx.lot-ml.com/h5order/index?pudID=${row.productID}&userid=${row.userID}`;
  const w = window.open("about:blank");
  w.location.href = url
}

/** 查询调度日志列表 */
function getList() {
  loading.value = true;
  getHaoKaLotPage(queryParams.value).then(response => {
      dataList.value = response.data;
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

getList();
</script>
