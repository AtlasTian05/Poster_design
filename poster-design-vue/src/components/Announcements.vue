<script setup>
import {ref,watch} from 'vue'
import api from '@/utils/request'
const props=defineProps({competitionId:[String,Number]})
const items=ref([]),failed=ref(false)
async function load(){failed.value=false;try{items.value=await api.get(`/competitions/${props.competitionId}/announcements`,{silent:true})}catch{failed.value=true}}
watch(()=>props.competitionId,load,{immediate:true})
</script>
<template><section v-if="items.length||failed" class="public-announcements"><div class="section-heading"><div><h2>赛事公告</h2></div></div><p v-if="failed" class="muted">公告暂时无法加载。<button class="text-button accent" @click="load">重试</button></p><details v-for="a in items" v-else :key="a.id" class="public-announcement"><summary><span>{{a.title}}</span><time>{{String(a.updated_at).slice(0,10)}}</time></summary><p>{{a.content}}</p></details></section></template>
