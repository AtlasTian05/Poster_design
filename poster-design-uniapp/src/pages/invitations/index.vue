<script setup>
import {ref} from 'vue'
import {onShow} from '@dcloudio/uni-app'
import {loginRequired,request} from '../../api'

const direction=ref('received'),page=ref(1),items=ref([]),loading=ref(true),failed=ref(false),busy=ref(false)
const statusName={PENDING:'待处理',ACCEPTED:'已接受',DECLINED:'已拒绝',WITHDRAWN:'已撤回'}
let serial=0

async function load() {
 if(!loginRequired('/pages/invitations/index',true))return
 const version=++serial
 loading.value=true
 failed.value=false
 try {
  const data=await request('/me/team-invitations?sent='+(direction.value==='sent')+'&page='+page.value)
  if(version===serial)items.value=data
 } catch {if(version===serial)failed.value=true}
 finally {if(version===serial)loading.value=false}
}
function select(value) {
 direction.value=value
 page.value=1
 load()
}
async function respond(invite,status) {
 if(busy.value)return
 busy.value=true
 try {
  await request('/me/team-invitations/'+invite.competition_id+'/'+invite.id,'PUT',{status})
  uni.showToast({title:'邀请状态已更新',icon:'none'})
  await load()
 } catch {} finally {busy.value=false}
}
onShow(load)
</script>

<template>
 <view class="page">
  <view class="title">组队邀请</view>
  <view class="row gap"><button :class="{primary:direction==='received'}" @click="select('received')">收到的邀请</button><button :class="{primary:direction==='sent'}" @click="select('sent')">发出的邀请</button></view>
  <view v-if="loading" class="state">正在加载邀请…</view>
  <view v-else-if="failed" class="state"><button @click="load">重新加载</button></view>
  <template v-else>
   <view v-if="!items.length" class="state">此页暂无邀请。</view>
   <view v-for="invite in items" :key="invite.id" class="panel gap">
    <view class="row"><text>{{invite.team_name}}</text><text class="badge">{{statusName[invite.status]}}</text></view>
    <view class="muted gap">{{invite.competition_title}}</view>
    <view class="muted">{{direction==='sent'?'受邀人 · '+invite.recipient_name:'邀请人 · '+invite.sender_name}}</view>
    <view v-if="invite.status==='PENDING'" class="row gap">
     <button v-if="direction==='sent'" :disabled="busy" @click="respond(invite,'WITHDRAWN')">撤回</button>
     <template v-else>
      <button class="primary" :disabled="busy||!invite.can_accept" @click="respond(invite,'ACCEPTED')">接受</button>
      <button :disabled="busy" @click="respond(invite,'DECLINED')">拒绝</button>
     </template>
    </view>
    <button v-if="invite.status==='ACCEPTED'" class="gap" @click="uni.navigateTo({url:'/pages/detail/index?id='+invite.competition_id})">查看赛事</button>
   </view>
   <view v-if="page>1||items.length===20" class="row gap"><button :disabled="page===1" @click="page--;load()">上一页</button><button :disabled="items.length<20" @click="page++;load()">下一页</button></view>
  </template>
 </view>
</template>
