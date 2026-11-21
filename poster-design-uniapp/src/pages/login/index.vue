<script setup>
import {ref} from 'vue'
import {onLoad} from '@dcloudio/uni-app'
import {request,session} from '../../api'
const returnTo=ref('')
onLoad(o=>{
 if(typeof o.redirect!=='string')return
 let target=o.redirect
 // H5 may preserve an encoded query value; validate after decoding once.
 if(!target.startsWith('/'))try{target=decodeURIComponent(target)}catch{return}
 if(/^\/pages\/(?:detail|team|submit)\/index(?:\?[^#]*)?$/.test(target))returnTo.value=target
})
const mode=ref('login'),username=ref(''),password=ref(''),name=ref(''),busy=ref(false),showPassword=ref(false)
function switchMode(value){mode.value=value;showPassword.value=false}
async function submit(){
 if(busy.value)return
 if(!username.value||!password.value||(mode.value==='register'&&!name.value)){uni.showToast({title:'请填写完整信息',icon:'none'});return}
 if(mode.value==='register'&&(!/^[a-zA-Z0-9_]{4,24}$/.test(username.value)||password.value.length<8)){uni.showToast({title:'账号需为4—24位字母、数字或下划线，密码至少8位',icon:'none'});return}
 busy.value=true
 try{
  if(mode.value==='register'){await request('/auth/register','POST',{username:username.value.trim(),password:password.value,displayName:name.value.trim()});switchMode('login');uni.showToast({title:'注册成功，请登录',icon:'none'});return}
  const data=await request('/auth/login','POST',{username:username.value.trim(),password:password.value})
  if(data.user.role!=='PARTICIPANT'){uni.showToast({title:'请使用参赛者账号登录',icon:'none'});return}
  session(data);if(returnTo.value)uni.redirectTo({url:returnTo.value});else uni.switchTab({url:'/pages/mine/index'})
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
   <view class="auth-field"><text class="label">账号</text><view class="input-box"><text class="field-mark">ID</text><input v-model="username" maxlength="24" placeholder="输入账号" confirm-type="next"/></view></view>
   <view v-if="mode==='register'" class="auth-field"><text class="label">显示名称</text><view class="input-box"><text class="field-mark">名</text><input v-model="name" maxlength="30" placeholder="输入显示名称"/></view></view>
   <view class="auth-field"><text class="label">密码</text><view class="input-box"><text class="field-mark">＊</text><input v-model="password" :password="!showPassword" maxlength="72" :placeholder="mode==='login'?'输入密码':'设置至少 8 位密码'" confirm-type="done" @confirm="submit"/><button class="visibility" @click="showPassword=!showPassword">{{showPassword?'隐藏':'显示'}}</button></view></view>
   <view v-if="mode==='register'" class="field-help">账号使用 4—24 位字母、数字或下划线。</view>
   <button class="auth-primary" :disabled="busy" @click="submit"><text>{{busy?'正在处理…':mode==='login'?'登录':'创建账号'}}</text><text aria-hidden="true">→</text></button>
   <view class="switch-row"><text>{{mode==='login'?'还没有账号？':'已经有账号？'}}</text><button :disabled="busy" @click="switchMode(mode==='login'?'register':'login')">{{mode==='login'?'立即注册 ↗':'返回登录 ↗'}}</button></view>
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
.auth-field{margin-bottom:32rpx}.auth-field .label{font-size:28rpx;margin-bottom:14rpx}
.input-box{display:flex;align-items:center;min-height:100rpx;border:1rpx solid var(--line);border-radius:6rpx;padding:0 22rpx;background:var(--surface)}
.input-box:focus-within{border-color:var(--accent);box-shadow:0 0 0 4rpx var(--soft)}
.input-box input{flex:1;width:0;min-width:0;padding:24rpx 18rpx;font-size:30rpx;border:0;background:transparent;min-height:96rpx}
.field-mark{font-size:26rpx;color:var(--muted);width:32rpx;text-align:center}
.visibility{background:transparent;font-size:26rpx;color:var(--muted);padding:20rpx 0 20rpx 14rpx;min-width:72rpx}
.field-help{font-size:26rpx;color:var(--muted);line-height:1.7;margin:-10rpx 0 28rpx}
.auth-primary{display:flex;align-items:center;justify-content:center;gap:26rpx;background:var(--accent);color:var(--on-accent);border-radius:6rpx;min-height:100rpx;font-size:30rpx;font-weight:600;margin-top:14rpx}
.switch-row{display:flex;align-items:center;justify-content:center;gap:8rpx;font-size:26rpx;color:var(--muted);margin-top:26rpx}
.switch-row button{background:transparent;color:var(--accent);font-size:26rpx;padding:20rpx 8rpx}
</style>
