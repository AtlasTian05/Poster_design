<script setup>
import {ref,computed,watch,onMounted,onUnmounted} from 'vue'
import api,{notify,auth} from '@/utils/request'
import PosterImage from '@/components/PosterImage.vue'
const props=defineProps({competitionId:[Number,String],entry:Object})
const emit=defineEmits(['close','saved'])
const dialog=ref(),title=ref(props.entry?.title||''),description=ref(props.entry?.description||''),fileId=ref(props.entry?.file_id||null)
const busy=ref(false),uploading=ref(false),progress=ref(0),confirmClose=ref(false),draft=ref(null),draftStored=ref(false)
const initial=JSON.stringify({title:title.value,description:description.value,fileId:fileId.value})
const key=`jianxing.draft.${auth.user?.id}.${props.competitionId}.${props.entry?.entry_id||'new'}`
const payload=()=>({title:title.value,description:description.value,fileId:fileId.value})
const dirty=computed(()=>JSON.stringify(payload())!==initial)
let committed=false
function discardDraft(){try{sessionStorage.removeItem(key)}catch{}draft.value=null;draftStored.value=false}
function saveDraft(){if(committed||draft.value)return;try{if(dirty.value){sessionStorage.setItem(key,JSON.stringify(payload()));draftStored.value=true}else{sessionStorage.removeItem(key);draftStored.value=false}}catch{draftStored.value=false}}
function restoreDraft(){const d=draft.value;draft.value=null;title.value=d.title;description.value=d.description;fileId.value=d.fileId;saveDraft()}
watch([title,description,fileId],saveDraft)
function close(){if(busy.value||uploading.value)return;if(dirty.value)confirmClose.value=true;else emit('close')}
function beforeUnload(e){if(dirty.value&&!committed){e.preventDefault();e.returnValue=''}}
async function upload(event){
 const file=event.target.files?.[0];if(!file||busy.value||uploading.value)return
 if(!['image/png','image/jpeg'].includes(file.type)||file.size>8*1024*1024){notify('请选择不超过 8 MB 的 PNG 或 JPEG 图片','error');event.target.value='';return}
 uploading.value=true;progress.value=0
 try{const data=new FormData();data.append('file',file);fileId.value=(await api.post('/files',data,{onUploadProgress:e=>{if(e.total)progress.value=Math.min(100,Math.round(e.loaded/e.total*100))}})).id}
 catch{}finally{uploading.value=false;event.target.value=''}
}
async function submit(){
 if(busy.value||uploading.value)return
 if(!title.value.trim()||!description.value.trim()){notify('请填写作品名称和设计说明','error');return}
 if(!fileId.value){notify('请先上传海报','error');return}
 busy.value=true
 try{const data={...payload(),title:title.value.trim(),description:description.value.trim()};if(props.entry)await api.put(`/me/entries/${props.entry.entry_id}/work`,data);else await api.post(`/competitions/${props.competitionId}/entries`,data);committed=true;discardDraft();notify(props.entry?'作品已更新':'投稿成功');emit('saved');emit('close')}
 catch{}finally{busy.value=false}
}
onMounted(()=>{try{const d=JSON.parse(sessionStorage.getItem(key));if(d&&typeof d.title==='string'&&typeof d.description==='string'&&(d.fileId==null||Number.isInteger(d.fileId)))draft.value=d}catch{}dialog.value.showModal();window.addEventListener('beforeunload',beforeUnload)})
onUnmounted(()=>{dialog.value?.close();window.removeEventListener('beforeunload',beforeUnload)})
</script>
<template>
 <dialog ref="dialog" class="modal" @cancel.prevent="close">
  <form class="modal-inner" @submit.prevent="submit">
   <div class="modal-heading"><h2>{{entry?'修改作品':'提交作品'}}</h2><button type="button" class="modal-close" :disabled="busy||uploading" aria-label="关闭投稿窗口" @click="close">×</button></div>
   <div v-if="draft" class="draft-notice" role="status"><span>有未提交的草稿</span><div class="inline-actions"><button type="button" class="text-button accent" @click="restoreDraft">恢复草稿</button><button type="button" class="text-button" @click="discardDraft">舍弃草稿</button></div></div>
   <label for="work-title">作品名称<input id="work-title" v-model="title" :disabled="busy" required maxlength="80" placeholder="输入作品名称"></label>
   <label for="work-description"><span class="row-between">设计说明 <span class="form-hint">{{description.length}} / 1500</span></span><textarea id="work-description" v-model="description" :disabled="busy" required maxlength="1500" placeholder="创作立意、视觉表达与设计思路"></textarea></label>
   <label for="poster-file">海报文件<input id="poster-file" type="file" accept="image/png,image/jpeg" :disabled="uploading||busy" @change="upload"></label>
   <p class="form-hint">PNG / JPEG，最大 8 MB。个人或团队限投一份作品，由投稿者在截止前修改。</p>
   <div v-if="fileId" class="upload-preview"><PosterImage preview :id="fileId" :alt="title" /></div>
   <p v-if="uploading" class="muted" role="status">{{progress===100?'正在处理图片…':'正在上传图片 '+progress+'%…'}}</p>
   <p v-else-if="draftStored" class="form-hint" role="status">草稿已暂存于当前标签页</p>
   <div v-if="confirmClose" class="draft-notice" role="alert"><p>{{draftStored?'未提交内容已暂存，确定关闭？':'未提交内容将丢失，确定关闭？'}}</p><div class="inline-actions"><button type="button" class="button small" @click="confirmClose=false">继续编辑</button><button type="button" class="button small" :disabled="busy||uploading" @click="emit('close')">关闭窗口</button></div></div>
   <div class="modal-actions"><button class="button" type="button" :disabled="busy||uploading" @click="close">取消</button><button class="button primary" :disabled="busy||uploading||!!draft">{{busy?'正在提交…':entry?'保存修改':'确认投稿'}}</button></div>
  </form>
 </dialog>
</template>
