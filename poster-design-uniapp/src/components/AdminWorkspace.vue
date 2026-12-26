<script setup>
import {computed,onMounted,ref} from 'vue'
import {auth,request,roleLabels,statusName} from '../api'
import AdminCompetition from './AdminCompetition.vue'

const tab=ref('overview'),selected=ref(null),details=ref(null),query=ref('')
const overview=ref(null),competitions=ref([]),loading=ref(false),failed=ref(false)
const metrics=[{id:'competitions',label:'赛事'},{id:'works',label:'作品投稿'},{id:'teams',label:'队伍'},{id:'users',label:'账号'}]
const stageColors={OPEN:'#2355c5',JUDGING:'#bb781e',PUBLISHED:'#247b70',DRAFT:'#8795aa'}
const filtered=computed(()=>competitions.value.filter(item=>item.title.includes(query.value.trim())))
const stages=computed(()=>overview.value?.statuses??[])

async function load(){
 if(selected.value){await details.value?.load();return}
 if(loading.value)return
 loading.value=true
 failed.value=false
 try{
  const [statistics,items]=await Promise.all([request('/admin/overview'),request('/admin/competitions')])
  overview.value=statistics
  competitions.value=items
 }catch{failed.value=true}
 finally{loading.value=false}
}
onMounted(load)
defineExpose({load})
</script>

<template>
 <view class="page">
  <view class="row heading"><view><view class="muted">管理员 · {{auth.user?.display_name}}</view><view class="title">管理后台</view></view><button class="refresh" :disabled="loading" @click="load">刷新</button></view>
  <view class="tabs" role="group" aria-label="管理板块">
   <button :class="{selected:tab==='overview'}" :aria-pressed="tab==='overview'" @click="tab='overview';selected=null">运营概览</button>
   <button :class="{selected:tab==='entries'}" :aria-pressed="tab==='entries'" @click="tab='entries'">投稿与团队</button>
  </view>
  <view v-if="loading" class="state">正在加载管理数据…</view>
  <view v-else-if="failed" class="state"><view>管理数据暂时无法加载</view><button class="gap" @click="load">重试</button></view>
  <template v-else-if="tab==='overview'&&overview">
   <view class="metrics">
    <view v-for="metric in metrics" :key="metric.id" class="metric"><text>{{metric.label}}</text><text class="metric-value">{{overview.totals[metric.id]}}</text></view>
   </view>
   <view class="panel gap"><view class="section-label">赛事阶段</view>
    <view v-for="stage in stages" :key="stage.status" class="stage">
     <view class="row"><text>{{statusName[stage.status]}}</text><text>{{stage.total}}</text></view>
     <view class="bar"><view class="bar-fill" :style="{width:`${100*stage.total/Math.max(1,overview.totals.competitions)}%`,background:stageColors[stage.status]}"/></view>
    </view>
   </view>
   <view class="panel gap"><view class="section-label">账号分布</view><view v-for="role in overview.accountRoles" :key="role.role" class="row stage"><text>{{roleLabels[role.role]}}</text><text>{{role.total}}</text></view></view>
  </template>
  <AdminCompetition v-else-if="selected" ref="details" :key="selected.id" :competition="selected" @close="selected=null"/>
  <template v-else>
   <input v-model="query" class="search" placeholder="搜索赛事名称"/>
   <view v-if="!filtered.length" class="state">没有符合条件的赛事</view>
   <view v-else class="competition-list">
    <button v-for="item in filtered" :key="item.id" class="competition" @click="selected=item">
     <view class="competition-copy"><text class="badge">{{statusName[item.status]}}</text><text class="competition-title">{{item.title}}</text><text class="muted">{{item.entry_count}} 份投稿 · {{item.team_count}} 支队伍</text></view>
     <text aria-hidden="true">↗</text>
    </button>
   </view>
  </template>
 </view>
</template>

<style scoped>
.heading{align-items:flex-start}.heading .title{margin-bottom:0}.refresh{flex:none;padding:16rpx 23rpx;border:1rpx solid var(--line)}
.tabs{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:6rpx;padding:6rpx;margin:28rpx 0 22rpx;background:#e7edf5;border-radius:14rpx}
.tabs button{padding:16rpx 4rpx;background:transparent;color:var(--muted);font-size:26rpx}.tabs .selected{background:var(--surface);color:var(--accent);font-weight:600}
.metrics{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:14rpx}.metric{display:grid;gap:10rpx;padding:24rpx;background:var(--surface);border:1rpx solid var(--line);border-radius:12rpx;color:var(--muted)}
.metric-value{font-size:48rpx;font-weight:650;color:var(--accent);font-variant-numeric:tabular-nums}.section-label{font-size:30rpx;font-weight:650}.stage{margin-top:22rpx}.bar{height:9rpx;border-radius:8rpx;background:var(--soft);margin-top:10rpx}.bar-fill{height:100%;border-radius:inherit}
.search{min-height:78rpx;padding:14rpx 20rpx;margin-bottom:18rpx}.competition-list{display:grid;gap:14rpx}.competition{display:flex;justify-content:space-between;align-items:center;gap:16rpx;border:1rpx solid var(--line);text-align:left}
.competition-copy{display:grid;justify-items:start;gap:8rpx;min-width:0}.competition-title{font-size:30rpx;font-weight:650;overflow-wrap:anywhere}
</style>
