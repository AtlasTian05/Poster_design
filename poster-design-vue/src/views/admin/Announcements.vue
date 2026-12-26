<script setup>
import { imageAccept, canUploadImage, imageUploadNotice } from '@/utils/imageUpload'
import { onMounted, ref } from 'vue'
import api, { dateText, notify } from '@/utils/request'
import AdminNav from '@/components/AdminNav.vue'
import PosterImage from '@/components/PosterImage.vue'

const items = ref([])
const competitions = ref([])
const filter = ref('')
const loading = ref(true)
const failed = ref(false)
const busy = ref(false)
const uploading = ref(false)
const dialog = ref()
const removeDialog = ref()
const removing = ref(null)
const editing = ref(null)
const form = ref({ competitionId: '', title: '', content: '', published: false, coverId: null, clearCover: false })

async function load() {
  loading.value = true
  failed.value = false
  try {
    const params = filter.value ? { competitionId: filter.value } : {}
    const [announcements, events] = await Promise.all([api.get('/admin/announcements', { params }), api.get('/admin/competitions')])
    items.value = announcements
    competitions.value = events
  } catch {
    failed.value = true
  } finally {
    loading.value = false
  }
}
function edit(item) {
  editing.value = item?.id || null
  form.value = {
    competitionId: item?.competition_id || filter.value || competitions.value[0]?.id || '',
    title: item?.title || '',
    content: item?.content || '',
    published: !!Number(item?.published),
    coverId: item?.cover_id ?? null,
    clearCover: false,
  }
  dialog.value.showModal()
}
async function uploadCover(event) {
  const file = event.target.files[0]
  event.target.value = ''
  if (!file || uploading.value || busy.value) return
  if (!canUploadImage(file)) {
    notify(imageUploadNotice, 'error')
    return
  }
  uploading.value = true
  try {
    const data = new FormData()
    data.append('file', file)
    data.append('purpose', 'COVER')
    form.value.coverId = (await api.post('/files', data)).id
    form.value.clearCover = false
  } catch {} finally {
    uploading.value = false
  }
}
async function save() {
  if (busy.value || uploading.value) return
  busy.value = true
  try {
    const payload = { ...form.value, competitionId: Number(form.value.competitionId) }
    if (editing.value) await api.put('/admin/announcements/' + editing.value, payload)
    else await api.post('/admin/announcements', payload)
    dialog.value.close()
    notify(form.value.published ? '公告已发布' : '公告草稿已保存')
    await load()
  } catch {} finally {
    busy.value = false
  }
}
async function toggle(item) {
  if (busy.value) return
  busy.value = true
  try {
    const published = !Number(item.published)
    await api.put('/admin/announcements/' + item.id, {
      competitionId: item.competition_id, title: item.title, content: item.content, published,
    })
    notify(published ? '公告已发布' : '公告已撤回')
    await load()
  } catch {} finally {
    busy.value = false
  }
}
function askRemove(item) {
  removing.value = item
  removeDialog.value.showModal()
}
async function remove() {
  if (busy.value) return
  busy.value = true
  try {
    await api.delete('/admin/announcements/' + removing.value.id)
    removeDialog.value.close()
    notify('草稿已删除')
    await load()
  } catch {} finally {
    busy.value = false
  }
}
onMounted(load)
</script>

<template>
  <section class="workspace page">
    <AdminNav />
    <div class="workspace-heading"><h1>赛事公告</h1><button class="button primary" :disabled="!competitions.length || busy" @click="edit(null)">＋ 新建公告</button></div>
    <div class="admin-filters">
      <select v-model="filter" aria-label="筛选公告赛事" @change="load"><option value="">全部赛事</option><option v-for="item in competitions" :key="item.id" :value="item.id">{{ item.title }}</option></select>
      <span class="form-hint">显示最近 100 条公告</span>
    </div>
    <div v-if="loading" class="loading-state" role="status">正在加载公告…</div>
    <div v-else-if="failed" class="empty-state"><h3>公告暂时无法加载</h3><button class="button" @click="load">重试</button></div>
    <div v-else-if="!items.length" class="empty-state"><h3>还没有公告</h3></div>
    <div v-else class="announcement-admin-list">
      <article v-for="item in items" :key="item.id" class="announcement-admin-card">
        <div class="row-between"><span :class="['status', Number(item.published) ? 'open' : 'published']"><span class="status-dot"></span>{{ Number(item.published) ? '已发布' : '草稿' }}</span><span class="form-hint">{{ dateText(item.updated_at) }}</span></div>
        <h2>{{ item.title }}</h2>
        <p class="muted">{{ item.competition_title }}</p>
        <div v-if="item.cover_id" class="announcement-thumbnail"><PosterImage :id="item.cover_id" :alt="item.title" preview /></div>
        <p class="announcement-excerpt">{{ item.content }}</p>
        <div class="inline-actions"><button class="text-button accent" :disabled="busy" @click="edit(item)">编辑</button><button class="text-button accent" :disabled="busy" @click="toggle(item)">{{ Number(item.published) ? '撤回' : '发布' }}</button><button v-if="!Number(item.published)" class="text-button error-text" :disabled="busy" @click="askRemove(item)">删除草稿</button></div>
      </article>
    </div>

    <dialog ref="dialog" class="modal" @cancel="event => { if (busy || uploading) event.preventDefault() }">
      <form class="modal-inner" @submit.prevent="save">
        <div class="modal-heading"><h2>{{ editing ? '编辑公告' : '新建公告' }}</h2><button class="modal-close" type="button" aria-label="关闭公告表单" :disabled="busy || uploading" @click="dialog.close()">×</button></div>
        <label>所属赛事<select v-model="form.competitionId" required :disabled="!!editing"><option v-for="item in competitions" :key="item.id" :value="item.id">{{ item.title }}</option></select></label>
        <label>公告标题<input v-model="form.title" required maxlength="80"></label>
        <label>公告内容<textarea v-model="form.content" required maxlength="3000" rows="7"></textarea></label>
        <div class="announcement-cover-editor">
          <div v-if="form.coverId" class="announcement-thumbnail"><PosterImage :id="form.coverId" alt="公告封面" /></div>
          <label>封面图片<input type="file" :accept="imageAccept" :disabled="busy || uploading" @change="uploadCover"></label>
          <span v-if="uploading" class="muted" role="status">正在上传…</span>
          <button v-if="form.coverId" type="button" class="text-button accent" :disabled="busy || uploading" @click="form.coverId = null; form.clearCover = true">移除封面</button>
        </div>
        <label class="checkbox-label"><input v-model="form.published" type="checkbox">保存后立即发布</label>
        <div class="modal-actions"><button class="button" type="button" :disabled="busy || uploading" @click="dialog.close()">取消</button><button class="button primary" :disabled="busy || uploading">{{ form.published ? '保存并发布' : '保存草稿' }}</button></div>
      </form>
    </dialog>
    <dialog ref="removeDialog" class="modal">
      <div class="modal-inner"><h2>删除这条公告草稿？</h2><p>{{ removing?.title }}</p><div class="modal-actions"><button class="button" @click="removeDialog.close()">取消</button><button class="button primary" :disabled="busy" @click="remove">确认删除</button></div></div>
    </dialog>
  </section>
</template>

<style scoped>
.announcement-thumbnail { width: 100%; aspect-ratio: 10/6; border-radius: 6px; overflow: hidden; max-height: 170px; }
.announcement-thumbnail :deep(.poster-image) { height: 100%; }
.announcement-cover-editor { display: grid; gap: 9px; justify-items: start; }
.announcement-cover-editor .announcement-thumbnail { max-width: 260px; }
</style>
