<template>
  <div class="app-container mc-page">
    <div class="mc-note">
      投递记录用于查看各渠道的实际发送结果，可按渠道和状态筛选发送失败的消息并重试。当前功能尚未上线，本页暂为占位。
    </div>

    <el-card class="mc-card" shadow="never">
      <template #header>
        <div class="mc-card-header">
          <span>投递记录</span>
          <el-tag size="small" type="info">暂未开放</el-tag>
        </div>
      </template>
      <el-empty description="投递记录暂未开放，敬请期待">
        <template #image>
          <el-icon :size="54" color="#c0c4cc"><Van /></el-icon>
        </template>
      </el-empty>
    </el-card>
  </div>
</template>

<script setup>
import { Van } from '@element-plus/icons-vue'

defineOptions({ name: 'MessageCenterDelivery' })
</script>

<style lang="scss" scoped>
@use "@/assets/styles/message-center.scss" as *;
</style>
