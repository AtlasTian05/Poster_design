<script setup>
import {onMounted, ref} from 'vue'
import api, {dateText} from '@/utils/request'

const items = ref([]), loading = ref(true), failed = ref(false), downloading = ref(null)

async function load() {
  loading.value = true
  failed.value = false
  try { items.value = await api.get('/me/certificates') }
  catch { failed.value = true }
  finally { loading.value = false }
}
async function download(item) {
  if (downloading.value !== null) return
  downloading.value = item.work_id
  try {
    const data = await api.get(`/me/certificates/${item.work_id}/download`, {responseType:'blob'})
    const url = URL.createObjectURL(data)
    const link = document.createElement('a')
    link.href = url
    link.download = `JX-${item.result_id}.svg`
    link.click()
    setTimeout(() => URL.revokeObjectURL(url), 1000)
  } catch {} finally { downloading.value = null }
}
onMounted(load)
</script>

<template>
  <section class="page workspace">
    <div class="workspace-heading"><h1>我的证书</h1><RouterLink class="button" to="/mine">我的参赛</RouterLink></div>
    <p v-if="loading" class="loading-state">正在查询获奖记录…</p>
    <div v-else-if="failed" class="empty-state"><button class="button" @click="load">重新加载</button></div>
    <div v-else-if="!items.length" class="empty-state">暂无已发布的获奖证书。</div>
    <template v-else>
      <article v-for="item in items" :key="item.work_id" class="inbox-message">
        <div class="inbox-meta"><span>{{item.award_label}} · JX-{{item.result_id}}</span><time>{{dateText(item.published_at)}}</time></div>
        <h2>{{item.work_title}}</h2>
        <p>{{item.competition_title}} · {{item.recipient_names}}</p>
        <button class="button small" :disabled="downloading!==null" @click="download(item)">{{downloading===item.work_id?'正在下载…':'下载证书'}}</button>
      </article>
    </template>
  </section>
</template>
