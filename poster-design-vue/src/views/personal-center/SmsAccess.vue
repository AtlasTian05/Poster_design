<script setup>
import {computed,onMounted,onUnmounted,ref} from 'vue'
import {useRoute,useRouter} from 'vue-router'
import api,{notify,session} from '@/utils/request'
import {accountRoles} from '@/utils/roles'

const route=useRoute(),router=useRouter()
const binding=computed(()=>!!route.meta.bindPhone)
const mode=ref('LOGIN'),phone=ref(''),code=ref(''),password=ref(''),enabled=ref(false)
const username=ref(''),displayName=ref('')
const loading=ref(true),busy=ref(false),remaining=ref(0)
const validPhone=computed(()=>/^1[3-9][0-9]{9}$/.test(phone.value))
let timer
function cooldown() {
  remaining.value=60
  clearInterval(timer)
  timer=setInterval(()=>{if(--remaining.value<=0)clearInterval(timer)},1000)
}
async function send() {
  if (busy.value||remaining.value||!validPhone.value||(binding.value&&!password.value)) return
  busy.value=true
  try {
    const result=binding.value
      ?await api.post('/me/sms/code',{phone:phone.value,currentPassword:password.value})
      :await api.post('/auth/sms/code',{phone:phone.value,purpose:mode.value})
    notify(result.message)
    cooldown()
  } catch {} finally {busy.value=false}
}
async function submit() {
  if(busy.value||!validPhone.value||!/^\d{6}$/.test(code.value))return
  busy.value=true
  try {
    const base={phone:phone.value,code:code.value}
    if(binding.value){
      await api.put('/me/sms/phone',{...base,currentPassword:password.value})
      notify('手机号已绑定')
      await router.replace('/profile')
    } else if(mode.value==='RESET'){
      await api.post('/auth/sms/reset',{...base,newPassword:password.value})
      notify('密码已更新，请重新登录')
      await router.replace('/login')
    } else if(mode.value==='REGISTER'){
      await api.post('/auth/sms/register',{...base,username:username.value,displayName:displayName.value,password:password.value})
      notify('注册成功，请登录')
      await router.replace('/login')
    } else {
      const data=await api.post('/auth/sms/login',base)
      session(data)
      const next=route.query.redirect
      let destination=accountRoles[data.user.role].home
      if(typeof next==='string'&&next.startsWith('/')&&!next.startsWith('//')){
        const targetRole=router.resolve(next).meta.role
        if(!targetRole||targetRole===data.user.role)destination=next
      }
      await router.replace(destination)
    }
  } catch {} finally {busy.value=false}
}
onMounted(async()=>{
  try{enabled.value=(await api.get('/auth/sms',{silent:true})).enabled}
  catch{}finally{loading.value=false}
})
onUnmounted(()=>clearInterval(timer))
</script>

<template>
 <section class="page workspace">
  <div class="workspace-heading"><h1>{{binding?'验证绑定手机号':'短信验证'}}</h1><RouterLink class="button" :to="binding?'/profile':'/login'">返回</RouterLink></div>
  <div v-if="loading" class="loading-state">正在检查短信服务…</div>
  <div v-else-if="!enabled" class="empty-state">当前服务未启用短信验证。</div>
  <form v-else class="sms-form" @submit.prevent="submit">
   <div v-if="!binding" class="category-tabs">
    <button type="button" :class="{active:mode==='LOGIN'}" :disabled="busy" @click="mode='LOGIN';code='';password=''">验证码登录</button>
    <button type="button" :class="{active:mode==='RESET'}" :disabled="busy" @click="mode='RESET';code='';password=''">找回密码</button>
    <button type="button" :class="{active:mode==='REGISTER'}" :disabled="busy" @click="mode='REGISTER';code='';password=''">学生注册</button>
   </div>
   <label>手机号<input v-model.trim="phone" type="tel" inputmode="numeric" pattern="1[3-9][0-9]{9}" maxlength="11" required></label>
   <template v-if="mode==='REGISTER'">
    <label>登录账号<input v-model.trim="username" autocomplete="username" pattern="[a-zA-Z0-9_]{4,24}" maxlength="24" required></label>
    <label>显示名称<input v-model.trim="displayName" maxlength="30" required></label>
   </template>
   <label v-if="binding||mode!=='LOGIN'">{{binding?'当前密码':'新密码'}}<input v-model="password" type="password" :autocomplete="binding?'current-password':'new-password'" :minlength="binding?1:8" maxlength="72" required></label>
   <label>六位验证码<input v-model.trim="code" autocomplete="one-time-code" inputmode="numeric" pattern="[0-9]{6}" maxlength="6" required></label>
   <div class="inline-actions">
    <button class="button" type="button" :disabled="busy||!!remaining||!validPhone||(binding&&!password)" @click="send">{{remaining?remaining+' 秒后可重试':'获取验证码'}}</button>
    <button class="button primary" :disabled="busy">{{binding?'确认绑定':mode==='RESET'?'更新密码':mode==='REGISTER'?'注册':'登录'}}</button>
   </div>
  </form>
 </section>
</template>

<style scoped>.sms-form{max-width:520px;display:grid;gap:18px;padding:24px;border:1px solid var(--line)}.sms-form label{display:grid;gap:6px}</style>
