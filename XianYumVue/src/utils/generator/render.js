import { h, resolveComponent } from 'vue'
import { Plus, Upload } from '@element-plus/icons-vue'
import { makeMap } from '@/utils/index'

// 参考https://github.com/vuejs/vue/blob/v2.6.10/src/platforms/web/server/util.js
const isAttr = makeMap(
  'accept,accept-charset,accesskey,action,align,alt,async,autocomplete,'
  + 'autofocus,autoplay,autosave,bgcolor,border,buffered,challenge,charset,'
  + 'checked,cite,class,code,codebase,color,cols,colspan,content,http-equiv,'
  + 'name,contenteditable,contextmenu,controls,coords,data,datetime,default,'
  + 'defer,dir,dirname,disabled,download,draggable,dropzone,enctype,method,for,'
  + 'form,formaction,headers,height,hidden,high,href,hreflang,http-equiv,'
  + 'icon,id,ismap,itemprop,keytype,kind,label,lang,language,list,loop,low,'
  + 'manifest,max,maxlength,media,method,GET,POST,min,multiple,email,file,'
  + 'muted,name,novalidate,open,optimum,pattern,ping,placeholder,poster,'
  + 'preload,radiogroup,readonly,rel,required,reversed,rows,rowspan,sandbox,'
  + 'scope,scoped,seamless,selected,shape,size,type,text,password,sizes,span,'
  + 'spellcheck,src,srcdoc,srclang,srcset,start,step,style,summary,tabindex,'
  + 'target,title,type,usemap,value,width,wrap'
)

function vModel(self, dataObject, defaultValue) {
  dataObject.props.modelValue = defaultValue

  dataObject.on['onUpdate:modelValue'] = val => {
    self.$emit('update:modelValue', val)
  }
}

const componentChild = {
  'el-button': {
    default(h, conf, key) {
      return conf[key]
    },
  },
  'el-input': {
    prepend(h, conf, key) {
      return { slot: 'prepend', content: conf[key] }
    },
    append(h, conf, key) {
      return { slot: 'append', content: conf[key] }
    }
  },
  'el-select': {
    options(h, conf, key) {
      return conf.options.map(item => h(resolveComponent('el-option'), {
        label: item.label,
        value: item.value,
        disabled: item.disabled
      }))
    }
  },
  'el-radio-group': {
    options(h, conf, key) {
      const tag = conf.optionType === 'button' ? 'el-radio-button' : 'el-radio'
      return conf.options.map(item => {
        const props = { value: item.value }
        if (conf.optionType !== 'button') props.border = conf.border
        return h(resolveComponent(tag), props, () => item.label)
      })
    }
  },
  'el-checkbox-group': {
    options(h, conf, key) {
      const tag = conf.optionType === 'button' ? 'el-checkbox-button' : 'el-checkbox'
      return conf.options.map(item => {
        const props = { value: item.value }
        if (conf.optionType !== 'button') props.border = conf.border
        return h(resolveComponent(tag), props, () => item.label)
      })
    }
  },
  'el-upload': {
    'list-type': (h, conf, key) => {
      const children = []
      const slots = {}
      if (conf['list-type'] === 'picture-card') {
        children.push(h(resolveComponent('el-icon'), null, () => h(Plus)))
      } else {
        children.push(h(resolveComponent('el-button'), { size: 'small', type: 'primary', icon: Upload }, () => conf.buttonText))
      }
      if (conf.showTip) {
        slots.tip = () => h('div', { class: 'el-upload__tip' }, `只能上传不超过 ${conf.fileSize}${conf.sizeUnit} 的${conf.accept}文件`)
      }
      return { children, slots }
    }
  }
}

export default {
  render() {
    const dataObject = {
      attrs: {},
      props: {},
      on: {},
      style: {}
    }
    const confClone = JSON.parse(JSON.stringify(this.conf))
    const children = []
    const slots = {}

    const childObjs = componentChild[confClone.tag]
    if (childObjs) {
      Object.keys(childObjs).forEach(key => {
        const childFunc = childObjs[key]
        if (confClone[key]) {
          const child = childFunc(h, confClone, key)
          if (Array.isArray(child)) {
            children.push(...child)
          } else if (child && child.slot) {
            slots[child.slot] = () => child.content
          } else if (child && (child.children || child.slots)) {
            if (child.children) children.push(...child.children)
            if (child.slots) Object.assign(slots, child.slots)
          } else {
            children.push(child)
          }
        }
      })
    }

    Object.keys(confClone).forEach(key => {
      const val = confClone[key]
      if (key === 'vModel') {
        vModel(this, dataObject, confClone.defaultValue)
      } else if (dataObject[key]) {
        dataObject[key] = val
      } else if (!isAttr(key)) {
        dataObject.props[key] = val
      } else {
        dataObject.attrs[key] = val
      }
    })

    const props = {
      ...dataObject.attrs,
      ...dataObject.props,
      ...dataObject.on,
      style: dataObject.style
    }

    if (Object.keys(slots).length) {
      if (children.length) slots.default = () => children
      return h(this.conf.tag, props, slots)
    }
    return h(this.conf.tag, props, children)
  },
  props: ['conf']
}
