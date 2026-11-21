<script setup>
import {ref,computed} from 'vue'
import {useRouter,useRoute} from 'vue-router'
import api,{session,notify} from '@/utils/request'
const router=useRouter(),route=useRoute(),register=ref(false),busy=ref(false),showPassword=ref(false),error=ref('')
const username=ref(''),password=ref(''),displayName=ref('')
const visual=computed(()=>register.value?'/images/auth-studio.webp':'/images/auth-fluid.webp')
function switchMode(value){register.value=value;error.value='';showPassword.value=false}
async function submit(){
 if(busy.value)return
 busy.value=true;error.value=''
 try{
  if(register.value){await api.post('/auth/register',{username:username.value.trim(),password:password.value,displayName:displayName.value.trim()},{silent:true});notify('注册成功，请登录');switchMode(false);return}
  const data=await api.post('/auth/login',{username:username.value.trim(),password:password.value},{silent:true});session(data)
  const dest=typeof route.query.redirect==='string'&&route.query.redirect.startsWith('/')&&!route.query.redirect.startsWith('//')?route.query.redirect:data.user.role==='ADMIN'?'/admin':data.user.role==='JUDGE'?'/judge':'/mine'
  await router.push(dest)
 }catch(e){error.value=e.response?.data?.message||'暂时无法连接，请稍后重试'}finally{busy.value=false}
}
</script>
<template>
<section class="auth-screen">
 <div class="auth-layout">
  <aside :class="['auth-visual',{registering:register}]" aria-hidden="true">
   <img :src="visual" alt="" class="auth-photo">
  </aside>
  <div class="auth-card">
   <div class="auth-card-top"><RouterLink to="/" class="auth-back"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M19 12H5m6-6-6 6 6 6"/></svg>返回发现</RouterLink></div>
   <div class="auth-card-content">
    <div class="auth-small-brand"><span class="auth-brand-symbol" aria-hidden="true">形</span><span>见形<span>海报竞赛</span></span></div>
    <h2>{{register?'注册账号':'登录账号'}}</h2>
    <form class="auth-fields" @submit.prevent="submit">
     <label for="username"><span>账号</span><div class="auth-input-wrap"><svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="12" cy="8" r="3.5"/><path d="M5 21v-3a7 7 0 0 1 14 0v3"/></svg><input id="username" v-model="username" name="username" autocomplete="username" required :pattern="register?'[a-zA-Z0-9_]{4,24}':undefined" maxlength="24" placeholder="输入账号"></div></label>
     <label v-if="register" for="displayName"><span>显示名称</span><div class="auth-input-wrap"><svg viewBox="0 0 24 24" aria-hidden="true"><rect x="3" y="5" width="18" height="14" rx="3"/><path d="M7 10h10M7 14h6"/></svg><input id="displayName" v-model="displayName" name="displayName" required maxlength="30" autocomplete="nickname" placeholder="输入显示名称"></div></label>
     <label for="password"><span>密码</span><div class="auth-input-wrap"><svg viewBox="0 0 24 24" aria-hidden="true"><rect x="5" y="10" width="14" height="11" rx="3"/><path d="M8 10V7a4 4 0 0 1 8 0v3"/><circle cx="12" cy="15" r="1"/></svg><input id="password" v-model="password" name="password" :type="showPassword?'text':'password'" :autocomplete="register?'new-password':'current-password'" :minlength="register?8:1" maxlength="72" required :placeholder="register?'设置至少 8 位密码':'输入密码'"><button class="password-toggle" type="button" :aria-label="showPassword?'隐藏密码':'显示密码'" @click="showPassword=!showPassword"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M2 12s4-7 10-7 10 7 10 7-4 7-10 7S2 12 2 12Z"/><circle cx="12" cy="12" r="3"/><path v-if="!showPassword" d="m3 3 18 18"/></svg></button></div></label>
     <p v-if="register" class="auth-field-help">账号使用 4—24 位字母、数字或下划线。</p>
     <div v-if="error" class="auth-inline-error" role="alert"><span aria-hidden="true">!</span>{{error}}</div>
     <button :disabled="busy" type="submit" class="auth-submit"><span>{{busy?'正在处理…':register?'创建账号':'登录'}}</span><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 12h16m-6-6 6 6-6 6"/></svg></button>
    </form>
    <p class="auth-switch-line">{{register?'已经有账号？':'还没有账号？'}}<button :disabled="busy" type="button" @click="switchMode(!register)">{{register?'返回登录':'立即注册'}}<span aria-hidden="true">↗</span></button></p>
   </div>
   <div class="auth-card-footer">© {{new Date().getFullYear()}} 见形</div>
  </div>
 </div>
</section>
</template>
