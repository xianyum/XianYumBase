<template>
  <el-tooltip placement="top" effect="dark" popper-class="mc-help-tooltip">
    <template #content>
      <div class="mc-help-content">
        <p v-for="(line, index) in lines" :key="index">{{ line }}</p>
      </div>
    </template>
    <el-icon class="mc-help-icon"><QuestionFilled /></el-icon>
  </el-tooltip>
</template>

<script setup>
import { computed } from 'vue'
import { QuestionFilled } from '@element-plus/icons-vue'

const props = defineProps({
  content: {
    type: [String, Array],
    default: ''
  }
})

const lines = computed(() => (Array.isArray(props.content) ? props.content : [props.content]))
</script>

<style lang="scss">
.mc-help-icon {
  margin-left: 4px;
  color: #c2c8d2;
  font-size: 13px;
  vertical-align: -1px;
  cursor: help;
}

.mc-help-content {
  max-width: 300px;
  line-height: 1.7;

  p {
    margin: 0;
  }

  p + p {
    margin-top: 4px;
  }
}

.el-popper.is-dark.mc-help-tooltip {
  max-width: 320px;
  padding: 10px 12px;
}
</style>
