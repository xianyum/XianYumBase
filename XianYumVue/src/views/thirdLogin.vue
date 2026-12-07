<template>
  <div></div>
</template>


<script setup>
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { aliLogin as aliLoginApi, qqLogin as qqLoginApi } from '@/api/login'
import { qqBindUserRequest, aliBindUserRequest } from '@/api/system/user'
import { useUserStore } from '@/store/modules/user'

defineOptions({ name: 'thirdLogin' })

const route = useRoute()
const router = useRouter()

const form = ref({
  authCode: ''
})

function aliBindUser() {
  aliBindUserRequest(form.value).then(res => {
    router.push({ name: 'Profile', params: { 'activeTab': 'thirdUser', 'successMsg': '绑定支付宝账号成功！' } })
  }).catch(error => {
    router.push({ name: 'Profile', params: { 'activeTab': 'thirdUser', 'errorMsg': error.msg } })
  })
}

function qqBindUser() {
  qqBindUserRequest(form.value).then(res => {
    router.push({ name: 'Profile', params: { 'activeTab': 'thirdUser', 'successMsg': '绑定QQ账号成功！' } })
  }).catch(error => {
    router.push({ name: 'Profile', params: { 'activeTab': 'thirdUser', 'errorMsg': error.msg } })
  })
}

// 支付宝登录
function aliLogin() {
  aliLoginApi(form.value).then(res => {
    useUserStore().ThirdLogin(res).then(() => {
      router.push({ path: '/' }).catch(() => {})
    }).catch(() => {
    })
  }).catch(error => {
    location.href = '/index'
  })
}

// QQ登录
function qqLogin() {
  qqLoginApi(form.value).then(res => {
    useUserStore().ThirdLogin(res).then(() => {
      router.push({ path: '/' }).catch(() => {})
    }).catch(() => {
    })
  }).catch(error => {
    location.href = '/index'
  })
}

const loginType = route.query.loginType
// 判断类型，主要区分是登录还是绑定用户操作
const type = route.query.type
if (type) {
  if (loginType == 'alipay') {
    // 支付宝授权后返回auth_code
    form.value.authCode = route.query.auth_code
    aliBindUser()
  } else if (loginType == 'qq') {
    // qq授权后返回code
    form.value.authCode = route.query.code
    qqBindUser()
  } else {
    location.href = '/index'
  }
} else {
  if (loginType == 'alipay') {
    // 支付宝授权后返回auth_code
    form.value.authCode = route.query.auth_code
    aliLogin()
  } else if (loginType == 'qq') {
    // qq授权后返回code
    form.value.authCode = route.query.code
    qqLogin()
  } else {
    location.href = '/index'
  }
}
</script>
