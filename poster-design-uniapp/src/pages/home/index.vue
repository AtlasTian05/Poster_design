<script setup>
import {ref} from 'vue'
import {onLoad,onShow,onPullDownRefresh} from '@dcloudio/uni-app'
import {request,statusName,dateText} from '../../api'
import PosterImage from '../../components/PosterImage.vue'
const recommendations=ref([]),items=ref([]),q=ref(''),category=ref('全部'),status=ref(''),loading=ref(true),failed=ref(false),appendFailed=ref(false),page=ref(1),more=ref(false)
const resetting=ref(true)
const categories=['全部','公益','文化','字体','校园','影像']
const statuses=[{label:'全部状态',value:''},{label:'征集中',value:'OPEN'},{label:'评审中',value:'JUDGING'},{label:'已公布',value:'PUBLISHED'}]
let serial=0
async function load(reset=true){
 if(!reset&&loading.value)return
 const current=++serial,target=reset?1:page.value+1
 resetting.value=reset;loading.value=true;failed.value=false;appendFailed.value=false
 try{
  const data=await request('/competitions?q='+encodeURIComponent(q.value.trim())+'&category='+encodeURIComponent(category.value==='全部'?'':category.value)+'&status='+status.value+'&page='+target,'GET',undefined,{silent:true})
  if(current!==serial)return
  items.value=reset?data.items:[...items.value,...data.items];page.value=target;more.value=data.items.length===24
 }catch{if(current===serial){if(reset)failed.value=true;else appendFailed.value=true}}
 finally{if(current===serial){loading.value=false;uni.stopPullDownRefresh()}}
}
function choose(cat){category.value=cat;load()}
function resetFilters(){q.value='';category.value='全部';status.value='';load()}
function changeStatus(e){status.value=statuses[Number(e.detail.value)].value;load()}
function detail(id){uni.navigateTo({url:'/pages/detail/index?id='+id})}
function browseCalls(){uni.pageScrollTo({selector:'#home-calls',duration:0})}
onShow(async()=>{try{recommendations.value=await request('/competitions/recommendations','GET',undefined,{silent:true})}catch{}})
onLoad(()=>load());onPullDownRefresh(()=>load())
</script>
<template>
 <view class="home">
  <view class="home-banner">
   <image class="home-banner-image" src="/static/gallery-hero.jpg" mode="aspectFill" />
   <view class="home-banner-shade"></view>
   <view class="home-banner-content">
    <view class="home-title">海报竞赛</view>
    <view class="home-banner-actions">
     <button class="home-browse" hover-class="home-browse-hover" @click="browseCalls">浏览赛事 ↓</button>
     <navigator class="home-gallery" open-type="switchTab" url="/pages/gallery/index">进入作品展 ↗</navigator>
    </view>
   </view>
   <text class="home-photo-credit">摄影 Franco Garcia / Pexels</text>
  </view>

  <view class="page home-content">
   <view class="home-news">
    <navigator class="link" url="/pages/updates/index">新闻与公告 →</navigator>
   </view>
   <view v-if="recommendations.length" class="recommend-block">
    <view class="section-title">推荐赛事</view>
    <scroll-view scroll-x class="recommend-scroll">
     <view class="recommend-row">
      <view v-for="r in recommendations" :key="r.id" class="recommend-card" @click="detail(r.id)">
       <view class="recommend-cover"><PosterImage :id="r.cover_id" /></view>
       <view class="recommend-copy">
        <text>{{r.recommendation_reason}}</text>
        <view>{{r.title}}</view>
        <text>{{r.category}} · {{statusName[r.status]}}</text>
       </view>
      </view>
     </view>
    </scroll-view>
   </view>

   <view id="home-calls" class="section-title calls-title">全部赛事</view>
   <view class="search">
    <input v-model="q" placeholder="搜索赛事名称" maxlength="80" confirm-type="search" @confirm="load()" />
    <button v-if="q" aria-label="清空搜索" @click="q='';load()">×</button>
    <button @click="load()">搜索</button>
   </view>
   <scroll-view scroll-x class="categories">
    <view class="category-row">
     <text v-for="cat in categories" :key="cat" :class="['category',{active:category===cat}]" @click="choose(cat)">{{cat}}</text>
    </view>
   </scroll-view>
   <view class="row filter-row">
    <picker :range="statuses" range-key="label" @change="changeStatus">
     <view class="status-picker">{{statusName[status]||'全部状态'}} ⌄</view>
    </picker>
    <button v-if="q||category!=='全部'||status" class="reset-filter" @click="resetFilters">重置筛选</button>
   </view>
   <view v-if="loading&&resetting" class="state">正在加载赛事…</view>
   <view v-else-if="failed" class="state">
    <view>赛事暂时无法加载</view>
    <button class="gap" @click="load()">重新加载</button>
   </view>
   <view v-else-if="!items.length" class="state">
    <view>没有找到符合条件的赛事</view>
    <button class="gap" @click="resetFilters">查看全部赛事</button>
   </view>
   <view v-else class="grid">
    <view v-for="item in items" :key="item.id" class="card" @click="detail(item.id)">
     <view class="cover">
      <PosterImage :id="item.cover_id" mode="aspectFit" />
      <text :class="['tag',item.status.toLowerCase()]">{{statusName[item.status]}}</text>
     </view>
     <view class="info">
      <text class="meta">{{item.category}} / 海报设计</text>
      <view class="name">{{item.title}}</view>
      <view class="date">截止 {{dateText(item.deadline)}}</view>
     </view>
    </view>
   </view>
   <view v-if="appendFailed" class="state">加载失败，已保留当前列表</view>
   <button v-if="more||appendFailed" class="gap" :disabled="loading" @click="load(false)">{{loading?'正在加载…':appendFailed?'重试加载':'加载更多'}}</button>
  </view>
 </view>
