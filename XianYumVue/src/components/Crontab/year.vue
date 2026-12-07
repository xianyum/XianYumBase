<template>
  <el-form size="small">
    <el-form-item>
      <el-radio :label="1" v-model='radioValue'>
        不填，允许的通配符[, - * /]
      </el-radio>
    </el-form-item>

    <el-form-item>
      <el-radio :label="2" v-model='radioValue'>
        每年
      </el-radio>
    </el-form-item>

    <el-form-item>
      <el-radio :label="3" v-model='radioValue'>
        周期从
        <el-input-number v-model='cycle01' :min='fullYear' :max="2098" /> -
        <el-input-number v-model='cycle02' :min="cycle01 ? cycle01 + 1 : fullYear + 1" :max="2099" />
      </el-radio>
    </el-form-item>

    <el-form-item>
      <el-radio :label="4" v-model='radioValue'>
        从
        <el-input-number v-model='average01' :min='fullYear' :max="2098"/> 年开始，每
        <el-input-number v-model='average02' :min="1" :max="2099 - average01 || fullYear" /> 年执行一次
      </el-radio>

    </el-form-item>

    <el-form-item>
      <el-radio :label="5" v-model='radioValue'>
        指定
        <el-select clearable v-model="checkboxList" placeholder="可多选" multiple>
          <el-option v-for="item in 9" :key="item" :value="item - 1 + fullYear" :label="item -1 + fullYear" />
        </el-select>
      </el-radio>
    </el-form-item>
  </el-form>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'

defineOptions({ name: 'crontab-year' })

const props = defineProps({
  check: Function,
  month: String,
  cron: Object
})

const emit = defineEmits(['update'])

const fullYear = ref(0)
const radioValue = ref(1)
const cycle01 = ref(0)
const cycle02 = ref(0)
const average01 = ref(0)
const average02 = ref(1)
const checkboxList = ref([])
const checkNum = props.check

// 计算两个周期值
const cycleTotal = computed(() => {
  const cycleStart = checkNum(cycle01.value, fullYear.value, 2098)
  const cycleEnd = checkNum(cycle02.value, cycleStart ? cycleStart + 1 : fullYear.value + 1, 2099)
  return cycleStart + '-' + cycleEnd
})

// 计算平均用到的值
const averageTotal = computed(() => {
  const averageStart = checkNum(average01.value, fullYear.value, 2098)
  const averageStep = checkNum(average02.value, 1, 2099 - averageStart || fullYear.value)
  return averageStart + '/' + averageStep
})

// 计算勾选的checkbox值合集
const checkboxString = computed(() => {
  const str = checkboxList.value.join()
  return str
})

// 单选按钮值变化时
function radioChange() {
  switch (radioValue.value) {
    case 1:
      emit('update', 'year', '')
      break
    case 2:
      emit('update', 'year', '*')
      break
    case 3:
      emit('update', 'year', cycleTotal.value)
      break
    case 4:
      emit('update', 'year', averageTotal.value)
      break
    case 5:
      emit('update', 'year', checkboxString.value)
      break
  }
}

// 周期两个值变化时
function cycleChange() {
  if (radioValue.value == '3') {
    emit('update', 'year', cycleTotal.value)
  }
}

// 平均两个值变化时
function averageChange() {
  if (radioValue.value == '4') {
    emit('update', 'year', averageTotal.value)
  }
}

// checkbox值变化时
function checkboxChange() {
  if (radioValue.value == '5') {
    emit('update', 'year', checkboxString.value)
  }
}

watch(radioValue, radioChange)
watch(cycleTotal, cycleChange)
watch(averageTotal, averageChange)
watch(checkboxString, checkboxChange)

onMounted(() => {
  // 仅获取当前年份
  fullYear.value = Number(new Date().getFullYear())
  cycle01.value = fullYear.value
  average01.value = fullYear.value
})

defineExpose({
  radioValue,
  fullYear,
  cycle01,
  cycle02,
  average01,
  average02,
  checkboxList
})
</script>
