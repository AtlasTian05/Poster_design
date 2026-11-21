<script setup>
import {onMounted,onUnmounted} from 'vue'
import {useRouter} from 'vue-router'
import api,{auth,session,notice} from './utils/request'
const router=useRouter()
function logout(){session(null);router.push('/')}
function expired(){const route=router.currentRoute.value;if(route.meta.role)router.push({path:'/login',query:{redirect:route.fullPath}})}
onMounted(async()=>{window.addEventListener('session-expired',expired);if(auth.token)try{auth.user=await api.get('/me')}catch{}})
onUnmounted(()=>window.removeEventListener('session-expired',expired))
</script>
<template>
 <header class="site-header"><div class="header-inner"><RouterLink to="/" class="brand"><span class="brand-mark" aria-hidden="true">形</span><span>见形<span class="brand-sub">海报竞赛</span></span></RouterLink>
 <nav aria-label="主导航"><RouterLink to="/">发现赛事</RouterLink><RouterLink v-if="auth.user?.role==='PARTICIPANT'" to="/mine">我的参赛</RouterLink><RouterLink v-if="auth.user?.role==='JUDGE'" to="/judge">评审工作台</RouterLink><RouterLink v-if="auth.user?.role==='ADMIN'" to="/admin">赛事管理</RouterLink></nav>
 <div class="account"><template v-if="auth.user"><span class="avatar">{{auth.user.display_name?.slice(0,1)}}</span><span class="account-name">{{auth.user.display_name}}</span><button class="text-button" @click="logout">退出</button></template><RouterLink v-else class="button small primary" to="/login">登录 / 注册 <span aria-hidden="true">↗</span></RouterLink></div></div></header>
 <main><RouterView /></main>
 <footer class="site-footer"><div><span class="footer-brand">见形</span><span>海报竞赛</span></div><span>© {{new Date().getFullYear()}} 见形</span></footer>
 <div v-if="notice.message" role="status" :class="['toast',notice.kind]">{{notice.message}}</div>
</template>
