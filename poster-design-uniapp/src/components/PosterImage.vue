<script setup>
import {ref,watch} from 'vue'
import {image,auth,network} from '../api'
const props=defineProps({id:[Number,String],mode:{type:String,default:'aspectFill'},preview:Boolean})
const src=ref('')
watch(()=>[props.id,auth.token,network.base],async([id],_,cleanup)=>{let active=true;cleanup(()=>active=false);src.value='';if(id)try{const path=await image(id);if(active)src.value=path}catch{}},{immediate:true})
function open(e){if(props.preview&&src.value){e.stopPropagation?.();uni.previewImage({urls:[src.value],current:src.value})}}
</script>
<template><view class="poster"><image v-if="src" :src="src" :mode="mode" class="picture" @click="open"/></view></template>
<style scoped>.poster{width:100%;height:100%;background:var(--soft);overflow:hidden}.picture{width:100%;height:100%;display:block}</style>
