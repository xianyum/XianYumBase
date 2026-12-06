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

<script>
import { JsonViewer } from 'vue3-json-viewer';
import 'vue3-json-viewer/dist/vue3-json-viewer.css';
import {getMessageDetailInfo} from '@/api/message/message';

export default {
  data() {
    return {
      clickMoreText: '查看详情',
      showMoreInfo: false,
      messageContentListForm: [],
      messageAccountTypeList: [],
      dataForm: {
        messageId: ''
      },
      messageContent: '',
      messageResponse: ''
    }
  },
  components: { JsonViewer },
  created() {
    this.dataForm.messageId = this.$route.query.messageId
    console.log(this.dataForm.messageId)
    this.getMessageAccountTypeList()
    this.getDataList()
  },
  methods: {
    clickMore(){
      if(this.showMoreInfo){
        this.showMoreInfo = false
        this.clickMoreText = "查看详情"
      }else{
        this.showMoreInfo = true
        this.clickMoreText = "隐藏详情"
      }
    },
    formatMessageType(type) {
      if (!type) {
        return ''
      }
      let name = type
      this.messageAccountTypeList.filter(function (item) {
        if (item.code === type) {
          name = item.name
        }
      })
      return name
    },
    getMessageAccountTypeList() {
      this.getPublicSystemConstant('message_account_type').then(res => {
        this.messageAccountTypeList = JSON.parse(res.data.constantValue)
      });
    },
    getDataList() {
      getMessageDetailInfo(this.dataForm.messageId).then(res => {
        this.dataForm = res.data
        this.messageContent = JSON.parse(res.data.messageContent)
        this.messageContentListForm = this.messageContent.messageContents
        try {
          this.messageResponse = JSON.parse(res.data.messageResponse)
        } catch {
          this.messageResponse = res.data.messageResponse
        }
      })
    }
  }
}
</script>

<style scoped>

</style>
