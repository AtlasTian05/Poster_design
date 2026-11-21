<script setup>
import {ref,watch} from 'vue'
import api,{auth} from '@/utils/request'
const props=defineProps({id:[Number,String],alt:{type:String,default:''},preview:Boolean})
const src=ref(''),failed=ref(false),attempt=ref(0),viewer=ref()
watch(()=>[props.id,auth.token,attempt.value],async([id],_,cleanup)=>{
 let active=true,url='';viewer.value?.close();src.value='';failed.value=false
 cleanup(()=>{active=false;if(url)URL.revokeObjectURL(url)})
 if(!id)return
 try{const blob=await api.get(`/files/${id}`,{responseType:'blob',silent:true});if(active){url=URL.createObjectURL(blob);src.value=url}}
 catch{if(active)failed.value=true}
},{immediate:true})
function open(){if(src.value)viewer.value?.showModal()}
</script>
<template>
 <div class="poster-image">
  <button v-if="src&&preview" type="button" class="image-preview-trigger" :aria-label="`查看大图：${alt||'海报'}`" @click="open"><img :src="src" :alt="alt" loading="lazy"><span class="image-zoom" aria-hidden="true">⤢</span></button>
  <img v-else-if="src" :src="src" :alt="alt" loading="lazy">
  <button v-else-if="failed&&preview" type="button" class="image-retry" aria-label="图片加载失败，重新加载" @click="attempt++">重新加载</button>
  <div v-else class="image-placeholder" :aria-label="failed?'图片暂不可用':'图片加载中'"></div>
  <dialog v-if="preview" ref="viewer" class="image-viewer" :aria-label="alt||'海报大图'" @click="e=>{if(e.target===viewer)viewer.close()}">
   <button type="button" class="image-viewer-close" aria-label="关闭大图" @click="viewer.close()">关闭 ×</button>
   <img :src="src||undefined" :alt="alt||'海报大图'">
  </dialog>
 </div>
</template>