</template>

<style scoped>
.home-banner{position:relative;display:flex;align-items:center;justify-content:center;min-height:596rpx;background:#101d31;color:#f5f8ff}
.home-banner-image,.home-banner-shade{position:absolute;top:0;left:0;width:100%;height:100%}
.home-banner-shade{background:linear-gradient(0deg,#080e18ed 0%,#0915239e 50%,#0b192133 100%)}
.home-banner-content{position:relative;width:100%;padding:88rpx 28rpx;text-align:center}
.home-title{font-size:72rpx;font-weight:750;line-height:1.2;letter-spacing:4rpx}
.home-banner-actions{display:flex;justify-content:center;flex-wrap:wrap;gap:18rpx;margin-top:37rpx}
.home-browse,.home-gallery{display:flex;align-items:center;justify-content:center;min-height:92rpx;border-radius:12rpx;padding:17rpx 23rpx;font-size:26rpx;font-weight:600;line-height:1.4}
.home-browse{background:#fff;color:#101923}
.home-browse-hover{background:#dce9ff}
.home-gallery{border:1rpx solid #dce9ff80;background:#10192345;color:#f5f8ff}
.home-photo-credit{position:absolute;bottom:16rpx;right:28rpx;color:#d9e7f9;font-size:20rpx}
.home-content{padding-top:26rpx}
.home-news{display:flex;justify-content:flex-end}
.home-news .link{display:flex;align-items:center;min-height:76rpx;padding-left:20rpx}
.calls-title{margin-top:44rpx}
.search{display:flex;margin:22rpx 0 23rpx;background:var(--surface);border:1rpx solid var(--line);border-radius:12rpx;overflow:hidden}
.search input{border:0;flex:1;min-width:0}
.search:focus-within{border-color:var(--accent)}
.search button{font-size:25rpx;color:var(--accent);white-space:nowrap}
.categories{width:100%;white-space:nowrap}
.category-row{display:flex;gap:9rpx}
.category{display:flex;align-items:center;min-height:82rpx;font-size:24rpx;padding:10rpx 23rpx;color:var(--muted)}
.category.active{background:var(--ink);color:var(--surface);border-radius:10rpx}
.grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:25rpx 20rpx}
.card{background:var(--surface);border:1rpx solid var(--line);border-radius:14rpx;overflow:hidden}
.cover{aspect-ratio:3/4;position:relative}
.tag{position:absolute;top:14rpx;left:14rpx;background:var(--surface);color:var(--success);font-size:22rpx;padding:7rpx 12rpx;border-radius:7rpx}
.tag.judging{color:#775816}
.tag.published{color:var(--muted)}
.info{padding:19rpx 16rpx}
.meta,.date{font-size:23rpx;color:var(--muted)}
.name{font-size:27rpx;font-weight:650;line-height:1.5;margin:10rpx 0 15rpx;min-height:81rpx;overflow-wrap:anywhere}
.date{border-top:1rpx solid var(--line);padding-top:15rpx}
.recommend-block .section-title{margin:13rpx 0 22rpx}
.recommend-scroll{width:100%;white-space:nowrap}
.recommend-row{display:flex;gap:20rpx}
.recommend-card{display:flex;gap:18rpx;flex-shrink:0;width:560rpx;border:1rpx solid var(--line);border-radius:14rpx;background:var(--surface);padding:18rpx;white-space:normal}
.recommend-cover{width:100rpx;height:140rpx;flex-shrink:0;border-radius:8rpx;overflow:hidden}
.recommend-copy{display:flex;flex-direction:column;justify-content:center;gap:12rpx;min-width:0}
.recommend-copy>text{font-size:24rpx;color:var(--muted)}
.recommend-copy>text:first-child{color:var(--accent)}
.recommend-copy>view{font-size:26rpx;font-weight:600;line-height:1.5;overflow-wrap:anywhere}
.filter-row{margin-block:10rpx 21rpx;min-height:88rpx}
.status-picker{padding:22rpx 0;font-size:26rpx}
.reset-filter{background:transparent;color:var(--accent);font-size:26rpx;padding:20rpx 0}
</style>
