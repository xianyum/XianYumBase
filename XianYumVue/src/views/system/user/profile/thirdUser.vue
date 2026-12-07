<template>
  <div>
    <el-table v-if="showThirdUserList" :data="thirdUserList">
      <el-table-column label="序号" type="index" align="center" width="50" />
      <el-table-column label="绑定账号信息" align="center">
        <template #default="{ row }">
          <div v-if="row.thirdType == 0">QQ</div>
          <div v-if="row.thirdType == 1">支付宝</div>
        </template>
      </el-table-column>
      <el-table-column label="三方用户" align="center" prop="openUserName" />
      <el-table-column label="绑定时间" align="center">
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
            :icon="Close"
            @click="unbindUserThirdRelation(row.id)"
          >解除绑定</el-button>
        </template>
      </el-table-column>
    </el-table>
    <br v-if="isAllUnbindFlag && showThirdUserList">
    <div v-if="isAllUnbindFlag">
      <div>你还可以绑定以下第三方帐号</div>
      <br>
      <span v-if="bindAliFlag" class="other_login_info" @click="bindAli()" title="绑定支付宝"><svg-icon icon-class="zhifubaologin" class-name='icon_style'></svg-icon></span>
      <span v-if="bindQQFlag" class="other_login_info" @click="bindQQ()" title="绑定QQ"><svg-icon icon-class="qqlogin" class-name='icon_style'></svg-icon></span>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { getCurrentUserThirdRelation as getCurrentUserThirdRelationApi, unbindUserThirdRelation as unbindUserThirdRelationApi } from '@/api/system/user'
import { Close } from '@element-plus/icons-vue'
import { parseTime } from '@/utils/ruoyi'
import modal from '@/plugins/modal'

const thirdUserList = ref([])
const isAllUnbindFlag = ref(true)
const bindAliFlag = ref(true)
const bindQQFlag = ref(true)
const showThirdUserList = ref(true)

function unbindUserThirdRelation(id) {
  modal.confirm('确定要解除绑定吗?').then(() => {
    return unbindUserThirdRelationApi(id)
  }).then(() => {
    getCurrentUserThirdRelation()
    modal.msgSuccess('解除绑定成功！')
  }).catch(() => {})
}

function bindAli() {
  let aliUrl = 'https://openauth.alipay.com/oauth2/publicAppAuthorize.htm?app_id=2019110868997443&scope=auth_user&redirect_uri=https%3A%2F%2Fbase.xianyum.cn%2FthirdLogin%3FloginType%3Dalipay%26type%3DbindUser'
  window.location.replace(aliUrl)
}

function bindQQ() {
  let qqUrl = 'https://graph.qq.com/oauth2.0/authorize?response_type=code&client_id=101831000&redirect_uri=https%3A%2F%2Fbase.xianyum.cn%2FthirdLogin%3FloginType%3Dqq%26type%3DbindUser%0A%20%20%20%20%20'
  window.location.replace(qqUrl)
}

function getCurrentUserThirdRelation() {
  getCurrentUserThirdRelationApi().then(result => {
    thirdUserList.value = result.data
    if (thirdUserList.value.length > 0) {
      bindQQFlag.value = !thirdUserList.value.some(item => item.thirdType === 0)
      bindAliFlag.value = !thirdUserList.value.some(item => item.thirdType === 1)
      isAllUnbindFlag.value = bindQQFlag.value || bindAliFlag.value
      showThirdUserList.value = true
    } else {
      showThirdUserList.value = false
      bindQQFlag.value = true
      bindAliFlag.value = true
      isAllUnbindFlag.value = true
    }
  })
}

defineExpose({ getCurrentUserThirdRelation })
</script>
<style rel="stylesheet/scss" lang="scss">
.icon_style {
  font-size: 38px;
  margin-right: 10px;
}
</style>
