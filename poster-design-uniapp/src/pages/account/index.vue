<script setup>
import {computed,reactive,ref} from 'vue'
import {onShow} from '@dcloudio/uni-app'
import {auth,request,session,upload} from '../../api'
import PosterImage from '../../components/PosterImage.vue'

const form=reactive({displayName:'',school:'',email:'',phone:'',gender:'',avatarId:null})
const password=reactive({current:'',next:'',repeat:''})
const genders=['保密','女','男','其他']
const genderIndex=computed(()=>Math.max(0,genders.indexOf(form.gender)))
const loading=ref(true),failed=ref(false),busy=ref(false),sms=ref(false),verifiedPhone=ref('')

async function load() {
 if(!auth.token){uni.redirectTo({url:'/pages/login/index?redirect='+encodeURIComponent('/pages/account/index')});return}
 loading.value=true
 failed.value=false
 try {
  const data=await request('/me/profile')
  verifiedPhone.value=data.verified_phone||''
  Object.assign(form,{displayName:data.display_name,school:data.school,email:data.email,phone:data.phone,gender:data.gender,avatarId:data.avatar_id??null})
 } catch { failed.value=true }
 finally {loading.value=false}
}
function chooseAvatar() {
 if(busy.value)return
 uni.chooseImage({count:1,success:async (result)=>{
  busy.value=true
  try {form.avatarId=(await upload(result.tempFilePaths[0])).id}
  catch {}
  finally {busy.value=false}
 }})
}
async function save() {
 if(busy.value||!form.displayName.trim())return
 busy.value=true
 const token=auth.token
 try {
  const data=await request('/me/profile','PUT',{...form,displayName:form.displayName.trim()})
  if(token===auth.token)session({token,user:{...auth.user,display_name:data.display_name}})
  uni.showToast({title:'资料已保存',icon:'none'})
 } catch {} finally {busy.value=false}
}
async function changePassword() {
 if(busy.value)return
 if(password.next.length<8||password.next!==password.repeat){
  uni.showToast({title:'新密码至少 8 位，两次输入须一致',icon:'none'})
  return
 }
 busy.value=true
 try {
  await request('/me/password','PUT',{currentPassword:password.current,newPassword:password.next})
  session(null)
  uni.showToast({title:'密码已更新，请重新登录',icon:'none'})
  uni.redirectTo({url:'/pages/login/index'})
 } catch {} finally {busy.value=false}
}
onShow(async()=>{
 await load()
 try{sms.value=(await request('/auth/sms','GET',undefined,{silent:true})).enabled}catch{}
})
</script>

<template>
 <view class="page">
  <view class="title">个人资料</view>
  <view v-if="loading" class="state">正在加载资料…</view>
  <view v-else-if="failed" class="state"><button @click="load">重新加载</button></view>
  <template v-else>
   <view class="panel gap">
    <view v-if="form.avatarId" class="profile-picture"><PosterImage :id="form.avatarId"/></view>
    <view class="row"><button :disabled="busy" @click="chooseAvatar">选择头像</button><button v-if="form.avatarId" :disabled="busy" @click="form.avatarId=null">移除头像</button></view>
    <view class="field"><text class="label">显示名称</text><input v-model="form.displayName" maxlength="30"/></view>
    <view class="field"><text class="label">学校</text><input v-model.trim="form.school" maxlength="100"/></view>
    <view class="field"><text class="label">邮箱</text><input v-model.trim="form.email" maxlength="254"/></view>
    <view class="field"><text class="label">联系手机号</text><input v-model.trim="form.phone" type="tel" maxlength="24"/></view>
    <view class="field"><text class="label">性别</text><picker :range="genders" :value="genderIndex" @change="form.gender=genders[Number($event.detail.value)]==='保密'?'':genders[Number($event.detail.value)]"><view>{{genders[genderIndex]}} ▾</view></picker></view>
    <button class="primary gap" :disabled="busy||!form.displayName.trim()" @click="save">保存资料</button>
   </view>
   <view class="panel gap">
    <view class="section-title">修改密码</view>
    <button v-if="sms" class="gap" @click="uni.navigateTo({url:'/pages/sms/index?bind=1'})">{{verifiedPhone?'更换已验证手机号 '+verifiedPhone:'绑定手机号用于找回密码'}}</button>
    <view class="field"><text class="label">当前密码</text><input v-model="password.current" password maxlength="72"/></view>
    <view class="field"><text class="label">新密码</text><input v-model="password.next" password maxlength="72"/></view>
    <view class="field"><text class="label">确认新密码</text><input v-model="password.repeat" password maxlength="72"/></view>
    <button class="gap" :disabled="busy||!password.current||!password.next||!password.repeat" @click="changePassword">更新密码并重新登录</button>
   </view>
  </template>
 </view>
</template>

<style scoped>.profile-picture{width:140rpx;height:140rpx;margin-bottom:20rpx;overflow:hidden;border-radius:50%}</style>
