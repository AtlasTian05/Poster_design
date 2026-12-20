<script setup>
import {ref} from 'vue'
import {onLoad,onShow} from '@dcloudio/uni-app'
import {request,auth} from '../../api'
import PosterImage from '../../components/PosterImage.vue'
const id=ref(''),item=ref(null),loading=ref(true),failed=ref(false),busy=ref(false)
async function load(){loading.value=true;failed.value=false;try{item.value=await request('/gallery/'+id.value,'GET',undefined,{silent:true})}catch{failed.value=true}finally{loading.value=false}}
async function toggleLike(){
 if(!auth.token){uni.navigateTo({url:'/pages/login/index?redirect='+encodeURIComponent('/pages/artwork/index?id='+id.value)});return}
 if(busy.value)return
 busy.value=true
 const token=auth.token
 try{const data=await request('/gallery/'+id.value+'/like',item.value.liked?'DELETE':'PUT');if(token===auth.token)Object.assign(item.value,data)}catch{}finally{busy.value=false}
}
onLoad(o=>{id.value=o.id||''})
onShow(()=>{if(id.value)load()})
</script>
<template><view class="page"><view v-if="loading" class="state">正在加载作品…</view><view v-else-if="failed" class="state"><view>作品尚未公开或暂时无法加载</view><button class="gap" @click="load">重新加载</button></view><template v-else-if="item"><view class="work-cover"><PosterImage preview :id="item.file_id" mode="aspectFit"/></view><view class="badge gap">{{item.category}} · 已公开</view><view class="title">{{item.title}}</view><view class="muted">创作者 · {{item.display_name}}</view><view class="panel gap">第 {{item.rank_no}} 名 · {{Number(item.average_score).toFixed(2)}} 分<view class="link gap">{{item.award_label||'入围作品'}}</view></view><button class="gap" :disabled="busy" @click="toggleLike">{{item.liked?'取消点赞':'点赞'}} · {{item.like_count}}</button><view class="section-title">设计说明</view><view class="work-description">{{item.description}}</view><button class="primary gap" @click="uni.navigateTo({url:'/pages/detail/index?id='+item.competition_id})">查看赛事与完整结果 ↗</button></template></view></template>
<style scoped>.work-cover{height:760rpx;max-width:570rpx;margin:auto}.work-description{white-space:pre-line;font-size:28rpx;line-height:1.9}</style>
