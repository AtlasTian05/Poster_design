<script setup>
import {ref,watch} from 'vue'
import {useRouter,useRoute} from 'vue-router'
import api,{auth,notify} from '@/utils/request'
const props=defineProps({competitionId:[Number,String]}),router=useRouter(),route=useRoute(),saved=ref(false),busy=ref(false),ready=ref(false)
let serial=0
watch(()=>[props.competitionId,auth.token],async()=>{const n=++serial;saved.value=false;ready.value=!auth.token;if(!auth.token)return;try{const r=await api.get(`/me/favorites/${props.competitionId}`,{silent:true});if(n===serial){saved.value=r.saved;ready.value=true}}catch{}},{immediate:true})
async function toggle(){if(!auth.token){router.push({path:'/login',query:{redirect:route.fullPath}});return}if(busy.value)return;busy.value=true;try{if(!ready.value){const r=await api.get(`/me/favorites/${props.competitionId}`);saved.value=r.saved;ready.value=true;}const r=await api[saved.value?'delete':'put'](`/me/favorites/${props.competitionId}`);saved.value=r.saved;notify(saved.value?'已收藏，可在我的收藏查看':'已取消收藏')}catch{}finally{busy.value=false}}
</script>
<template><button class="button" :disabled="busy" :aria-pressed="saved" @click="toggle">{{busy?'正在保存…':saved?'★ 已收藏':'☆ 收藏赛事'}}</button></template>
