<script setup>
import {computed,onMounted,ref} from 'vue'
import {auth,request,statusName} from '../api'
import PosterImage from './PosterImage.vue'

const items=ref([]),filter=ref('all'),expanded=ref(null),saving=ref(null),loading=ref(false),failed=ref(false)
const filters=[{id:'all',label:'全部任务'},{id:'pending',label:'待评分'},{id:'done',label:'已评分'}]
const visible=computed(()=>items.value.filter(item=>filter.value==='all'||item.reviewed===(filter.value==='done')))

async function load(){
 if(loading.value||saving.value!==null)return
 loading.value=true
 failed.value=false
 try{
  const tasks=await request('/judge/assignments')
  items.value=tasks.map(item=>({...item,reviewed:item.score!=null,score:item.score??'',comment:item.comment??''}))
 }catch{failed.value=true}
 finally{loading.value=false}
}

async function save(item){
 if(saving.value!==null||item.status!=='JUDGING')return
 const score=Number(item.score),comment=item.comment.trim()
 if(String(item.score).trim()===''||!Number.isFinite(score)||score<0||score>100||!comment){
  uni.showToast({title:'请填写 0–100 分和评审意见',icon:'none'})
  return
 }
 saving.value=item.assignment_id
 try{
  await request(`/judge/assignments/${item.assignment_id}/review`,'PUT',{score,comment})
  item.score=score
  item.comment=comment
  item.reviewed=true
  uni.showToast({title:'评分已保存',icon:'none'})
 }catch{}
 finally{saving.value=null}
}
onMounted(load)
defineExpose({load})
</script>

<template>
 <view class="page">
  <view class="row workspace-heading"><view><view class="muted">教师 · {{auth.user?.display_name}}</view><view class="title">评审工作台</view></view><button class="refresh" :disabled="loading||saving!==null" @click="load">刷新</button></view>
  <view class="filters" role="group" aria-label="筛选评审任务">
   <button v-for="option in filters" :key="option.id" :class="{selected:filter===option.id}" :aria-pressed="filter===option.id" @click="filter=option.id">{{option.label}}</button>
  </view>
  <view v-if="loading" class="state">正在加载评审任务…</view>
  <view v-else-if="failed" class="state"><view>评审任务暂时无法加载</view><button class="gap" @click="load">重试</button></view>
  <view v-else-if="!visible.length" class="state">当前没有符合条件的任务</view>
  <view v-else class="task-list">
   <view v-for="item in visible" :key="item.assignment_id" class="panel task">
    <button class="task-toggle" :aria-expanded="expanded===item.assignment_id" @click="expanded=expanded===item.assignment_id?null:item.assignment_id">
     <view class="task-heading"><text class="muted">{{item.competition_title}}</text><text class="work-title">{{item.title}}</text></view>
     <text class="badge">{{item.reviewed?'已评分':item.status==='JUDGING'?'待评分':statusName[item.status]}}</text>
    </button>
    <view v-if="expanded===item.assignment_id" class="task-detail">
     <view class="poster"><PosterImage preview :id="item.file_id" mode="aspectFit" :alt="item.title"/></view>
     <view class="description gap" v-if="item.description">{{item.description}}</view>
     <template v-if="item.status==='JUDGING'">
      <view class="field"><text class="label">综合评分</text><input v-model="item.score" type="digit" inputmode="decimal" placeholder="0–100" :disabled="saving!==null"/></view>
      <view class="field"><text class="label">评审意见</text><textarea v-model="item.comment" maxlength="1000" placeholder="输入评审意见" :disabled="saving!==null"/></view>
      <button class="primary" :disabled="saving!==null" @click="save(item)">{{saving===item.assignment_id?'正在保存…':'保存评分'}}</button>
     </template>
     <view v-else-if="item.reviewed" class="gap"><view class="muted">综合评分 · {{Number(item.score).toFixed(2)}}</view><view v-if="item.comment" class="description">{{item.comment}}</view></view>
    </view>
   </view>
  </view>
 </view>
</template>

<style scoped>
.workspace-heading{align-items:flex-start}.workspace-heading .title{margin-bottom:0}.refresh{flex:none;padding:16rpx 23rpx;border:1rpx solid var(--line)}
.filters{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:6rpx;padding:6rpx;margin:28rpx 0 22rpx;background:#e7edf5;border-radius:14rpx}
.filters button{padding:16rpx 4rpx;background:transparent;color:var(--muted);font-size:25rpx}.filters .selected{background:var(--surface);color:var(--accent);font-weight:600}
.task-list{display:grid;gap:18rpx}.task{padding:0;overflow:hidden}.task-toggle{display:flex;align-items:center;justify-content:space-between;gap:16rpx;width:100%;padding:24rpx;text-align:left}
.task-heading{display:grid;gap:6rpx;min-width:0}.task-heading .muted{line-height:1.4}.work-title{font-size:32rpx;font-weight:650;overflow-wrap:anywhere}.task-toggle .badge{flex:none}
.task-detail{padding:24rpx;border-top:1rpx solid var(--line)}.poster{height:520rpx;background:var(--soft);border-radius:8rpx;overflow:hidden}.description{line-height:1.7;overflow-wrap:anywhere;white-space:pre-wrap}.task-detail textarea{height:200rpx}
</style>
