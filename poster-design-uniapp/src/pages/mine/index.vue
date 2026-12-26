<script setup>
import {computed,ref,watch} from 'vue'
import {onShow,onPullDownRefresh} from '@dcloudio/uni-app'
import {request,auth,statusName,dateText} from '../../api'
import PosterImage from '../../components/PosterImage.vue'
import JudgeWorkspace from '../../components/JudgeWorkspace.vue'
import AdminWorkspace from '../../components/AdminWorkspace.vue'
const teams=ref([]),items=ref([]),loading=ref(false),failed=ref(false)
const role=computed(()=>auth.user?.role)
const staff=computed(()=>role.value==='JUDGE'||role.value==='ADMIN')
const workspace=ref(null)
async function load(){
 const token=auth.token
 if(!token||role.value!=='PARTICIPANT'||loading.value)return
 loading.value=true
 failed.value=false
 try{
  const data=await Promise.all([request('/me/entries'),request('/me/teams')])
  if(token===auth.token)[items.value,teams.value]=data
 }catch{if(token===auth.token)failed.value=true}
 finally{if(token===auth.token)loading.value=false}
}
function login(){uni.navigateTo({url:'/pages/login/index'})}
function detail(item){uni.navigateTo({url:'/pages/detail/index?id='+item.competition_id})}
function edit(item){uni.navigateTo({url:'/pages/submit/index?cid='+item.competition_id+'&eid='+item.entry_id})}
function updateTab(){uni.setTabBarItem({index:2,text:staff.value?'工作台':'参赛',fail:()=>{}})}
watch(()=>auth.token,()=>{
 items.value=[];teams.value=[];loading.value=false;failed.value=false
 updateTab()
 load()
})
onShow(()=>{
 updateTab()
 uni.setNavigationBarTitle({title:role.value==='JUDGE'?'评审工作台':role.value==='ADMIN'?'管理后台':'我的参赛'})
 if(staff.value)workspace.value?.load()
 else load()
})
onPullDownRefresh(async()=>{
 try{if(staff.value)await workspace.value?.load();else await load()}
 finally{uni.stopPullDownRefresh()}
})
</script>
<template><view><JudgeWorkspace v-if="role==='JUDGE'" ref="workspace"/><AdminWorkspace v-else-if="role==='ADMIN'" ref="workspace"/><view v-else class="page"><view class="title">我的参赛</view><view v-if="auth.token&&teams.length" class="gap"><view v-for="t in teams" :key="t.id" class="panel gap" @click="uni.navigateTo({url:'/pages/team/index?cid='+t.competition_id})"><view class="work-title">{{t.name}}</view><view class="muted">{{t.competition_title}}</view><view class="row gap"><text class="badge">{{t.member_count}} / 4 人 · {{Number(t.submitted)?'已投稿':'组队中'}}</text><text class="link">管理队伍 ↗</text></view></view></view><view v-if="!auth.token" class="state"><view>登录后查看你的参赛记录</view><button class="primary gap" @click="login">登录 / 注册</button></view><view v-else-if="loading" class="state">正在加载参赛记录…</view><view v-else-if="failed" class="state"><view>记录暂时无法加载</view><button class="gap" @click="load">重新加载</button></view><view v-else-if="!items.length" class="state"><view>暂无参赛记录</view><button class="gap" @click="uni.switchTab({url:'/pages/home/index'})">发现赛事 ↗</button></view><view v-else class="list"><view v-for="item in items" :key="item.entry_id" class="entry"><view class="cover"><PosterImage preview :id="item.file_id" mode="aspectFit"/></view><view class="body"><text class="badge">{{statusName[item.status]}}</text><view class="work-title">{{item.title}}</view><view class="muted">{{item.competition_title}}</view><view v-if="item.team_name" class="muted">团队 · {{item.team_name}}</view><view class="muted">截止 {{dateText(item.deadline)}}</view><view class="muted">{{({PENDING:'待审核',APPROVED:'审核通过',REJECTED:'审核未通过'})[item.audit_status]}}</view><view v-if="item.audit_comment" class="muted">审核意见：{{item.audit_comment}}</view><view v-if="item.award_label" class="result">{{item.award_label}}</view><view v-if="item.rank_no" class="result">第 {{item.rank_no}} 名 · {{Number(item.average_score).toFixed(2)}} 分</view><view class="actions"><text v-if="Number(item.can_edit)&&item.status==='OPEN'&&new Date(item.deadline)>new Date()" class="link" @click="edit(item)">修改作品</text><text class="link" @click="detail(item)">{{item.status==='PUBLISHED'?'查看结果':'赛事详情'}} →</text></view></view></view></view></view></view></template>
<style scoped>.list{margin-top:32rpx;display:flex;flex-direction:column;gap:25rpx}.entry{display:flex;background:var(--surface);border:1rpx solid var(--line);border-radius:4rpx;overflow:hidden}.cover{width:200rpx;flex-shrink:0}.body{padding:24rpx;flex:1;min-width:0}.work-title{font-size:32rpx;font-weight:600;margin:15rpx 0}.body .muted{font-size:24rpx}.actions{display:flex;gap:24rpx;margin-top:20rpx}.actions .link{font-size:24rpx}.result{font-size:25rpx;color:var(--accent);margin-top:10rpx}</style>
