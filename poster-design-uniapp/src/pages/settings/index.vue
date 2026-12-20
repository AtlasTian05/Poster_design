<script setup>
import {ref} from 'vue'
import {network,serverAddressEditable,checkServerAddress,configureServerAddress} from '../../api'
const address=ref(network.base),busy=ref(false),feedback=ref(''),failed=ref(false)
async function test(){if(busy.value)return;busy.value=true;feedback.value='';try{await checkServerAddress(address.value);feedback.value='连接成功：后端服务正常';failed.value=false}catch(e){feedback.value=e.message||'连接失败';failed.value=true}finally{busy.value=false}}
function save(reset=false){
 if(busy.value||!serverAddressEditable)return
 const value=reset?'':address.value
 uni.showModal({title:reset?'恢复默认连接？':'更换服务器？',content:'更换后将退出登录。请确认服务器地址可信。',success:r=>{
  if(!r.confirm)return
  try{configureServerAddress(value);address.value=network.base;feedback.value='连接地址已保存，请先测试连接，再重新登录。';failed.value=false}
  catch(e){feedback.value=e.message||'无法保存，请检查设备存储';failed.value=true}
 }})
}
</script>
<template><view class="page"><view class="title">服务器连接设置</view><view class="panel gap"><view class="label">当前连接</view><view class="endpoint">{{network.base}}</view><view v-if="serverAddressEditable" class="gap"><view class="field"><text class="label">后端 API 地址</text><input v-model="address" :disabled="busy" maxlength="200" placeholder="http://192.168.1.100:8080/api"/></view><button class="primary gap" :disabled="busy" @click="save(false)">保存并退出登录</button><button class="gap" :disabled="busy" @click="save(true)">恢复默认地址</button></view><button class="gap" :disabled="busy" @click="test">{{busy?'正在检测…':'测试连接'}}</button><view v-if="feedback" class="feedback gap" :class="{failed}" role="status">{{feedback}}</view></view></view></template>
<style scoped>.panel{padding:32rpx}.endpoint{font-family:monospace;overflow-wrap:anywhere;font-size:26rpx;margin-top:18rpx}.feedback{font-size:27rpx;line-height:1.7;overflow-wrap:anywhere}.failed{color:var(--accent)}input{width:100%;box-sizing:border-box}</style>
