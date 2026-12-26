<script setup>
import {computed,onMounted,ref,watch} from 'vue'
import {useRoute,useRouter} from 'vue-router'
import api from '@/utils/request'
import AdminNav from '@/components/AdminNav.vue'

const route=useRoute(), router=useRouter()
const competitions=ref([]), teams=ref([]), total=ref(0), pageSize=ref(20)
const search=ref(''), competitionId=ref(''), page=ref(1), loading=ref(true), failed=ref(false)
const pageCount=computed(()=>Math.max(1,Math.ceil(total.value/pageSize.value)))
let serial=0

async function load(){
 const version=++serial
 loading.value=true
 failed.value=false
 try{
  const data=await api.get('/admin/teams',{params:{q:search.value,competitionId:competitionId.value||undefined,page:page.value},silent:true})
  if(version!==serial)return
  teams.value=data.items
  total.value=data.total
  pageSize.value=data.pageSize
  if(page.value>pageCount.value)apply(pageCount.value)
 }catch{if(version===serial)failed.value=true}
 finally{if(version===serial)loading.value=false}
}
function apply(nextPage=1){
 const query={}
 const value=search.value.trim()
 if(value)query.q=value
 if(competitionId.value)query.competition=competitionId.value
 if(nextPage>1)query.page=String(nextPage)
 const destination={path:'/admin/teams',query}
 if(router.resolve(destination).fullPath===route.fullPath)load()
 else router.replace(destination)
}
function teamDestination(team,tab){
 return {path:`/admin/competitions/${team.competition_id}/entries`,query:{team:String(team.id),tab}}
}
watch(()=>route.fullPath,()=>{
 search.value=typeof route.query.q==='string'?route.query.q.slice(0,80):''
 competitionId.value=typeof route.query.competition==='string'&&/^[1-9]\d{0,15}$/.test(route.query.competition)?route.query.competition:''
 page.value=Math.max(1,Math.min(10000,Math.floor(Number(route.query.page)||1)))
 load()
},{immediate:true})
onMounted(async()=>{
 try{competitions.value=await api.get('/admin/competitions')}
 catch{}
})
</script>

<template>
 <section class="page workspace">
  <AdminNav />
  <div class="workspace-heading"><h1>队伍管理</h1></div>
  <div class="admin-filters team-filters">
   <form class="search" @submit.prevent="apply()">
    <input v-model="search" maxlength="80" placeholder="搜索队名或队长" aria-label="搜索队名或队长">
    <button type="submit">搜索</button>
   </form>
   <select v-model="competitionId" aria-label="筛选所属赛事" @change="apply()">
    <option value="">全部赛事</option>
    <option v-for="item in competitions" :key="item.id" :value="String(item.id)">{{item.title}}</option>
   </select>
  </div>
  <p v-if="loading" class="loading-state" role="status">正在加载队伍…</p>
  <div v-else-if="failed" class="empty-state"><h2>暂时无法加载队伍</h2><button class="button" @click="load">重新加载</button></div>
  <div v-else-if="!teams.length" class="empty-state">没有符合条件的队伍。</div>
  <template v-else>
   <p class="muted team-total">共 {{total}} 支队伍</p>
   <div class="table-wrap">
    <table class="team-directory">
     <thead><tr><th scope="col">队伍</th><th scope="col">赛事</th><th scope="col">队长</th><th scope="col">指导教师</th><th scope="col">人数</th><th scope="col">投稿状态</th><th scope="col">操作</th></tr></thead>
     <tbody>
      <tr v-for="team in teams" :key="team.id">
       <th scope="row">{{team.name}}</th><td>{{team.competition_title}}</td><td>{{team.captain_name}}</td><td>{{team.advisor || "—"}}</td><td>{{team.member_count}}</td>
       <td><span :class="['status',Number(team.submitted)?'open':'judging']">{{Number(team.submitted)?'已投稿':'组队中'}}</span></td>
       <td class="team-actions">
        <RouterLink class="accent" :to="teamDestination(team,'teams')">查看名单</RouterLink>
        <RouterLink v-if="Number(team.submitted)" class="accent" :to="teamDestination(team,'works')">作品与评语</RouterLink>
       </td>
      </tr>
     </tbody>
    </table>
   </div>
   <nav v-if="pageCount>1" class="pagination" aria-label="队伍分页">
    <button class="button" :disabled="page===1" @click="apply(page-1)">上一页</button><span>{{page}} / {{pageCount}}</span>
    <button class="button" :disabled="page>=pageCount" @click="apply(page+1)">下一页</button>
   </nav>
  </template>
 </section>
</template>

<style scoped>
.team-filters{justify-content:flex-start}
.team-total{margin:14px 0}
.team-directory{min-width:720px}
.team-directory tbody th{background:transparent;font-weight:600}
.team-actions a{display:inline-block;margin-right:14px;white-space:nowrap}
.team-actions a:hover{text-decoration:underline}
</style>
