import { reactive } from 'vue'
import Dict from './Dict'
import { getDicts } from '@/api/system/dict/data'
import { useDictStore } from '@/store/modules/dict'

const DEFAULT_META = {
  labelField: 'dictLabel',
  valueField: 'dictValue'
}

function searchDictByKey(dictList, key) {
  const item = dictList.find(entry => entry.key === key)
  return item ? item.value : null
}

function createMeta(type) {
  return {
    ...DEFAULT_META,
    type,
    request(dictMeta) {
      const dictStore = useDictStore()
      const cached = searchDictByKey(dictStore.dict, dictMeta.type)
      if (cached) {
        return Promise.resolve(cached)
      }
      return getDicts(dictMeta.type).then(res => {
        dictStore.setDict({ key: dictMeta.type, value: res.data })
        return res.data
      })
    }
  }
}

/**
 * 获取字典数据，替代已移除的 dicts 全局混入
 * 用法：const dict = useDict('sys_normal_disable')
 * 模板：dict.type.sys_normal_disable
 */
export default function useDict(...types) {
  const dict = reactive(new Dict())
  dict.init(types.map(createMeta))
  return dict
}
