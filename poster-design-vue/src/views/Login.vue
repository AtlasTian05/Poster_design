<script setup>
import {ref,computed,onMounted} from 'vue'
import {useRouter,useRoute} from 'vue-router'
import api,{session,notify} from '@/utils/request'
import {accountRoles,signedInDestination} from '@/utils/roles'
const router=useRouter(),route=useRoute(),register=ref(false),busy=ref(false),showPassword=ref(false),error=ref('')
const username=ref(''),password=ref(''),displayName=ref('')
const roleChoices=Object.entries(accountRoles)
const redirect=computed(()=>{
 const path=route.query.redirect
 return typeof path==='string'&&path.startsWith('/')&&!path.startsWith('//')?path:''
})
const selectedRole=ref(redirect.value?router.resolve(redirect.value).meta.role||'PARTICIPANT':'PARTICIPANT')
const dragPosition=ref(null)
const rolePosition=computed(()=>register.value?0:dragPosition.value??roleChoices.findIndex(([role])=>role===selectedRole.value))
let gesture=null
const sms=ref(false)
onMounted(async()=>{try{sms.value=(await api.get('/auth/sms',{silent:true})).enabled}catch{}})
const visual=computed(()=>register.value?'/images/auth-studio.webp':'/images/auth-fluid.webp')
function switchMode(value){register.value=value;error.value='';showPassword.value=false;stopDrag()}
function startDrag(event){
 if(register.value||busy.value||!event.isPrimary||event.button!==0)return
 gesture={id:event.pointerId,start:event.clientX}
}
function moveDrag(event){
 if(gesture?.id!==event.pointerId||busy.value)return
 if(dragPosition.value===null&&Math.abs(event.clientX-gesture.start)<6)return
 const track=event.currentTarget
 if(!track.hasPointerCapture(event.pointerId))track.setPointerCapture(event.pointerId)
 const {left,width}=track.getBoundingClientRect()
 const position=((event.clientX-left)/width)*roleChoices.length-.5
 dragPosition.value=Math.max(0,Math.min(roleChoices.length-1,position))
}
function finishDrag(event){
 if(gesture?.id!==event.pointerId)return
 if(dragPosition.value!==null&&!busy.value){
  selectedRole.value=roleChoices[Math.round(dragPosition.value)][0]
  error.value=''
 }
 stopDrag()
}
function stopDrag(){gesture=null;dragPosition.value=null}
async function submit(){
 if(busy.value)return
 busy.value=true;error.value=''
 let dest
 try{
  if(register.value){await api.post('/auth/register',{username:username.value.trim(),password:password.value,displayName:displayName.value.trim()},{silent:true});notify('注册成功，请登录');selectedRole.value='PARTICIPANT';switchMode(false);return}
  const data=await api.post('/auth/login',{username:username.value.trim(),password:password.value},{silent:true})
  const role=data?.user?.role
  if(!data?.token||!Object.hasOwn(accountRoles,role)){error.value='登录服务返回异常，请刷新页面后重试。';return}
  if(selectedRole.value!==role){error.value=`该账号的身份为${accountRoles[role].label}。`;return}
  session(data)
  dest=signedInDestination(router,role,redirect.value)
 }catch(e){error.value=e.response?.data?.message||'登录服务暂不可用，请稍后再次点击登录。'}finally{busy.value=false}
 if(dest)await router.replace(dest).catch(()=>{})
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
     <fieldset class="auth-roles">
      <legend>{{register?'注册身份':'登录身份'}}</legend>
      <div v-if="register" class="auth-role-options fixed" style="--role-position:0">
       <span v-for="([role,info]) in roleChoices" :key="role" :class="['auth-role-label',{current:role==='PARTICIPANT'}]">{{info.label}}</span>
      </div>
      <div v-else class="auth-role-options" :class="{dragging:dragPosition!==null}" :style="{'--role-position':rolePosition}"
        @pointerdown="startDrag" @pointermove="moveDrag" @pointerup="finishDrag" @pointercancel="stopDrag"
        @pointerleave="dragPosition===null&&stopDrag()" @lostpointercapture.self="stopDrag">
       <label v-for="([role,info],index) in roleChoices" :key="role">
        <input v-model="selectedRole" type="radio" name="role" :value="role" :disabled="busy" @change="error=''">
        <span :class="['auth-role-label',{current:Math.round(rolePosition)===index}]">{{info.label}}</span>
       </label>
      </div>
     </fieldset>
     <label for="username"><span>账号</span><div class="auth-input-wrap"><svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="12" cy="8" r="3.5"/><path d="M5 21v-3a7 7 0 0 1 14 0v3"/></svg><input id="username" v-model="username" name="username" autocomplete="username" required :pattern="register?'[a-zA-Z0-9_]{4,24}':undefined" maxlength="24" :placeholder="register?'4—24 位字母、数字或下划线':'输入账号'"></div></label>
     <label v-if="register" for="displayName"><span>显示名称</span><div class="auth-input-wrap"><svg viewBox="0 0 24 24" aria-hidden="true"><rect x="3" y="5" width="18" height="14" rx="3"/><path d="M7 10h10M7 14h6"/></svg><input id="displayName" v-model="displayName" name="displayName" required maxlength="30" autocomplete="nickname" placeholder="输入显示名称"></div></label>
     <label for="password"><span>密码</span><div class="auth-input-wrap"><svg viewBox="0 0 24 24" aria-hidden="true"><rect x="5" y="10" width="14" height="11" rx="3"/><path d="M8 10V7a4 4 0 0 1 8 0v3"/><circle cx="12" cy="15" r="1"/></svg><input id="password" v-model="password" name="password" :type="showPassword?'text':'password'" :autocomplete="register?'new-password':'current-password'" :minlength="register?8:1" maxlength="72" required :placeholder="register?'设置至少 8 位密码':'输入密码'"><button class="password-toggle" type="button" :aria-label="showPassword?'隐藏密码':'显示密码'" @click="showPassword=!showPassword"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M2 12s4-7 10-7 10 7 10 7-4 7-10 7S2 12 2 12Z"/><circle cx="12" cy="12" r="3"/><path v-if="!showPassword" d="m3 3 18 18"/></svg></button></div></label>
     <div v-if="error" class="auth-inline-error" role="alert"><span aria-hidden="true">!</span>{{error}}</div>
     <button :disabled="busy" type="submit" class="auth-submit"><span>{{busy?'正在处理…':register?'创建账号':'登录'}}</span><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 12h16m-6-6 6 6-6 6"/></svg></button>
    </form>
    <p class="auth-switch-line">{{register?'已经有账号？':'还没有账号？'}}<button :disabled="busy" type="button" @click="switchMode(!register)">{{register?'返回登录':'立即注册'}}<span aria-hidden="true">↗</span></button></p>
    <p v-if="sms&&!register" class="auth-switch-line"><RouterLink :to="{path:'/sms',query:{redirect:route.query.redirect}}">验证码登录或找回密码</RouterLink></p>
   </div>
   <div class="auth-card-footer">© {{new Date().getFullYear()}} 见形</div>
  </div>
 </div>
</section>
</template>

<style scoped>
.auth-roles{margin:0;padding:0;min-width:0;border:0}
.auth-roles legend{margin-bottom:10px;font-size:14px;font-weight:600}
.auth-role-options{position:relative;isolation:isolate;display:grid;grid-template-columns:repeat(3,minmax(0,1fr));padding:4px;border:1px solid var(--line);border-radius:11px;background:var(--bg);touch-action:pan-y;user-select:none}
.auth-role-options::before{content:'';position:absolute;inset:4px auto 4px 4px;width:calc((100% - 8px)/3);border-radius:7px;background:var(--surface);box-shadow:0 1px 5px #142c4f24;transform:translateX(calc(var(--role-position)*100%));transition:transform .24s cubic-bezier(.2,.8,.2,1);pointer-events:none}
.auth-role-options.dragging::before{transition:none}
.auth-role-options label{position:relative;cursor:pointer}
.auth-role-options input[type=radio]{position:absolute;inset:0;width:100%;height:100%;margin:0;opacity:0;cursor:pointer}
.auth-role-label{position:relative;display:grid;place-items:center;min-height:42px;border-radius:7px;color:var(--muted);font-size:14px;font-weight:600;pointer-events:none}
.auth-role-label.current{color:var(--accent)}
.auth-role-options label:hover .auth-role-label{color:var(--accent)}
.auth-role-options input:focus-visible+.auth-role-label{outline:2px solid var(--accent);outline-offset:-3px}
.auth-role-options.fixed .auth-role-label:not(.current){opacity:.55}
</style>
