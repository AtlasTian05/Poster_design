<script setup>
import {ref,watch,computed} from 'vue'
import {onLoad,onBackPress} from '@dcloudio/uni-app'
import {auth,network,request,upload,loginRequired} from '../../api'
import PosterImage from '../../components/PosterImage.vue'
const cid=ref(''),eid=ref(''),title=ref(''),description=ref(''),fileId=ref(null),busy=ref(false),uploading=ref(false),ready=ref(false),stored=ref(false),failed=ref(false)
let key='',baseline,committed=false,allowLeave=false
const payload=()=>({title:title.value,description:description.value,fileId:fileId.value})
const dirty=computed(()=>ready.value&&JSON.stringify(payload())!==JSON.stringify(baseline))
function setForm(data){title.value=data.title;description.value=data.description;fileId.value=data.fileId??null}
function clearDraft(){try{uni.removeStorageSync(key)}catch{}stored.value=false}
function resetDraft(){setForm(baseline);clearDraft()}
function saveDraft(){
 if(!ready.value||committed)return
 if(!dirty.value){clearDraft();return}
 try{uni.setStorageSync(key,payload());stored.value=true}catch{stored.value=false}
}
watch([title,description,fileId],saveDraft)
async function load(){
 failed.value=false
 try{
  if(!cid.value&&!eid.value)throw Error('缺少赛事信息')
  if(eid.value){const list=await request('/me/entries');const item=list.find(x=>String(x.entry_id)===eid.value);if(!item||!Number(item.can_edit))throw Error('无法修改此参赛记录');setForm({title:item.title,description:item.description,fileId:item.file_id})}
  baseline=payload();key=`jianxing.draft.${encodeURIComponent(network.base)}.${auth.user?.id}.${cid.value}.${eid.value||'new'}`
  try{const d=uni.getStorageSync(key);if(d&&typeof d.title==='string'&&typeof d.description==='string'&&(d.fileId==null||Number.isInteger(d.fileId))){setForm(d);stored.value=true}}catch{}
  ready.value=true
 }catch(e){failed.value=true;uni.showToast({title:e.message||'作品暂时无法加载',icon:'none'})}
}
onLoad(options=>{cid.value=options.cid||'';eid.value=options.eid||'';const target='/pages/submit/index?cid='+cid.value+(eid.value?'&eid='+eid.value:'');if(loginRequired(target,true))load()})
onBackPress(()=>{if(committed||allowLeave)return false;if(busy.value||uploading.value)return true;if(!dirty.value||stored.value)return false;uni.showModal({title:'离开投稿页？',content:'未提交内容尚未保存。',success:r=>{if(r.confirm){allowLeave=true;uni.navigateBack()}}});return true})
function choose(){if(uploading.value||busy.value)return;uni.chooseImage({count:1,sourceType:['album'],success:async result=>{const file=result.tempFiles?.[0];if(file?.size>8*1024*1024){uni.showToast({title:'图片不能超过 8 MB',icon:'none'});return}uploading.value=true;try{fileId.value=(await upload(result.tempFilePaths[0])).id}catch{}finally{uploading.value=false}}})}
async function submit(){
 if(!ready.value||busy.value||uploading.value)return
 const missing=!title.value.trim()?'请输入作品名称':!description.value.trim()?'请输入设计说明':!fileId.value?'请先选择海报':''
 if(missing){uni.showToast({title:missing,icon:'none'});return}
 busy.value=true
 try{const data={...payload(),title:title.value.trim(),description:description.value.trim()};if(eid.value)await request('/me/entries/'+eid.value+'/work','PUT',data);else await request('/competitions/'+cid.value+'/entries','POST',data);committed=true;clearDraft();uni.showToast({title:eid.value?'作品已更新':'投稿成功'});uni.switchTab({url:'/pages/mine/index'})}catch{}finally{busy.value=false}
}
</script>
<template>
 <view class="page">
  <view class="title">{{eid?'修改作品':'提交作品'}}</view>
  <view v-if="failed" class="state"><view>作品暂时无法加载</view><button @click="load">重新加载</button></view>
  <view v-else-if="!ready" class="state">正在加载…</view>
  <template v-else>
   <view class="field"><text class="label">作品名称</text><input v-model="title" :disabled="busy" maxlength="80" placeholder="输入作品名称"/></view>
   <view class="field"><view class="row"><text class="label">设计说明</text><text class="muted">{{description.length}} / 1500</text></view><textarea v-model="description" :disabled="busy" maxlength="1500" placeholder="创作立意、视觉表达与设计思路"/></view>
   <view class="field">
    <text class="label">海报文件</text>
    <view v-if="fileId" class="preview"><PosterImage preview :id="fileId" mode="aspectFit"/></view>
    <button :disabled="uploading||busy" @click="choose">{{uploading?'图片上传中…':fileId?'更换海报 ＋':'从相册选择海报 ＋'}}</button>
   </view>
   <button class="primary gap" :disabled="busy||uploading" @click="submit">{{busy?'正在提交…':eid?'保存修改':'确认投稿'}}</button>
   <button v-if="stored&&dirty" class="discard-draft" :disabled="busy||uploading" @click="resetDraft">舍弃草稿</button>
  </template>
 </view>
</template>
<style scoped>.preview{height:520rpx;border-radius:4rpx;overflow:hidden;margin-bottom:20rpx}.field button{border:1rpx dashed var(--line);color:var(--accent)}.discard-draft{margin-top:12rpx;background:transparent;color:var(--muted);font-size:24rpx}.discard-draft:after{border:0}</style>
