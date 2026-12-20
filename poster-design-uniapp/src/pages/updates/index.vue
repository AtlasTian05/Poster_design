<script setup>
import {computed,ref} from 'vue'
import {onLoad} from '@dcloudio/uni-app'
import {request} from '../../api'
import PosterImage from '../../components/PosterImage.vue'

const kind=ref('news'),page=ref(1),items=ref([]),total=ref(0),pageSize=ref(12),loading=ref(true),failed=ref(false),article=ref(null),articleId=ref('')
const pageCount=computed(()=>Math.max(1,Math.ceil(total.value/pageSize.value)))
const paragraphs=computed(()=>(article.value?.content||'').trim().split(/\r?\n(?:[ \t]*\r?\n)+/).filter(Boolean))
let serial=0
const endpoint=()=>kind.value==='news'?'/news':'/public-announcements'
const date=item=>(item?.published_at||item?.updated_at||'').slice(0,10)

async function load() {
 const version=++serial
 const id=articleId.value
 loading.value=true
 failed.value=false
 try {
  const data=await request(endpoint()+(id?'/'+id:'?page='+page.value),'GET',undefined,{silent:true})
  if (version!==serial) return
  if(id) article.value=data
  else { items.value=data.items; total.value=data.total; pageSize.value=data.pageSize }
 } catch { if(version===serial)failed.value=true }
 finally { if(version===serial)loading.value=false }
}
function select(value) {
 if(kind.value===value)return
 kind.value=value
 page.value=1
 load()
}
function turnPage(next) {
 page.value=next
 uni.pageScrollTo({scrollTop:0,duration:0})
 load()
}
function open(id) {
 uni.navigateTo({url:'/pages/updates/index?kind='+kind.value+'&id='+id})
}
function backToList() {
 if(getCurrentPages().length>1)uni.navigateBack()
 else uni.redirectTo({url:'/pages/updates/index?kind='+kind.value})
}
onLoad(options=>{kind.value=options.kind==='announcements'?'announcements':'news';articleId.value=options.id||'';load()})
</script>

<template>
 <view class="page updates-page">
  <view v-if="!articleId" class="updates-toolbar">
   <view class="updates-tabs" :class="{announcements:kind==='announcements'}">
   <view class="updates-thumb"></view>
   <button :class="{selected:kind==='news'}" :aria-pressed="kind==='news'" @click="select('news')">平台新闻</button>
   <button :class="{selected:kind==='announcements'}" :aria-pressed="kind==='announcements'" @click="select('announcements')">赛事公告</button>
   </view>
   <text v-if="!loading&&!failed" class="update-count">共 {{total}} 条</text>
  </view>
  <button v-else class="article-back" @click="backToList">‹ {{kind==='news'?'平台新闻':'赛事公告'}}</button>
  <view v-if="loading" class="state" role="status">正在加载内容…</view>
  <view v-else-if="failed" class="state"><view>暂时无法加载内容</view><button class="gap" @click="load()">重新加载</button></view>
  <view v-else-if="article" class="update-article">
   <view class="article-header">
    <view class="article-title">{{article.title}}</view>
    <view v-if="date(article)" class="article-date">{{kind==='news'?'发布于':'更新于'}} {{date(article)}}</view>
    <navigator v-if="article.competition_id" class="article-source" :url="'/pages/detail/index?id='+article.competition_id">{{article.competition_title}} ↗</navigator>
   </view>
   <view class="article-body">
    <view v-if="article.cover_id" class="article-cover"><PosterImage :id="article.cover_id" mode="aspectFit" preview /></view>
    <view v-for="(paragraph,index) in paragraphs" :key="index" class="article-paragraph">{{paragraph}}</view>
   </view>
  </view>
  <template v-else>
   <view v-if="!items.length" class="state">暂无已发布的内容。</view>
   <view v-else class="updates-feed">
    <button v-for="item in items" :key="item.id" class="update-row" :aria-label="item.competition_title?`${item.title} · ${item.competition_title}`:item.title" @click="open(item.id)">
     <view v-if="item.cover_id" class="update-cover"><PosterImage :id="item.cover_id" mode="aspectFit" /></view>
     <view class="update-main">
      <view class="update-title">{{item.title}}</view>
      <view v-if="item.competition_title" class="update-competition">{{item.competition_title}}</view>
      <view v-if="item.summary" class="update-summary">{{item.summary}}</view>
      <view class="update-meta"><text>{{date(item)}}</text><text class="update-arrow" aria-hidden="true">›</text></view>
     </view>
    </button>
   </view>
   <view v-if="pageCount>1" class="updates-pages"><button :disabled="page===1" @click="turnPage(page-1)">上一页</button><text>{{page}} / {{pageCount}}</text><button :disabled="page>=pageCount" @click="turnPage(page+1)">下一页</button></view>
  </template>
 </view>
