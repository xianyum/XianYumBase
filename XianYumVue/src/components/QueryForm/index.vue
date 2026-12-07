<template>
  <el-form
    v-show="showSearch"
    ref="formRef"
    :model="model"
    :label-width="labelWidth"
    :size="size"
    :inline="true"
    class="query-form"
    @submit.prevent
  >
    <el-form-item
      v-for="field in visibleFields"
      :key="field.prop"
      :label="field.label"
      :prop="field.prop"
    >
      <!-- 自定义字段：通过 #field-字段名 插槽覆盖 -->
      <slot :name="`field-${field.prop}`" :field="field" :model="model">
        <!-- 文本输入 -->
        <el-input
          v-if="fieldType(field) === 'input'"
          v-model="model[field.prop]"
          :placeholder="field.placeholder || `请输入${field.label || ''}`"
          clearable
          :style="fieldStyle(field)"
          v-bind="field.attrs"
          @keyup.enter="handleSearch"
        />
        <!-- 下拉选择 -->
        <el-select
          v-else-if="fieldType(field) === 'select'"
          v-model="model[field.prop]"
          :placeholder="field.placeholder || `请选择${field.label || ''}`"
          clearable
          :multiple="!!field.multiple"
          :collapse-tags="!!field.multiple"
          :style="fieldStyle(field)"
          v-bind="field.attrs"
        >
          <el-option
            v-for="option in normalizeOptions(field)"
            :key="option.value"
            :label="option.label"
            :value="option.value"
            :disabled="option.disabled"
          />
        </el-select>
        <!-- 日期类 -->
        <el-date-picker
          v-else-if="isDateField(field)"
          v-model="model[field.prop]"
          :type="fieldType(field)"
          :style="fieldStyle(field)"
          v-bind="dateAttrs(field)"
        />
        <!-- 未知类型兜底为文本输入 -->
        <el-input
          v-else
          v-model="model[field.prop]"
          :placeholder="field.placeholder || `请输入${field.label || ''}`"
          clearable
          :style="fieldStyle(field)"
          v-bind="field.attrs"
          @keyup.enter="handleSearch"
        />
      </slot>
    </el-form-item>

    <el-form-item class="query-form__actions">
      <el-button type="primary" :icon="Search" :loading="loading" @click="handleSearch">
        {{ searchText }}
      </el-button>
      <el-button v-if="showReset" :icon="Refresh" @click="handleReset">
        {{ resetText }}
      </el-button>
      <slot name="actions" :model="model" />
    </el-form-item>
  </el-form>
</template>

<script setup>
import { computed } from 'vue'
import { Search, Refresh } from '@element-plus/icons-vue'

defineOptions({ name: 'QueryForm' })

const props = defineProps({
  // 查询字段配置
  fields: {
    type: Array,
    required: true
  },
  // 表单尺寸，与全局保持一致
  size: {
    type: String,
    default: 'small'
  },
  // 标签宽度，未设置时由 Element Plus 自动计算
  labelWidth: {
    type: [String, Number],
    default: undefined
  },
  // 搜索按钮加载状态
  loading: {
    type: Boolean,
    default: false
  },
  searchText: {
    type: String,
    default: '搜索'
  },
  resetText: {
    type: String,
    default: '重置'
  },
  showReset: {
    type: Boolean,
    default: true
  },
  // 输入框默认宽度，字段配置 width 可覆盖，传 null 则使用 Element 默认尺寸
  inputWidth: {
    type: [String, Number],
    default: 150
  },
  // 下拉框默认宽度，字段配置 width 可覆盖，传 null 则使用 Element 默认尺寸
  selectWidth: {
    type: [String, Number],
    default: 130
  }
})

const emit = defineEmits(['query', 'reset'])

// 查询参数对象，父组件通过 v-model 双向绑定
const model = defineModel({
  type: Object,
  default: () => ({})
})

// 搜索区显示/隐藏，配合 RightToolbar 使用
const showSearch = defineModel('showSearch', {
  type: Boolean,
  default: true
})

const visibleFields = computed(() => props.fields.filter(field => field.visible !== false))

// 记录字段初始值，未配置 defaultValue 的字段重置时还原为初始值
const initialValues = props.fields.reduce((values, field) => {
  if (field.prop) {
    values[field.prop] = cloneValue(model.value[field.prop])
  }
  return values
}, {})

const DATE_TYPES = ['date', 'daterange', 'datetimerange', 'month', 'monthrange', 'year']

function cloneValue(value) {
  if (Array.isArray(value)) {
    return [...value]
  }
  if (value && typeof value === 'object') {
    return { ...value }
  }
  return value
}

function fieldType(field) {
  return field.type || 'input'
}

function isDateField(field) {
  return DATE_TYPES.includes(fieldType(field))
}

function defaultWidth(field) {
  const type = fieldType(field)
  if (type === 'input') {
    return props.inputWidth
  }
  if (type === 'select') {
    return props.selectWidth
  }
  return undefined
}

function fieldStyle(field) {
  // 字段显式配置 width 优先，传 null 表示跟随 Element 默认尺寸
  const width = field.width !== undefined ? field.width : defaultWidth(field)
  if (width === undefined || width === null || width === '') {
    return undefined
  }
  return {
    width: typeof width === 'number' ? `${width}px` : width
  }
}

// 支持普通 { label, value } 以及字典 { dictLabel, dictValue } 两种数据格式
function normalizeOptions(field) {
  return (field.options || []).map(option => ({
    label: option[field.labelKey || 'label'] ?? option.dictLabel,
    value: option[field.valueKey || 'value'] ?? option.dictValue,
    disabled: option.disabled
  }))
}

function dateAttrs(field) {
  const type = fieldType(field)
  const isRange = type.endsWith('range')
  return {
    valueFormat: field.valueFormat || (type.includes('time') ? 'YYYY-MM-DD HH:mm:ss' : 'YYYY-MM-DD'),
    rangeSeparator: '-',
    startPlaceholder: field.startPlaceholder || '开始日期',
    endPlaceholder: field.endPlaceholder || '结束日期',
    ...(isRange && field.defaultTime ? { defaultTime: field.defaultTime } : {}),
    ...field.attrs
  }
}

function handleSearch() {
  emit('query')
}

function handleReset() {
  props.fields.forEach(field => {
    if (!field.prop) {
      return
    }
    const value = field.defaultValue !== undefined ? field.defaultValue : initialValues[field.prop]
    model.value[field.prop] = cloneValue(value)
  })
  emit('reset')
}

defineExpose({
  search: handleSearch,
  reset: handleReset
})
</script>
