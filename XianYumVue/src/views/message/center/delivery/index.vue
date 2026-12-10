<template>
  <div class="app-container mc-page">
    <div class="mc-note">
      投递记录依赖 B4 渠道外发与投递落库（<code>msg_delivery</code>），后端接口尚未交付。本页为菜单占位，
      待 B4 完成后接入列表、筛选、重试与静默期补投。
    </div>

    <el-card class="mc-card" shadow="never">
      <template #header>
        <div class="mc-card-header">
          <span>投递记录</span>
          <el-tag size="small" type="info">暂缓 · 依赖 B4</el-tag>
        </div>
      </template>
      <el-empty description="投递记录暂未开放（依赖 B4 渠道外发与投递接口）">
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
@use '../center.scss' as *;
</style>