</template>

<style scoped>
.updates-page{padding-top:24rpx}
.updates-toolbar{display:flex;align-items:center;justify-content:space-between;gap:14rpx;padding-bottom:18rpx;border-bottom:2rpx solid var(--ink)}
.update-count,.updates-pages text{color:var(--muted);font-size:23rpx;white-space:nowrap}
.updates-tabs{position:relative;display:grid;grid-template-columns:repeat(2,minmax(0,1fr));padding:7rpx;border:1rpx solid var(--line);border-radius:18rpx;background:var(--soft);overflow:hidden;min-width:0}
.updates-thumb{position:absolute;top:7rpx;bottom:7rpx;left:7rpx;width:calc((100% - 14rpx)/2);border-radius:12rpx;background:var(--surface);box-shadow:0 2rpx 8rpx #142c4f20;transition:transform .23s ease}
.updates-tabs.announcements .updates-thumb{transform:translateX(100%)}
.updates-tabs button{width:100%;min-height:76rpx;padding:13rpx 19rpx;background:transparent;color:var(--muted);font-size:25rpx;white-space:nowrap}
.updates-tabs button.selected{color:var(--accent);font-weight:650}
.updates-feed{background:var(--surface);border-inline:1rpx solid var(--line)}
.update-row{width:100%;display:flex;align-items:flex-start;gap:20rpx;padding:27rpx 24rpx 20rpx;border-radius:0;border-bottom:1rpx solid var(--line);text-align:left;line-height:1.4}
.update-cover{width:120rpx;aspect-ratio:3/4;flex-shrink:0;overflow:hidden;border-radius:8rpx;background:var(--soft)}
.update-main{flex:1;min-width:0}
.update-title{font-size:32rpx;font-weight:700;overflow-wrap:anywhere}
.update-competition,.article-source{margin-top:8rpx;font-size:24rpx;color:var(--accent);overflow-wrap:anywhere}
.update-summary{display:-webkit-box;-webkit-line-clamp:2;-webkit-box-orient:vertical;overflow:hidden;margin-top:9rpx;color:var(--muted);font-size:25rpx;line-height:1.62;overflow-wrap:anywhere}
.update-meta{display:flex;align-items:center;justify-content:space-between;gap:12rpx;margin-top:11rpx;font-size:23rpx;color:var(--muted);font-variant-numeric:tabular-nums}
.update-arrow{color:var(--accent);font-size:37rpx;line-height:1}
.updates-pages{display:flex;justify-content:center;align-items:center;gap:20rpx;margin-top:30rpx}
.updates-pages button{min-height:88rpx;padding:14rpx 20rpx;border:1rpx solid var(--line);font-size:25rpx}
.article-back{display:inline-flex;align-items:center;min-height:78rpx;margin-bottom:10rpx;padding:0 4rpx;background:transparent;color:var(--accent);font-size:26rpx}
.update-article{background:var(--surface);border:1rpx solid var(--line);border-top:5rpx solid var(--accent);padding:27rpx 24rpx 34rpx}
.article-header{padding-bottom:25rpx;border-bottom:1rpx solid var(--line)}
.article-title{font-size:44rpx;font-weight:700;line-height:1.38;overflow-wrap:anywhere}
.article-date{margin-top:14rpx;color:var(--muted);font-size:24rpx}
.article-body{margin-top:27rpx;font-size:30rpx;line-height:1.9;color:var(--ink);overflow-wrap:anywhere}
.article-cover{width:62%;max-width:320rpx;aspect-ratio:3/4;margin:0 auto 24rpx;overflow:hidden;border-radius:10rpx;background:var(--soft)}
.article-paragraph{white-space:pre-wrap}.article-paragraph+.article-paragraph{margin-top:1em}
</style>
