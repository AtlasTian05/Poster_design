<script setup>
import {computed, onMounted, ref} from 'vue'
import api, {statusName} from '@/utils/request'
import AdminNav from '@/components/AdminNav.vue'
import {accountRoles} from '@/utils/roles'

const data = ref(null), loading = ref(true), failed = ref(false)
const totalLabels = {users:'账号', competitions:'赛事', teams:'队伍', works:'投稿', awards:'获奖作品', announcements:'已发布公告', news:'已发布新闻'}
const activity = computed(() => {
  const days = new Map()
  for (const item of data.value?.activity||[]) {
    if (!days.has(item.date)) days.set(item.date, {date:item.date,USERS:0,TEAMS:0,WORKS:0})
    days.get(item.date)[item.kind] = item.total
  }
  return [...days.values()]
})
async function load() {
  loading.value = true
  failed.value = false
  try { data.value = await api.get('/admin/overview') }
  catch { failed.value = true }
  finally { loading.value = false }
}
onMounted(load)
</script>

<template>
  <section class="page workspace">
    <AdminNav/>
    <div class="workspace-heading"><h1>运营概览</h1><button class="button" :disabled="loading" @click="load">刷新</button></div>
    <p v-if="loading" class="loading-state">正在统计…</p>
    <div v-else-if="failed" class="empty-state">统计暂不可用。</div>
    <template v-else-if="data">
      <dl class="overview-totals"><div v-for="(label,key) in totalLabels" :key="key"><dt>{{label}}</dt><dd>{{data.totals[key]}}</dd></div></dl>
      <div class="overview-grid">
        <section class="overview-panel"><h2>赛事阶段</h2><ul><li v-for="row in data.statuses" :key="row.status"><span>{{statusName[row.status]}}</span><strong>{{row.total}}</strong></li></ul></section>
        <section class="overview-panel"><h2>赛事类别</h2><ul><li v-for="row in data.categories" :key="row.category"><span>{{row.category}}</span><strong>{{row.total}}</strong></li></ul></section>
        <section class="overview-panel"><h2>账号分布</h2><ul><li v-for="row in data.accountRoles" :key="row.role"><RouterLink to="/admin/users">{{accountRoles[row.role]?.label}}</RouterLink><strong>{{row.total}}</strong></li></ul></section>
        <section class="overview-panel"><h2>作品点赞</h2><ul v-if="data.popularWorks.length"><li v-for="row in data.popularWorks" :key="row.id"><RouterLink :to="`/gallery/${row.id}`">{{row.title}}</RouterLink><strong>{{row.likes}}</strong></li></ul><p v-else class="muted">暂无作品获得点赞。</p></section>
        <section class="overview-panel history"><h2>最近 14 天新增记录</h2>
          <table v-if="activity.length">
            <thead><tr><th scope="col">日期</th><th scope="col">账号</th><th scope="col">队伍</th><th scope="col">投稿</th></tr></thead>
            <tbody><tr v-for="day in activity" :key="day.date"><th scope="row">{{day.date}}</th><td>{{day.USERS}}</td><td>{{day.TEAMS}}</td><td>{{day.WORKS}}</td></tr></tbody>
          </table>
          <p v-else class="muted">暂无新增记录。</p>
        </section>
      </div>
    </template>
  </section>
</template>

<style scoped>
.overview-totals,.overview-grid{display:grid;gap:16px}.overview-totals{grid-template-columns:repeat(auto-fit,minmax(120px,1fr));margin:0 0 24px}
.overview-totals div,.overview-panel{border:1px solid var(--line);padding:18px}.overview-totals dd{margin:8px 0 0;font-size:1.6rem}
.overview-grid{grid-template-columns:repeat(auto-fit,minmax(min(100%,260px),1fr))}.overview-panel ul{list-style:none;padding:0}
.overview-panel li{display:flex;justify-content:space-between;gap:16px;padding:8px 0}.history{grid-column:1/-1}.history table{border-collapse:collapse;width:100%;text-align:left}.history th,.history td{padding:10px;border-bottom:1px solid var(--line)}
</style>
