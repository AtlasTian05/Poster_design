<script setup>
import { imageAccept, canUploadImage, imageUploadNotice } from '@/utils/imageUpload'
import {reactive, ref, watch} from 'vue'
import api, {dateText, notify} from '@/utils/request'
import AdminNav from '@/components/AdminNav.vue'
import PosterImage from '@/components/PosterImage.vue'

const items = ref([]), total = ref(0), page = ref(1), loading = ref(true), failed = ref(false), busy = ref(false)
const editing = ref(false), uploading = ref(false)
const article = reactive({id:null, title:'', content:'', published:false, coverId:null, clearCover:false})

async function load() {
  loading.value = true
  failed.value = false
  try {
    const data = await api.get('/admin/news', {params:{page:page.value}})
    items.value = data.items
    total.value = data.total
  } catch { failed.value = true }
  finally { loading.value = false }
}
async function open(id) {
  if (busy.value||uploading.value) return
  if (!id) {
    Object.assign(article, {id:null, title:'', content:'', published:false,coverId:null,clearCover:false})
    editing.value = true
    return
  }
  busy.value = true
  try {
    const data = await api.get('/admin/news/'+id)
    Object.assign(article, {id:data.id, title:data.title, content:data.content, published:!!Number(data.published),coverId:data.cover_id??null,clearCover:false})
    editing.value = true
  } catch {} finally { busy.value = false }
}
async function uploadCover(event) {
  const file=event.target.files[0]
  event.target.value=''
  if(!file||busy.value||uploading.value)return
  if(!canUploadImage(file)){notify(imageUploadNotice,'error');return}
  uploading.value=true
  try{
    const data=new FormData()
    data.append('file',file)
    data.append('purpose','COVER')
    article.coverId=(await api.post('/files',data)).id
    article.clearCover=false
  }catch{}finally{uploading.value=false}
}
async function save() {
  if (busy.value||uploading.value||!article.title.trim()||!article.content.trim()) return
  busy.value = true
  try {
    const payload = {title:article.title,content:article.content,published:article.published,coverId:article.coverId,clearCover:article.clearCover}
    if (article.id) await api.put('/admin/news/'+article.id, payload)
    else await api.post('/admin/news', payload)
    notify(article.published?'新闻已发布':'草稿已保存')
    editing.value = false
    if (page.value===1) await load()
    else page.value = 1
  } catch {} finally { busy.value = false }
}
async function remove(item) {
  if (busy.value||!window.confirm(`删除草稿《${item.title}》？`)) return
  busy.value = true
  try {
    await api.delete('/admin/news/'+item.id)
    notify('草稿已删除')
    if (items.value.length===1&&page.value>1) page.value--
    else await load()
  } catch {} finally { busy.value = false }
}
watch(page, load, {immediate:true})
</script>

<template>
  <section class="page workspace">
    <AdminNav/>
    <div class="workspace-heading"><h1>平台新闻</h1><button class="button primary" :disabled="busy||uploading" @click="open(null)">新建新闻</button></div>
    <form v-if="editing" class="news-editor" @submit.prevent="save">
      <h2>{{article.id?'编辑新闻':'新建新闻'}}</h2>
      <label>标题<input v-model.trim="article.title" maxlength="80" required></label>
      <div class="editor-cover">
        <div v-if="article.coverId" class="cover-preview"><PosterImage :id="article.coverId" alt="新闻封面" preview /></div>
        <div>
          <label>封面图片<input type="file" :accept="imageAccept" :disabled="busy||uploading" @change="uploadCover"></label>
          <span v-if="uploading" class="muted" role="status">正在上传…</span>
          <button v-if="article.coverId" type="button" class="text-button accent" :disabled="busy||uploading" @click="article.coverId=null;article.clearCover=true">移除封面</button>
        </div>
      </div>
      <label>正文<textarea v-model.trim="article.content" maxlength="6000" rows="7" required></textarea></label>
      <label class="publication"><input v-model="article.published" type="checkbox">对外发布</label>
      <div class="inline-actions"><button class="button primary" :disabled="busy||uploading">保存</button><button type="button" class="button" :disabled="busy||uploading" @click="editing=false">取消</button></div>
    </form>
    <p v-if="loading" class="loading-state">正在加载新闻…</p>
    <div v-else-if="failed" class="empty-state"><button class="button" @click="load">重新加载</button></div>
    <template v-else>
      <div v-if="!items.length" class="empty-state">暂无新闻</div>
      <article v-for="item in items" :key="item.id" class="inbox-message">
        <div class="inbox-meta"><span>{{Number(item.published)?'已发布':'草稿'}}</span><time>{{dateText(item.updated_at)}}</time></div>
        <h2>{{item.title}}</h2>
        <div class="inline-actions">
          <button class="button small" :disabled="busy" @click="open(item.id)">编辑</button>
          <button v-if="!Number(item.published)" class="button small" :disabled="busy" @click="remove(item)">删除草稿</button>
          <RouterLink v-else class="button small" :to="`/updates/news/${item.id}`">查看公开页面</RouterLink>
        </div>
      </article>
      <div v-if="page>1||total>12" class="inline-actions">
        <button class="button small" :disabled="busy||page<=1" @click="page--">上一页</button>
        <span>第 {{page}} 页</span>
        <button class="button small" :disabled="busy||page*12>=total" @click="page++">下一页</button>
      </div>
    </template>
  </section>
</template>

<style scoped>
.news-editor{display:grid;gap:14px;padding:24px;border:1px solid var(--line);margin-bottom:24px}
.news-editor label{display:grid;gap:6px}.news-editor input,.news-editor textarea{width:100%}
.news-editor .publication{display:flex;align-items:center}.publication input{width:auto}
.editor-cover{display:flex;flex-wrap:wrap;gap:16px;align-items:center}
.cover-preview{width:105px;aspect-ratio:3/4;overflow:hidden;border:1px solid var(--line);border-radius:5px}
.cover-preview :deep(img){object-fit:contain}
</style>
