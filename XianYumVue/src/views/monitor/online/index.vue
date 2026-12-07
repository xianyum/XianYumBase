<template>
  <div class="app-container">
    <query-form
      v-model="queryParams"
      :fields="queryFields"
      :loading="loading"
      label-width="68px"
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
          @click="handleForceLogout"
          v-hasPermi="['monitor:online:exit']"
        >批量强退</el-button>
      </el-col>
    </el-row>

    <el-table v-loading="loading" :data="list" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="会话编号" align="center" prop="token" :show-overflow-tooltip="true" />
      <el-table-column label="登录账号" align="center" prop="username" :show-overflow-tooltip="true" />
      <el-table-column label="登录ip" align="center" prop="ipaddr" :show-overflow-tooltip="true" />
      <el-table-column label="登录地点" align="center" prop="loginLocation" :show-overflow-tooltip="true" />
      <el-table-column label="登录来源" align="center" prop="loginType" >
        <template v-slot="scope">
          <dict-tag :options="dict.type.sys_user_login_type" :value="scope.row.loginType"/>
        </template>
      </el-table-column>
      <el-table-column label="浏览器" align="center" prop="browser" />
      <el-table-column label="操作系统" align="center" prop="os" />
      <el-table-column label="剩余时间" align="center" prop="expireStr" />
      <el-table-column label="登录时间" align="center" prop="loginTime" width="180">
        <template v-slot="scope">
          <span>{{ parseTime(scope.row.loginTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
        <template v-slot="scope">
          <el-button
            size="small"
            type="primary"
            link
            :icon="Delete"
            @click="handleForceLogout(scope.row)"
            v-hasPermi="['monitor:online:exit']"
          >强退</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination v-show="total>0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" @pagination="getList"/>
  </div>
</template>

<script>
import { list, forceLogout } from "@/api/monitor/online";
import { Delete } from '@element-plus/icons-vue';

export default {
  name: "Online",
  dicts: ['sys_user_login_type'],
  data() {
    return {
      Delete,
      // 非多个禁用
      multiple: true,
      // 选中数组
      tokenList: [],
      // 遮罩层
      loading: true,
      // 总条数
      total: 0,
      // 表格数据
      list: [],
      // 查询参数
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        username: undefined
      }
    };
  },
  created() {
    this.getList();
  },
  computed: {
    queryFields() {
      return [
        { prop: 'username', label: '账号', placeholder: '请输入账号' }
      ]
    }
  },
  methods: {
    // 多选框选中数据
    handleSelectionChange(selection) {
      this.tokenList = selection.map(item => item.token)
      this.multiple = !selection.length
    },
    /** 查询登录日志列表 */
    getList() {
      this.loading = true;
      list(this.queryParams).then(response => {
        this.list = response.data;
        this.total = response.total;
        this.loading = false;
      });
    },
    /** 搜索按钮操作 */
    handleQuery() {
      this.pageNum = 1;
      this.getList();
    },
    /** 重置按钮操作 */
    resetQuery() {
      this.handleQuery();
    },
    /** 强退按钮操作 */
    handleForceLogout(row) {
      let tokenLists = row.token? [row.token]: this.tokenList;
      this.$modal.confirm('确定要进行踢出操作吗?"').then(function() {
        return forceLogout(tokenLists);
      }).then(() => {
        this.getList();
        this.$modal.msgSuccess("强退成功");
      }).catch(() => {});
    }
  }
};
</script>

