<script setup>
import {ref,watch} from 'vue'
import {useRoute} from 'vue-router'
import api, {auth} from '@/utils/request'
import PosterImage from '@/components/PosterImage.vue'
const route=useRoute(),item=ref(null),loading=ref(true),failed=ref(false),saving=ref(false);let serial=0
async function load(){const n=++serial;loading.value=true;failed.value=false;try{const data=await api.get(`/gallery/${route.params.id}`,{silent:true});if(n===serial)item.value=data}catch{if(n===serial)failed.value=true}finally{if(n===serial)loading.value=false}}
async function toggleLike(){
 if(saving.value||!auth.token||!item.value)return
 const id=item.value.work_id, token=auth.token, version=serial
 saving.value=true
 try{
  const data=await api.request({method:item.value.liked?'delete':'put',url:`/gallery/${id}/like`})
  if(version===serial&&auth.token===token)Object.assign(item.value,data)
 }catch{}finally{saving.value=false}
}
watch(()=>[route.params.id,auth.token],load,{immediate:true})
</script>
<template><section class="page discovery-page"><div class="breadcrumb"><RouterLink to="/gallery">作品展</RouterLink><span>/</span><span>作品详情</span></div><div v-if="loading" class="loading-state">正在加载作品…</div><div v-else-if="failed" class="empty-state"><h2>作品尚未公开或暂时无法加载</h2><button class="button" @click="load">重新加载</button></div><div v-else-if="item" class="detail-grid"><div class="detail-cover"><PosterImage preview :id="item.file_id" :alt="item.title"/></div><div class="detail-content"><span class="status">{{item.category}} · 已公开</span><h1>{{item.title}}</h1><p>创作者 · {{item.display_name}}</p><div class="detail-meta"><span>第 {{item.rank_no}} 名 · {{Number(item.average_score).toFixed(2)}} 分</span><span>{{item.award_label||'入围作品'}}</span></div>
 <div class="inline-actions">
  <button v-if="auth.token" class="button" :aria-pressed="item.liked" :disabled="saving" @click="toggleLike">{{item.liked?'取消点赞':'点赞'}} · {{item.like_count}}</button>
  <RouterLink v-else class="button" :to="{path:'/login',query:{redirect:route.fullPath}}">登录后点赞 · {{item.like_count}}</RouterLink>
 </div>
 <h2>设计说明</h2><div class="prose">{{item.description}}</div><RouterLink class="button" :to="`/competitions/${item.competition_id}`">查看赛事与完整结果 ↗</RouterLink></div></div></section></template>
