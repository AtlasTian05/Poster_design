<script setup>
import {computed,ref} from 'vue'
import {onLoad,onReady,onResize} from '@dcloudio/uni-app'
import {completeLogin,loginRedirect,request,roleLabels} from '../../api'
const returnTo=ref(''),sms=ref(false)
onLoad(async o=>{
 returnTo.value=loginRedirect(o.redirect)
 try{sms.value=(await request('/auth/sms','GET',undefined,{silent:true})).enabled}catch{}
})
const mode=ref('login'),username=ref(''),password=ref(''),name=ref(''),busy=ref(false),showPassword=ref(false)
const roles=[{id:'PARTICIPANT',area:'组队投稿'},{id:'JUDGE',area:'作品评审'},{id:'ADMIN',area:'赛事管理'}]
const roleIndex=ref(0),dragPosition=ref(null)
const sliderPosition=computed(()=>dragPosition.value??roleIndex.value)
const selectedRole=computed(()=>roles[roleIndex.value])
let trackWidth=0,gesture=null,ignoreClickUntil=0
const bounded=value=>Math.max(0,Math.min(roles.length-1,value))
function measure(){uni.createSelectorQuery().select('.mobile-auth-roles').boundingClientRect(rect=>{if(rect?.width)trackWidth=rect.width}).exec()}
onReady(measure);onResize(measure)
function switchMode(value){mode.value=value;showPassword.value=false;roleIndex.value=0}
function selectRole(index){if(!busy.value&&mode.value==='login'&&Date.now()>=ignoreClickUntil)roleIndex.value=bounded(index)}
function point(event){return event.touches?.[0]??event.changedTouches?.[0]??event}
function dragStart(event){
 if(busy.value||mode.value!=='login'||event.touches?.length>1||(event.button!=null&&event.button!==0))return
 const {clientX,pageX,clientY,pageY}=point(event)
 gesture={x:clientX??pageX,y:clientY??pageY}
}
function dragMove(event){
 if(!gesture||!trackWidth)return
 const {clientX,pageX,clientY,pageY}=point(event)
 const dx=(clientX??pageX)-gesture.x,dy=(clientY??pageY)-gesture.y
 if(dragPosition.value===null){
  if(Math.abs(dy)>8&&Math.abs(dy)>Math.abs(dx)){gesture=null;return}
  if(Math.abs(dx)<8)return
 }
 dragPosition.value=bounded(roleIndex.value+dx/(trackWidth/roles.length))
}
function dragEnd(event){
 dragMove(event)
 if(dragPosition.value!==null){
  roleIndex.value=Math.round(dragPosition.value)
  ignoreClickUntil=Date.now()+250
 }
 dragCancel()
}
function dragCancel(){gesture=null;dragPosition.value=null}
async function submit(){
 if(busy.value)return
 if(!username.value||!password.value||(mode.value==='register'&&!name.value)){uni.showToast({title:'请填写完整信息',icon:'none'});return}
 if(mode.value==='register'&&(!/^[a-zA-Z0-9_]{4,24}$/.test(username.value)||password.value.length<8)){uni.showToast({title:'账号需为4—24位字母、数字或下划线，密码至少8位',icon:'none'});return}
 busy.value=true
 try{
  if(mode.value==='register'){await request('/auth/register','POST',{username:username.value.trim(),password:password.value,displayName:name.value.trim()});switchMode('login');uni.showToast({title:'注册成功，请登录',icon:'none'});return}
  const data=await request('/auth/login','POST',{username:username.value.trim(),password:password.value})
  const role=data?.user?.role
  if(Object.prototype.hasOwnProperty.call(roleLabels,role)&&role!==selectedRole.value.id){uni.showToast({title:`该账号的身份为${roleLabels[role]}`,icon:'none'});return}
  completeLogin(data,returnTo.value)
 }catch{}finally{busy.value=false}
}
</script>
<template>
 <view class="auth-mobile">
  <view class="art-header">
   <image class="art-image" src="/static/auth-fluid.webp" mode="aspectFill"/>
  </view>
  <view class="auth-sheet">
   <view class="auth-heading"><view class="auth-brand">见形 · 海报竞赛</view><view class="auth-title">{{mode==='login'?'登录账号':'注册账号'}}</view></view>
   <view class="mobile-auth-roles" role="radiogroup" aria-label="登录身份"
     @touchstart="dragStart" @touchmove="dragMove" @touchend="dragEnd" @touchcancel="dragCancel"
     @mousedown="dragStart" @mousemove="dragMove" @mouseup="dragEnd" @mouseleave="dragCancel">
    <view class="role-slider" :class="{dragging:dragPosition!==null}" :style="{transform:`translateX(${sliderPosition*100}%)`}" aria-hidden="true" />
    <button v-for="(role,index) in roles" :key="role.id" class="mobile-role" :class="{current:roleIndex===index}"
      role="radio" :aria-checked="roleIndex===index" :disabled="busy||(mode==='register'&&index!==0)" @click="selectRole(index)"
      @keydown.left.prevent="selectRole(index-1)" @keydown.right.prevent="selectRole(index+1)">
     <text>{{roleLabels[role.id]}}</text><text>{{role.area}}</text>
    </button>
   </view>
   <view class="auth-field"><text class="label">账号</text><view class="input-box"><text class="field-mark">ID</text><input v-model="username" maxlength="24" :placeholder="mode==='register'?'4—24 位字母、数字或下划线':'输入账号'" confirm-type="next"/></view></view>
   <view v-if="mode==='register'" class="auth-field"><text class="label">显示名称</text><view class="input-box"><text class="field-mark">名</text><input v-model="name" maxlength="30" placeholder="输入显示名称"/></view></view>
   <view class="auth-field"><text class="label">密码</text><view class="input-box"><text class="field-mark">＊</text><input v-model="password" :password="!showPassword" maxlength="72" :placeholder="mode==='login'?'输入密码':'设置至少 8 位密码'" confirm-type="done" @confirm="submit"/><button class="visibility" @click="showPassword=!showPassword">{{showPassword?'隐藏':'显示'}}</button></view></view>
   <button class="auth-primary" :disabled="busy" @click="submit"><text>{{busy?'正在处理…':mode==='login'?'登录':'创建账号'}}</text><text aria-hidden="true">→</text></button>
   <view class="switch-row"><text>{{mode==='login'?'还没有账号？':'已经有账号？'}}</text><button :disabled="busy" @click="switchMode(mode==='login'?'register':'login')">{{mode==='login'?'立即注册 ↗':'返回登录 ↗'}}</button></view>
   <view v-if="sms&&mode==='login'" class="switch-row"><navigator :url="'/pages/sms/index?redirect='+encodeURIComponent(returnTo)">验证码登录或找回密码</navigator></view>
  </view>
 </view>
