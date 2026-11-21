<script setup>
import {ref,onMounted,computed} from 'vue'
import api,{notify,statusName} from '@/utils/request'
import PosterImage from '@/components/PosterImage.vue'
const filter=ref(''),items=ref([]),loading=ref(true),failed=ref(false),saving=ref(null)
async function load(){loading.value=true;failed.value=false;try{items.value=(await api.get('/judge/assignments')).map(x=>({...x,has_review:x.score!=null}))}catch{failed.value=true}finally{loading.value=false}}
async function save(item){
 if(saving.value!==null)return
 const score=Number(item.score),comment=item.comment
 if(item.score==null||String(item.score).trim()===''||!Number.isFinite(score)||score<0||score>100||!comment?.trim()){notify('请填写0—100分的评分及评审意见','error');return}
 saving.value=item.assignment_id
 try{await api.put(`/judge/assignments/${item.assignment_id}/review`,{score,comment});item.has_review=true;notify('评分已保存')}
 catch{}finally{saving.value=null}
}
const visible=computed(()=>items.value.filter(x=>!filter.value||(filter.value==='pending'?!x.has_review:x.has_review)))
onMounted(load)
</script>
<template><section class="workspace page"><div class="workspace-heading"><div><h1>评审工作台</h1><p class="muted">评分范围 0—100 分，结果发布前可修改。</p></div></div><div v-if="loading" class="loading-state">正在加载评审任务…</div><div v-else-if="failed" class="empty-state"><h3>任务暂时无法加载</h3><button class="button" @click="load">重试</button></div><div v-else-if="!items.length" class="empty-state"><h3>暂时没有分配给你的作品</h3></div><div v-else><div class="admin-filters"><p class="muted">共 {{items.length}} 份任务 · 已评分 {{items.filter(x=>x.has_review).length}} 份 · 待评分 {{items.filter(x=>!x.has_review).length}} 份</p><select v-model="filter" aria-label="筛选评分状态"><option value="">全部任务</option><option value="pending">待评分</option><option value="done">已评分</option></select></div><div v-if="!visible.length" class="empty-state">没有符合条件的任务。</div><div class="judge-list"><article v-for="item in visible" :key="item.assignment_id" class="judge-card"><div class="judge-image"><PosterImage preview :id="item.file_id" :alt="item.title"/></div><form class="judge-form" @submit.prevent="save(item)"><div><span :class="['status',item.status.toLowerCase()]"><span class="status-dot"></span>{{statusName[item.status]}}</span></div><p>{{item.competition_title}}</p><h2>{{item.title}}</h2><p class="prose">{{item.description}}</p><label :for="`score-${item.assignment_id}`">综合评分<input :id="`score-${item.assignment_id}`" v-model="item.score" type="number" required min="0" max="100" step="0.01" :disabled="item.status!=='JUDGING'||saving===item.assignment_id" placeholder="0—100"></label><label :for="`comment-${item.assignment_id}`">评审意见<textarea :id="`comment-${item.assignment_id}`" v-model="item.comment" required maxlength="1000" :disabled="item.status!=='JUDGING'||saving===item.assignment_id" placeholder="从主题表达、视觉语言和完成度等方面提出意见"></textarea></label><div><button v-if="item.status==='JUDGING'" class="button primary" :disabled="saving!==null">{{saving===item.assignment_id?'正在保存…':'保存评分'}}</button><span v-else class="muted">结果已发布，评分已冻结。</span></div></form></article></div></div></section></template>
