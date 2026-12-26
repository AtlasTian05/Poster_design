<script setup>
import {ref,watch,computed} from 'vue'
import {useRoute,useRouter} from 'vue-router'
import api,{auth,statusName,dateText,notify} from '@/utils/request'
import PosterImage from '@/components/PosterImage.vue'
import Submission from '../signup/index.vue'
import TeamPanel from '@/components/TeamPanel.vue'
import Announcements from '@/components/Announcements.vue'
import FavoriteButton from '@/components/FavoriteButton.vue'
const route=useRoute(),router=useRouter(),item=ref(null),results=ref([]),mine=ref(null),loading=ref(true),failed=ref(false),showForm=ref(false)
const team=ref(null)
const canSubmit=computed(()=>item.value?.status==='OPEN'&&new Date(item.value.deadline)>new Date())
let serial=0
async function load(){
 const current=++serial,id=route.params.id
 loading.value=true;failed.value=false
 try{
  const competition=await api.get(`/competitions/${id}`)
  const rows=competition.status==='PUBLISHED'?await api.get(`/competitions/${id}/results`):[]
  let entry=null
  if(auth.user?.role==='PARTICIPANT')try{const list=await api.get('/me/entries');entry=list.find(x=>String(x.competition_id)===String(id))||null}catch{}
  if(current===serial){item.value=competition;results.value=rows;mine.value=entry}
 }catch{if(current===serial)failed.value=true}
 finally{if(current===serial)loading.value=false}
}
function submit(){if(!auth.token){router.push({path:'/login',query:{redirect:route.fullPath}});return}if(team.value&&team.value.members.length<2){notify('队伍至少需要两人才能投稿','error');return}showForm.value=true}
watch(()=>route.params.id,()=>{showForm.value=false;mine.value=null;team.value=null;results.value=[];load()},{immediate:true})
</script>
<template><section class="detail-page page"><div class="breadcrumb"><RouterLink to="/">发现赛事</RouterLink><span>/</span><span>赛事详情</span></div><div v-if="loading" class="loading-state">正在加载赛事…</div><div v-else-if="failed" class="empty-state"><h3>赛事不存在或暂时无法加载</h3><button class="button" @click="load">重新加载</button></div><template v-else-if="item"><div class="detail-grid"><div class="detail-cover"><PosterImage preview :id="item.cover_id" :alt="item.title"/></div><div class="detail-content"><div><span :class="['status',item.status.toLowerCase()]"><span class="status-dot"></span>{{statusName[item.status]}}</span><span class="muted" style="margin-left:15px;font-size:12px">{{item.category}} / 海报设计</span></div><h1>{{item.title}}</h1><div class="detail-meta"><span>投稿截止 · {{dateText(item.deadline)}}</span><span>已收到 {{item.entry_count}} 份作品</span></div><h2>关于赛事</h2><div class="prose">{{item.description}}</div><FavoriteButton :competition-id="route.params.id"/><div class="detail-action"><button v-if="canSubmit&&(!auth.user||auth.user.role==='PARTICIPANT')&&(!team||team.is_captain)&&(!mine||Number(mine.can_edit))" class="button primary" @click="submit">{{mine?'修改作品':team?'提交团队作品':'个人投稿'}} <span aria-hidden="true">↗</span></button><p v-else-if="item.status==='PUBLISHED'" class="muted">评审结果已公布。</p><p v-else-if="canSubmit&&team&&!team.is_captain" class="muted">由队长统一提交和修改团队作品。</p><p v-else-if="!canSubmit" class="muted">投稿已截止。</p></div><TeamPanel :key="route.params.id" v-if="auth.user?.role==='PARTICIPANT'" :competition-id="route.params.id" :enabled="canSubmit&&!mine" :advisor-editable="canSubmit" @loaded="team=$event"/></div></div><Announcements :competition-id="route.params.id"/><section v-if="item.status==='PUBLISHED'" class="results-section"><div class="section-heading"><div><h2>评审结果</h2></div></div><div class="table-wrap"><table><thead><tr><th>名次</th><th>作品</th><th>作品名称</th><th>创作者</th><th>平均分</th><th>奖项</th></tr></thead><tbody><tr v-for="result in results" :key="result.work_id"><td class="rank">{{String(result.rank_no).padStart(2,'0')}}</td><td><div class="table-poster"><PosterImage preview :id="result.file_id" :alt="result.title"/></div></td><td>{{result.title}}</td><td>{{result.display_name}}</td><td>{{Number(result.average_score).toFixed(2)}}</td><td>{{result.award_label||'—'}}</td></tr></tbody></table></div></section></template><Submission v-if="showForm" :competition-id="route.params.id" :entry="mine" @close="showForm=false" @saved="load"/></section></template>
