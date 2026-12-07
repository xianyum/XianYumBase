<template>
  <div class="app-container">
    <el-row :gutter="20">
      <el-col :span="6" :xs="24">
        <el-card class="box-card">
          <template #header>
            <div class="clearfix">
              <span>个人信息</span>
            </div>
          </template>
          <div>
            <div class="text-center">
              <userAvatar />
            </div>
            <ul class="list-group list-group-striped">
              <li class="list-group-item">
                <svg-icon icon-class="user" />
                用户账号
                <div class="pull-right">{{ user.username }}</div>
              </li>
              <li class="list-group-item">
                <svg-icon icon-class="people" />
                用户名称
                <div class="pull-right">{{ user.nickName }}</div>
              </li>
              <li class="list-group-item">
                <svg-icon icon-class="peoples" />
                用户角色
                <div class="pull-right">{{ user.groupRoleName }}</div>
              </li>
              <li class="list-group-item">
                <svg-icon icon-class="phone" />
                手机号码
                <div class="pull-right">{{ user.mobile }}</div>
              </li>
              <li class="list-group-item">
                <svg-icon icon-class="email" />
                用户邮箱
                <div class="pull-right">{{ user.email }}</div>
              </li>
              <li class="list-group-item">
                <svg-icon icon-class="date" />
                创建日期
                <div class="pull-right">{{ parseTime(user.createTime) }}</div>
              </li>
            </ul>
          </div>
        </el-card>
      </el-col>
      <el-col :span="18" :xs="24">
        <el-card>
          <template #header>
            <div class="clearfix">
              <span>基本资料</span>
            </div>
          </template>
          <el-tabs @tab-click="clickTabPane" v-model="activeTab">
            <el-tab-pane label="基本资料" name="userinfo">
              <userInfo :user="user" />
            </el-tab-pane>
            <el-tab-pane label="修改密码" name="resetPwd">
              <resetPwd />
            </el-tab-pane>
            <el-tab-pane label="三方账户" name="thirdUser" >
              <thirdUser ref="thirdUserRef" />
            </el-tab-pane>
          </el-tabs>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { nextTick, onMounted, ref, useTemplateRef } from 'vue'
import { useRoute } from 'vue-router'
import userAvatar from './userAvatar'
import userInfo from './userInfo'
import resetPwd from './resetPwd'
import thirdUser from './thirdUser'
import { getUserProfile } from '@/api/system/user'
import modal from '@/plugins/modal'
import { parseTime } from '@/utils/ruoyi'

defineOptions({ name: 'Profile' })

const route = useRoute()
const thirdUserRef = useTemplateRef('thirdUserRef')

const user = ref({})
const activeTab = ref('userinfo')

function clickTabPane(tab) {
  if (tab.index == 2) {
    thirdUserRef.value.getCurrentUserThirdRelation()
  }
}

function getUser() {
  getUserProfile().then(response => {
    user.value = response.data
  })
}

onMounted(() => {
  const paramActiveTab = route.params.activeTab
  const successMsg = route.params.successMsg
  const errorMsg = route.params.errorMsg
  if (successMsg) {
    modal.msgSuccess(successMsg)
  }
  if (errorMsg) {
    modal.msgError(errorMsg)
  }
  if (paramActiveTab) {
    activeTab.value = route.params.activeTab
    // 使用 nextTick 确保在 DOM 更新后调用方法
    nextTick(() => {
      if (activeTab.value === 'thirdUser') {
        thirdUserRef.value.getCurrentUserThirdRelation()
      }
    })
  }
})

getUser()
</script>
