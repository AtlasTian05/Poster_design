<script setup>
import {ref} from 'vue'
import {onShow} from '@dcloudio/uni-app'
import {request,auth,statusName,dateText} from '../../api'
import PosterImage from '../../components/PosterImage.vue'
const items=ref([]),total=ref(0),page=ref(1),loading=ref(true),failed=ref(false),busy=ref(false)
async function load(target=1){if(!auth.token){loading.value=false;items.value=[];return}loading.value=true;failed.value=false;try{const r=await request('/me/favorites?page='+target,'GET',undefined,{silent:true});if(!r.items.length&&target>1)return await load(target-1);items.value=r.items;total.value=r.total;page.value=target}catch{failed.value=true}finally{loading.value=false}}
async function remove(id){if(busy.value)return;busy.value=true;try{await request('/me/favorites/'+id,'DELETE');await load(page.value)}catch{}finally{busy.value=false}}
onShow(()=>load())
</script>
<template><view class="page"><view class="title">我的收藏</view><view v-if="!auth.token" class="state"><view>登录后查看收藏赛事</view><button class="gap primary" @click="uni.navigateTo({url:'/pages/login/index?redirect='+encodeURIComponent('/pages/favorites/index')})">去登录</button></view><view v-else-if="loading" class="state">正在加载收藏…</view><view v-else-if="failed" class="state"><view>收藏暂时无法加载</view><button class="gap" @click="load(page)">重新加载</button></view><view v-else-if="!items.length" class="state">暂无收藏赛事</view><template v-else><view v-for="c in items" :key="c.id" class="saved-card panel gap"><view class="saved-main" @click="uni.navigateTo({url:'/pages/detail/index?id='+c.id})"><view class="saved-cover"><PosterImage :id="c.cover_id"/></view><view><view class="art-title">{{c.title}}</view><view class="muted">{{c.category}} · {{statusName[c.status]}}</view><view class="muted">截止 {{dateText(c.deadline)}}</view></view></view><button class="gap" :disabled="busy" @click="remove(c.id)">取消收藏</button></view><view v-if="total>24" class="row gap"><button :disabled="page===1||loading" @click="load(page-1)">上一页</button><text>第 {{page}} 页</text><button :disabled="page*24>=total||loading" @click="load(page+1)">下一页</button></view></template></view></template>
<style scoped>.saved-main{display:flex;gap:24rpx;align-items:center}.saved-cover{width:130rpx;height:174rpx;flex-shrink:0}.saved-main>view:last-child{min-width:0}.saved-card button{font-size:25rpx;padding:18rpx}</style>
