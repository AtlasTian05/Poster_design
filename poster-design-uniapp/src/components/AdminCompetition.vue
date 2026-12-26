<script setup>
import {computed,onMounted,ref} from 'vue'
import {request,statusName} from '../api'
import PosterImage from './PosterImage.vue'

const props=defineProps({competition:{type:Object,required:true}})
defineEmits(['close'])
const title=ref(props.competition.title),phase=ref(props.competition.status)
const section=ref('works'),expanded=ref(null),loading=ref(false),failed=ref(false),busy=ref(false)
const works=ref([]),teams=ref([])
const auditLabel={PENDING:'待审核',APPROVED:'审核通过',REJECTED:'已退回'}
const base=computed(()=>`/admin/competitions/${props.competition.id}`)

async function load(){
 if(loading.value)return
 loading.value=true
 failed.value=false
 try{
  const [event,workList,teamList]=await Promise.all([request(`/competitions/${props.competition.id}`),request(`${base.value}/works`),request(`${base.value}/teams`)])
  title.value=event.title
  phase.value=event.status
  works.value=workList.map(work=>({...work,auditInput:work.audit_comment??''}))
  teams.value=teamList
 }catch{failed.value=true}
 finally{loading.value=false}
}
async function audit(work,status){
 if(busy.value)return
 const comment=work.auditInput.trim()
 if(status==='REJECTED'&&!comment){uni.showToast({title:'退回作品时请填写原因',icon:'none'});return}
 busy.value=true
 try{
  await request(`${base.value}/works/${work.id}/audit`,'PUT',{status,comment})
  await load()
  uni.showToast({title:status==='APPROVED'?'作品已通过审核':'作品已退回',icon:'none'})
 }catch{}
 finally{busy.value=false}
}
onMounted(load)
defineExpose({load})
</script>

<template>
 <view>
  <button class="back" :disabled="busy" @click="$emit('close')">← 返回赛事列表</button>
  <view class="competition-title">{{title}}</view>
  <view class="badge">{{statusName[phase]}}</view>
  <view class="row tabs" role="group" aria-label="赛事记录">
   <button :class="{active:section==='works'}" :aria-pressed="section==='works'" @click="section='works'">投稿与评分</button>
   <button :class="{active:section==='teams'}" :aria-pressed="section==='teams'" @click="section='teams'">团队名单</button>
  </view>
  <view v-if="loading" class="state">正在加载赛事记录…</view>
  <view v-else-if="failed" class="state"><view>赛事记录暂时无法加载</view><button class="gap" @click="load">重试</button></view>
  <template v-else-if="section==='works'">
   <view v-if="!works.length" class="state">暂无投稿</view>
   <view v-for="work in works" :key="work.id" class="panel record">
    <button class="item" :aria-expanded="expanded===work.id" @click="expanded=expanded===work.id?null:work.id"><text class="item-name">{{work.title}}</text><text class="badge">{{auditLabel[work.audit_status]}}</text></button>
    <view v-if="expanded===work.id" class="record-content">
     <view class="poster"><PosterImage preview :id="work.file_id" mode="aspectFit" :alt="work.title"/></view>
     <view class="muted gap">{{work.display_name}}</view><view class="copy" v-if="work.description">{{work.description}}</view>
     <template v-if="work.review_details.length">
      <view v-for="review in work.review_details" :key="review.judge_id" class="review gap">
       <view class="row"><text>{{review.display_name}}</text><text class="score">{{review.score==null?'待评分':Number(review.score).toFixed(2)+' 分'}}</text></view>
       <view class="copy" v-if="review.comment">{{review.comment}}</view>
      </view>
     </template>
     <template v-if="['OPEN','JUDGING'].includes(phase)&&!Number(work.assigned_count)">
      <view class="field"><text class="label">审核意见</text><textarea v-model="work.auditInput" maxlength="500" :disabled="busy"/></view>
      <view class="row audit-actions"><button :disabled="busy" @click="audit(work,'REJECTED')">退回作品</button><button class="primary" :disabled="busy" @click="audit(work,'APPROVED')">审核通过</button></view>
     </template>
     <view v-else-if="work.audit_comment" class="copy">审核意见 · {{work.audit_comment}}</view>
    </view>
   </view>
  </template>
  <template v-else>
   <view v-if="!teams.length" class="state">暂无队伍</view>
   <view v-for="team in teams" :key="team.id" class="panel gap">
    <view class="row"><text class="item-name">{{team.name}}</text><text class="badge">{{Number(team.submitted)?'已投稿':'组队中'}}</text></view>
    <view class="muted">队长 · {{team.captain_name}}　{{team.members.length}} / 4 人</view>
    <view v-if="team.advisor" class="muted">指导教师 · {{team.advisor}}</view>
    <view v-if="team.members.length" class="copy">{{team.members.map(member=>member.display_name).join('、')}}</view>
   </view>
  </template>
 </view>
</template>

<style scoped>
.back{padding:10rpx 0;background:transparent;color:var(--accent);text-align:left;font-size:25rpx}.competition-title{margin:12rpx 0;font-size:35rpx;font-weight:650;overflow-wrap:anywhere}
.tabs{margin:18rpx 0;gap:14rpx}.tabs button,.audit-actions button{flex:1;padding:15rpx 6rpx;border:1rpx solid var(--line);font-size:25rpx}.tabs .active{background:var(--soft);color:var(--accent);font-weight:600}
.record{margin-top:12rpx;padding:0;overflow:hidden}.item{display:flex;align-items:center;justify-content:space-between;text-align:left;gap:12rpx;width:100%;padding:22rpx}.item-name{font-size:29rpx;font-weight:650;overflow-wrap:anywhere}.badge{flex:none}
.record-content{padding:22rpx;border-top:1rpx solid var(--line)}.poster{height:475rpx;background:var(--soft);border-radius:8rpx;overflow:hidden}.copy{margin-top:8rpx;line-height:1.7;white-space:pre-wrap;overflow-wrap:anywhere}
.review{padding:18rpx;background:var(--bg);border-radius:10rpx}.score{flex:none;color:var(--accent);font-weight:650}.audit-actions{gap:12rpx}.record textarea{height:170rpx}
</style>
