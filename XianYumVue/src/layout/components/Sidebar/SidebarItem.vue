<template>
  <div v-if="!item.hidden">
    <template v-if="hasOneShowingChild(item.children,item) && (!onlyOneChild.children||onlyOneChild.noShowingChildren)&&!item.alwaysShow">
      <app-link v-if="onlyOneChild.meta" :to="resolvePath(onlyOneChild.path, onlyOneChild.query)">
        <el-menu-item :index="resolvePath(onlyOneChild.path)" :class="{'submenu-title-noDropdown':!isNest}">
          <item :icon="onlyOneChild.meta.icon||(item.meta&&item.meta.icon)" :title="onlyOneChild.meta.title" />
        </el-menu-item>
      </app-link>
    </template>

    <el-sub-menu v-else ref="subMenu" :index="resolvePath(item.path)">
      <template #title>
        <item v-if="item.meta" :icon="item.meta && item.meta.icon" :title="item.meta.title" />
      </template>
      <sidebar-item
        v-for="(child, index) in item.children"
        :key="child.path + index"
        :is-nest="true"
        :item="child"
        :base-path="resolvePath(child.path)"
        class="nest-menu"
      />
    </el-sub-menu>
  </div>
</template>

<script setup>
import { onMounted, ref, useTemplateRef } from 'vue'
import path from '@/utils/path'
import { isExternal } from '@/utils/validate'
import { useAppStore } from '@/store/modules/app'
import Item from './Item'
import AppLink from './Link'

defineOptions({ name: 'SidebarItem' })

const props = defineProps({
  // route object
  item: {
    type: Object,
    required: true
  },
  isNest: {
    type: Boolean,
    default: false
  },
  basePath: {
    type: String,
    default: ''
  }
})

const onlyOneChild = ref(null)
const subMenuRef = useTemplateRef('subMenu')

onMounted(() => {
  // In order to fix the click on menu on the ios device will trigger the mouseleave bug
  fixBugIniOS()
})

function fixBugIniOS() {
  const $subMenu = subMenuRef.value
  if ($subMenu) {
    const handleMouseleave = $subMenu.handleMouseleave
    if (typeof handleMouseleave !== 'function') {
      return
    }
    $subMenu.handleMouseleave = (e) => {
      if (useAppStore().device === 'mobile') {
        return
      }
      handleMouseleave(e)
    }
  }
}

function hasOneShowingChild(children = [], parent) {
  if (!children) {
    children = []
  }
  const showingChildren = children.filter(item => {
    if (item.hidden) {
      return false
    }
    // Temp set(will be used if only has one showing child)
    onlyOneChild.value = item
    return true
  })

  // When there is only one child router, the child router is displayed by default
  if (showingChildren.length === 1) {
    return true
  }

  // Show parent if there are no child router to display
  if (showingChildren.length === 0) {
    onlyOneChild.value = { ... parent, path: '', noShowingChildren: true }
    return true
  }

  return false
}

function resolvePath(routePath, routeQuery) {
  if (isExternal(routePath)) {
    return routePath
  }
  if (isExternal(props.basePath)) {
    return props.basePath
  }
  if (routeQuery) {
    let query = JSON.parse(routeQuery)
    return { path: path.resolve(props.basePath, routePath), query: query }
  }
  return path.resolve(props.basePath, routePath)
}
</script>
