<script setup>
import {computed,ref} from 'vue'
import {onLoad,onUnload} from '@dcloudio/uni-app'
import {auth,loginRedirect,request,session} from '../../api'

const mode=ref('LOGIN'),binding=ref(false),next=ref('')
const phone=ref(''),code=ref(''),password=ref('')
const username=ref(''),displayName=ref('')
const enabled=ref(false),loading=ref(true),busy=ref(false),remaining=ref(0)
const validPhone=computed(()=>/^1[3-9][0-9]{9}$/.test(phone.value))
let timer
function select(value) {
 mode.value=value
 code.value=''
 password.value=''
}
async function send() {
 if(busy.value||remaining.value||!validPhone.value||(binding.value&&!password.value))return
 busy.value=true
 try {
  const result=binding.value
   ?await request('/me/sms/code','POST',{phone:phone.value,currentPassword:password.value})
   :await request('/auth/sms/code','POST',{phone:phone.value,purpose:mode.value})
  uni.showToast({title:result.message,icon:'none'})
  remaining.value=60
  clearInterval(timer)
  timer=setInterval(()=>{if(--remaining.value<=0)clearInterval(timer)},1000)
 } catch {} finally {busy.value=false}
}
async function submit() {
 if(busy.value||!validPhone.value||!/^\d{6}$/.test(code.value))return
 busy.value=true
 try {
  const base={phone:phone.value,code:code.value}
  if(binding.value) {
   await request('/me/sms/phone','PUT',{...base,currentPassword:password.value})
   uni.showToast({title:'手机号已绑定',icon:'none'})
   uni.navigateBack()
  } else if(mode.value==='RESET') {
   await request('/auth/sms/reset','POST',{...base,newPassword:password.value})
   uni.showToast({title:'密码已更新，请重新登录',icon:'none'})
   uni.redirectTo({url:'/pages/login/index'})
  } else if(mode.value==='REGISTER') {
   await request('/auth/sms/register','POST',{...base,username:username.value,displayName:displayName.value,password:password.value})
   uni.showToast({title:'注册成功，请登录',icon:'none'})
   uni.redirectTo({url:'/pages/login/index'})
  } else {
   const data=await request('/auth/sms/login','POST',base)
   if(data.user.role!=='PARTICIPANT'){uni.showToast({title:'教师和管理员请在网站端登录',icon:'none'});return}
   session(data)
   if(next.value)uni.redirectTo({url:next.value})
   else uni.switchTab({url:'/pages/mine/index'})
  }
 } catch {} finally {busy.value=false}
}
onLoad(async options=>{
 binding.value=options.bind==='1'
 next.value=loginRedirect(options.redirect)
 if(binding.value&&!auth.token){uni.redirectTo({url:'/pages/login/index'});return}
 try{enabled.value=(await request('/auth/sms','GET',undefined,{silent:true})).enabled}
 catch{}finally{loading.value=false}
})
onUnload(()=>clearInterval(timer))
</script>

<template>
 <view class="page">
  <view class="title">{{binding?'验证绑定手机号':'短信验证'}}</view>
  <view v-if="loading" class="state">正在检查短信服务…</view>
  <view v-else-if="!enabled" class="state">当前服务未启用短信验证。</view>
  <view v-else class="panel gap">
   <view v-if="!binding" class="row sms-modes"><button :class="{primary:mode==='LOGIN'}" :disabled="busy" @click="select('LOGIN')">验证码登录</button><button :class="{primary:mode==='RESET'}" :disabled="busy" @click="select('RESET')">找回密码</button><button :class="{primary:mode==='REGISTER'}" :disabled="busy" @click="select('REGISTER')">手机号注册</button></view>
   <view class="field"><text class="label">手机号</text><input v-model.trim="phone" type="number" maxlength="11"/></view>
   <template v-if="mode==='REGISTER'">
    <view class="field"><text class="label">登录账号</text><input v-model.trim="username" maxlength="24"/></view>
    <view class="field"><text class="label">显示名称</text><input v-model.trim="displayName" maxlength="30"/></view>
   </template>
   <view v-if="binding||mode!=='LOGIN'" class="field"><text class="label">{{binding?'当前密码':'新密码'}}</text><input v-model="password" password maxlength="72"/></view>
   <view class="field"><text class="label">六位验证码</text><input v-model.trim="code" type="number" maxlength="6"/></view>
   <view class="row gap">
    <button :disabled="busy||!!remaining||!validPhone||(binding&&!password)" @click="send">{{remaining?remaining+' 秒后可重试':'获取验证码'}}</button>
    <button class="primary" :disabled="busy||!validPhone||code.length!==6||(binding&&!password)||(mode!=='LOGIN'&&password.length<8)||(mode==='REGISTER'&&(!username||!displayName))" @click="submit">{{binding?'确认绑定':mode==='RESET'?'更新密码':mode==='REGISTER'?'注册':'登录'}}</button>
   </view>
  </view>
 </view>
</template>

<style scoped>.sms-modes{flex-wrap:wrap}</style>
