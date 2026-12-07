<template>
  <div>
    <el-card style="width:100%; clear:both;">
      <template #header>
        <div class="clearfix">
          <span> {{ dataForm.messageTitle }}</span>
        </div>
      </template>
      <el-form>
        <template v-for="(item,index) in messageContentListForm" :key="index">
          <el-form-item  :label=item.label>
            {{ item.value }}
          </el-form-item>
        </template>
      </el-form>
    </el-card>
    <el-divider><el-button type="primary" link @click="clickMore">{{clickMoreText}}</el-button></el-divider>

    <el-card v-if="showMoreInfo" style="width:100%; clear:both;">
      <template #header>
        <div class="clearfix">
          <span>消息详情</span>
        </div>
      </template>
      <div>
        <el-form :model="dataForm">
          <el-form-item label="MID：">
            {{ dataForm.id }}
          </el-form-item>
          <el-form-item label="消息标题：">
            {{ dataForm.messageTitle }}
          </el-form-item>
          <el-form-item label="消息编码：">
            {{ dataForm.messageCode }}
          </el-form-item>
          <el-form-item label="消息类型：">
            {{ formatMessageType(dataForm.messageType) }}
          </el-form-item>
          <el-form-item label="发送时间：">
            {{ parseTime(dataForm.createTime) }}
          </el-form-item>
          <el-form-item label="跳转URL：" v-show="messageContent.formUrl != '' && messageContent.formUrl != null">
            <el-link type="success" :underline="false" :href="messageContent.formUrl" target="_blank">{{messageContent.formUrl}}</el-link>
          </el-form-item>
        </el-form>
      </div>
    </el-card>

    <el-card v-if="showMoreInfo" style="width:100%; clear:both;">
      <template #header>
        <div class="clearfix">
          <span>消息内容</span>
        </div>
      </template>
      <div>
        <json-viewer
          :value="messageContent" :expand-depth=5
          copyable
          boxed
          sort></json-viewer>
      </div>
    </el-card>

    <el-card v-if="showMoreInfo" style="width:100%; clear:both;">
      <template #header>
        <div class="clearfix">
          <span>推送结果</span>
        </div>
      </template>
      <div>
        <json-viewer
          :value="messageResponse" :expand-depth=5
          copyable
          boxed
          sort></json-viewer>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRoute } from 'vue-router'
import { JsonViewer } from 'vue3-json-viewer';
import 'vue3-json-viewer/dist/vue3-json-viewer.css';
import {getMessageDetailInfo} from '@/api/message/message';
import { getPublicSystemConstant } from '@/api/common/systemConstant'
import { parseTime } from '@/utils/ruoyi'

const route = useRoute()

const clickMoreText = ref('查看详情')
const showMoreInfo = ref(false)
const messageContentListForm = ref([])
const messageAccountTypeList = ref([])
const dataForm = ref({
  messageId: ''
})
const messageContent = ref('')
const messageResponse = ref('')

function clickMore() {
  if(showMoreInfo.value){
    showMoreInfo.value = false
    clickMoreText.value = "查看详情"
  }else{
    showMoreInfo.value = true
    clickMoreText.value = "隐藏详情"
  }
}

function formatMessageType(type) {
  if (!type) {
    return ''
  }
  let name = type
  messageAccountTypeList.value.filter(function (item) {
    if (item.code === type) {
      name = item.name
    }
  })
  return name
}

function getMessageAccountTypeList() {
  getPublicSystemConstant('message_account_type').then(res => {
    messageAccountTypeList.value = JSON.parse(res.data.constantValue)
  });
}

function getDataList() {
  getMessageDetailInfo(dataForm.value.messageId).then(res => {
    dataForm.value = res.data
    messageContent.value = JSON.parse(res.data.messageContent)
    messageContentListForm.value = messageContent.value.messageContents
    try {
      messageResponse.value = JSON.parse(res.data.messageResponse)
    } catch {
      messageResponse.value = res.data.messageResponse
    }
  })
}

dataForm.value.messageId = route.query.messageId
console.log(dataForm.value.messageId)
getMessageAccountTypeList()
getDataList()
</script>

<style scoped>

</style>
