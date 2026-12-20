<script setup>
import SlidingGroup from '@/components/SlidingGroup.vue'
import {ref,onMounted,watch} from 'vue'
import {useRoute,useRouter} from 'vue-router'
import api,{statusName,dateText} from '@/utils/request'
import PosterImage from '@/components/PosterImage.vue'
const route=useRoute(),router=useRouter()
const callsHeading=ref(null)
const recommendations=ref([]),items=ref([]),q=ref(''),category=ref(''),status=ref(''),page=ref(1),loading=ref(true),failed=ref(false)
const categories=['全部','公益','文化','字体','校园','影像']
let serial=0
async function load(){
 const current=++serial;loading.value=true;failed.value=false
 try{const data=await api.get('/competitions',{params:{q:q.value,category:category.value,status:status.value,page:page.value},silent:true});if(current===serial)items.value=data.items}
 catch{if(current===serial)failed.value=true}
 finally{if(current===serial)loading.value=false}
}
function apply(reset=true){
 if(reset)page.value=1
 const query={};if(q.value.trim())query.q=q.value.trim();if(category.value)query.category=category.value;if(status.value)query.status=status.value;if(page.value>1)query.page=String(page.value)
 if(JSON.stringify(query)===JSON.stringify(route.query))load();else router.replace({query})
}
function reset(){q.value='';category.value='';status.value='';apply()}
function choose(value){category.value=value==='全部'?'':value;apply()}
function browseCalls(){
 const heading=callsHeading.value
 if(!heading)return
 heading.focus({preventScroll:true})
 heading.scrollIntoView({block:'start'})
}
watch(()=>route.fullPath,()=>{
 q.value=typeof route.query.q==='string'?route.query.q.slice(0,80):''
 category.value=categories.includes(route.query.category)?route.query.category:''
 status.value=['OPEN','JUDGING','PUBLISHED'].includes(route.query.status)?route.query.status:''
 page.value=Math.max(1,Math.min(10000,Math.floor(Number(route.query.page)||1)));load()
},{immediate:true})
onMounted(async()=>{try{recommendations.value=await api.get('/competitions/recommendations',{silent:true})}catch{}})
</script>
<template><div class="home-page">
 <section class="discovery-banner" aria-labelledby="discovery-title">
  <img class="discovery-banner-image" src="/images/gallery-hero.webp" alt="" fetchpriority="high">
  <div class="discovery-banner-content page">
   <h1 id="discovery-title">海报竞赛</h1>
   <div class="discovery-banner-actions">
    <a class="button banner-primary" href="#calls" @click.prevent="browseCalls">浏览赛事 <span aria-hidden="true">↓</span></a>
    <RouterLink class="button banner-secondary" to="/gallery">进入作品展 <span aria-hidden="true">↗</span></RouterLink>
   </div>
   <a class="discovery-photo-credit" href="https://www.pexels.com/photo/interior-of-an-art-museum-17218992/" target="_blank" rel="noreferrer">摄影 Franco Garcia / Pexels</a>
  </div>
 </section>
 <section v-if="recommendations.length" class="recommendations page"><div class="recommendation-heading"><div><h2>推荐赛事</h2></div><a href="#calls" class="accent" @click.prevent="browseCalls">全部赛事 ↓</a></div><div class="recommendation-grid"><RouterLink v-for="item in recommendations" :key="item.id" :to="`/competitions/${item.id}`" class="recommendation-card"><div class="recommendation-cover"><PosterImage :id="item.cover_id" :alt="item.title"/></div><div class="recommendation-copy"><span class="recommendation-reason">{{item.recommendation_reason}}</span><h3>{{item.title}}</h3><span class="muted">{{item.category}} · {{statusName[item.status]}}</span></div><span aria-hidden="true">↗</span></RouterLink></div></section>
 <section id="calls" class="discovery page" aria-labelledby="calls-heading"><div class="section-heading"><div><h2 id="calls-heading" ref="callsHeading" tabindex="-1">全部赛事</h2></div><form class="search" @submit.prevent="apply()"><input id="search" v-model="q" maxlength="80" placeholder="搜索赛事名称" aria-label="搜索赛事"><button v-if="q" type="button" aria-label="清空搜索" @click="q='';apply()">×</button><button aria-label="搜索赛事" type="submit">搜索 <span aria-hidden="true">↗</span></button></form></div>
 <div class="filter-bar"><SlidingGroup class="category-tabs" role="group" aria-label="赛事类别" :selection="category"><button v-for="cat in categories" :key="cat" :class="{active:(category||'全部')===cat}" :aria-pressed="(category||'全部')===cat" @click="choose(cat)">{{cat}}</button></SlidingGroup><select id="status-filter" v-model="status" aria-label="赛事状态" @change="apply()"><option value="">全部状态</option><option value="OPEN">征集中</option><option value="JUDGING">评审中</option><option value="PUBLISHED">已公布</option></select></div>
 <div v-if="q||category||status" class="filter-summary"><span class="muted">{{q?'关键词：'+q+' · ':''}}{{category||'全部类别'}} · {{statusName[status]||'全部状态'}}</span><button class="text-button accent" @click="reset">重置筛选</button></div><div v-if="loading" class="loading-state" role="status">正在加载赛事…</div><div v-else-if="failed" class="empty-state"><h3>赛事暂时无法加载</h3><button class="button" @click="load()">重新加载</button></div>
 <div v-else-if="!items.length" class="empty-state"><h3>暂时没有符合条件的赛事</h3><p>试试其他类别，或换个关键词。</p><button class="button" @click="reset">查看全部赛事</button></div>
 <div v-else class="competition-grid"><RouterLink v-for="item in items" :key="item.id" :to="`/competitions/${item.id}`" class="competition-card"><div class="card-cover"><PosterImage :id="item.cover_id" :alt="item.title"/><span :class="['status',item.status.toLowerCase()]"><span class="status-dot"></span>{{statusName[item.status]}}</span><span class="card-arrow" aria-hidden="true">↗</span></div><div class="card-body"><div class="card-meta"><span>{{item.category}} / 海报设计</span><span>{{item.entry_count}} 份投稿</span></div><h3>{{item.title}}</h3><div class="card-bottom"><span>截止 {{dateText(item.deadline)}}</span><span class="card-action">查看赛事 <span aria-hidden="true">→</span></span></div></div></RouterLink></div>
 <div v-if="!loading&&(page>1||items.length===24)" class="pagination"><button :disabled="page===1" @click="page--;apply(false)">上一页</button><span>第 {{page}} 页</span><button :disabled="items.length<24" @click="page++;apply(false)">下一页</button></div>
 </section>
</div></template>
