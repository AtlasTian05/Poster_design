<script setup>
import {onShow} from '@dcloudio/uni-app'
import {auth,request,session} from '../../api'
onShow(async()=>{if(auth.token)try{auth.user=await request('/me')}catch{}})
function logout(){uni.showModal({title:'退出登录',content:'确定退出当前账号吗？',success:r=>{if(r.confirm)session(null)}})}
</script>
<template><view class="page"><view class="title">个人中心</view><view v-if="auth.user" class="panel gap"><view class="avatar">{{auth.user.display_name?.slice(0,1)}}</view><view class="name">{{auth.user.display_name}}</view><view class="muted">@{{auth.user.username}}</view><button class="gap" @click="uni.switchTab({url:'/pages/mine/index'})">我的参赛记录 →</button><button class="gap" @click="logout">退出登录</button></view><view v-else class="panel gap"><view class="muted">登录后查看账号与参赛记录。</view><button class="primary gap" @click="uni.navigateTo({url:'/pages/login/index'})">登录 / 注册</button></view><view class="about"><view>见形</view><text>海报竞赛</text></view></view></template>
<style scoped>.panel{text-align:center;padding:45rpx 30rpx}.avatar{width:120rpx;height:120rpx;margin:auto;background:var(--soft);color:var(--accent);font-size:50rpx;font-weight:600;line-height:120rpx;border-radius:50%}.name{font-size:38rpx;font-weight:600;margin:25rpx 0 10rpx}.about{text-align:center;color:var(--muted);font-size:24rpx;margin-top:80rpx}.about view{font-size:35rpx;font-weight:600;margin-bottom:15rpx}</style>
