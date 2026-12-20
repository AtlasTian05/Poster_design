<script setup>
import {ref} from 'vue'
import {onShow} from '@dcloudio/uni-app'
import {dateText,download,loginRequired,request} from '../../api'

const items=ref([]),loading=ref(true),failed=ref(false),saving=ref(null)
async function load() {
 if(!loginRequired('/pages/certificates/index',true))return
 loading.value=true
 failed.value=false
 try {items.value=await request('/me/certificates')}
 catch {failed.value=true}
 finally {loading.value=false}
}
async function save(item) {
 if(saving.value!==null)return
 saving.value=item.work_id
 try {
  const file=await download('/me/certificates/'+item.work_id+'/download')
  // #ifdef H5
  const link=document.createElement('a')
  link.href=file
  link.download='JX-'+item.result_id+'.svg'
  link.click()
  // #endif
  // #ifndef H5
  await new Promise((resolve,reject)=>uni.saveFile({tempFilePath:file,
   success:result=>{uni.showModal({title:'证书已保存',content:result.savedFilePath,showCancel:false});resolve()},
   fail:reject
  }))
  // #endif
 } catch {uni.showToast({title:'证书下载失败，请重试',icon:'none'})}
 finally {saving.value=null}
}
onShow(load)
</script>

<template>
 <view class="page">
  <view class="title">我的证书</view>
  <view v-if="loading" class="state">正在查询获奖记录…</view>
  <view v-else-if="failed" class="state"><button @click="load">重新加载</button></view>
  <view v-else-if="!items.length" class="state">暂无已发布的获奖证书。</view>
  <view v-else v-for="item in items" :key="item.work_id" class="panel gap">
   <view class="badge">{{item.award_label}} · JX-{{item.result_id}}</view>
   <view class="section-title">{{item.work_title}}</view>
   <view>{{item.competition_title}}</view>
   <view class="muted gap">{{item.recipient_names}} · {{dateText(item.published_at)}}</view>
   <button class="gap" :disabled="saving!==null" @click="save(item)">{{saving===item.work_id?'正在下载…':'下载证书'}}</button>
  </view>
 </view>
</template>