</template>
<style scoped>
.auth-mobile button::after{border:0}
.auth-mobile{background:var(--surface);min-height:calc(100vh - var(--window-top,0px));padding-bottom:env(safe-area-inset-bottom)}
.art-header{height:280rpx;position:relative;background:var(--ink);overflow:hidden}
.art-image{width:100%;height:100%}
.auth-sheet{background:var(--surface);padding:40rpx 40rpx 48rpx}
.auth-heading{margin-bottom:38rpx}.auth-brand{color:var(--muted);font-size:26rpx;margin-bottom:18rpx}.auth-title{font-size:46rpx;font-weight:700;line-height:1.4}
.mobile-auth-roles{position:relative;display:grid;grid-template-columns:repeat(3,minmax(0,1fr));padding:6rpx;margin-bottom:28rpx;border:1rpx solid var(--line);border-radius:14rpx;background:var(--bg);touch-action:pan-y;user-select:none}
.role-slider{position:absolute;top:6rpx;bottom:6rpx;left:6rpx;width:calc((100% - 12rpx) / 3);border-radius:10rpx;background:var(--surface);box-shadow:0 2rpx 10rpx rgba(20,36,60,.14);pointer-events:none;transition:transform .24s cubic-bezier(.2,.7,.3,1)}
.role-slider.dragging{transition:none}
.mobile-role{position:relative;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:5rpx;min-width:0;min-height:94rpx;padding:10rpx 4rpx;background:transparent;font-weight:650;font-size:26rpx;touch-action:pan-y}
.mobile-role text+text{font-size:21rpx;font-weight:400;color:var(--muted);line-height:1.55}
.mobile-role.current{color:var(--accent)}
.auth-field{margin-bottom:32rpx}.auth-field .label{font-size:28rpx;margin-bottom:14rpx}
.input-box{display:flex;align-items:center;min-height:100rpx;border:1rpx solid var(--line);border-radius:6rpx;padding:0 22rpx;background:var(--surface)}
.input-box:focus-within{border-color:var(--accent);box-shadow:0 0 0 4rpx var(--soft)}
.input-box input{flex:1;width:0;min-width:0;padding:24rpx 18rpx;font-size:30rpx;border:0;background:transparent;min-height:96rpx}
.field-mark{font-size:26rpx;color:var(--muted);width:32rpx;text-align:center}
.visibility{background:transparent;font-size:26rpx;color:var(--muted);padding:20rpx 0 20rpx 14rpx;min-width:72rpx}
.auth-primary{display:flex;align-items:center;justify-content:center;gap:26rpx;background:var(--accent);color:var(--on-accent);border-radius:6rpx;min-height:100rpx;font-size:30rpx;font-weight:600;margin-top:14rpx}
.switch-row{display:flex;align-items:center;justify-content:center;gap:8rpx;font-size:26rpx;color:var(--muted);margin-top:26rpx}
.switch-row button{background:transparent;color:var(--accent);font-size:26rpx;padding:20rpx 8rpx}
</style>
