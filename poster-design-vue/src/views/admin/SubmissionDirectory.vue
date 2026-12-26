<script setup>
import { computed, onMounted, ref } from 'vue'
import AdminNav from '@/components/AdminNav.vue'
import PosterImage from '@/components/PosterImage.vue'
import SlidingGroup from '@/components/SlidingGroup.vue'
import api, { dateText, statusName } from '@/utils/request'

const items = ref([])
const loading = ref(true)
const failed = ref(false)
const search = ref('')
const phase = ref('')
const phases = ['', 'OPEN', 'JUDGING', 'PUBLISHED', 'DRAFT']

const totals = computed(() => items.value.reduce((all, item) => ({
  entries: all.entries + Number(item.entry_count || 0),
  teams: all.teams + Number(item.team_count || 0),
  pending: all.pending + Number(item.pending_count || 0),
}), { entries: 0, teams: 0, pending: 0 }))
const visible = computed(() => {
  const query = search.value.trim().toLocaleLowerCase()
  return items.value
    .filter(item => (!phase.value || item.status === phase.value) && (!query || item.title.toLocaleLowerCase().includes(query)))
    .sort((left, right) => Number(right.pending_count) - Number(left.pending_count) || right.id - left.id)
})
function target(item, tab) {
  return { path: '/admin/competitions/' + item.id + '/entries', query: { tab } }
}
async function load() {
  loading.value = true
  failed.value = false
  try {
    items.value = await api.get('/admin/competitions')
  } catch {
    failed.value = true
  } finally {
    loading.value = false
  }
}
onMounted(load)
</script>

<template>
  <section class="workspace page submissions">
    <AdminNav />
    <header class="workspace-heading"><div><h1>投稿与团队</h1><p class="muted">按赛事查看作品、评分记录和团队名单。</p></div><RouterLink class="button" to="/admin">赛事与评审 →</RouterLink></header>
    <p v-if="loading" class="loading-state" role="status">正在加载赛事…</p>
    <div v-else-if="failed" class="empty-state"><p>赛事暂时无法加载。</p><button class="button" @click="load">重新加载</button></div>
    <template v-else>
      <dl class="submission-totals">
        <div><dt>收录赛事</dt><dd>{{ items.length }}</dd></div>
        <div><dt>作品投稿</dt><dd>{{ totals.entries }}</dd></div>
        <div><dt>参赛队伍</dt><dd>{{ totals.teams }}</dd></div>
        <div><dt>待审核作品</dt><dd>{{ totals.pending }}</dd></div>
      </dl>
      <div class="directory-toolbar">
        <SlidingGroup class="category-tabs" role="group" aria-label="按赛事阶段筛选" :selection="phase">
          <button v-for="value in phases" :key="value" type="button" :class="{ active: phase === value }" :aria-pressed="phase === value" @click="phase = value">{{ statusName[value] || '全部赛事' }}</button>
        </SlidingGroup>
        <input v-model="search" type="search" aria-label="搜索赛事名称" placeholder="搜索赛事名称">
      </div>
      <div v-if="!visible.length" class="empty-state">没有符合条件的赛事。</div>
      <div v-else class="submission-grid">
        <article v-for="item in visible" :key="item.id" class="submission-card">
          <RouterLink class="submission-cover" :to="target(item, 'works')" :aria-label="'查看' + item.title + '的投稿'"><PosterImage :id="item.cover_id" alt="" /></RouterLink>
          <div class="submission-body">
            <div class="submission-meta"><span :class="['status', item.status.toLowerCase()]"><span class="status-dot"></span>{{ statusName[item.status] }}</span><span>{{ item.category }} · {{ dateText(item.deadline) }} 截止</span></div>
            <h2><RouterLink :to="target(item, 'works')">{{ item.title }}</RouterLink></h2>
            <dl class="submission-counts">
              <div><dt>投稿</dt><dd>{{ item.entry_count }}</dd></div>
              <div><dt>队伍</dt><dd>{{ item.team_count }}</dd></div>
              <div><dt>待审核</dt><dd :class="{ pending: Number(item.pending_count) }">{{ item.pending_count }}</dd></div>
            </dl>
            <div class="submission-actions">
              <RouterLink :to="target(item, 'works')">投稿与评分 <span aria-hidden="true">↗</span></RouterLink>
              <RouterLink :to="target(item, 'teams')">团队名单 <span aria-hidden="true">↗</span></RouterLink>
            </div>
          </div>
        </article>
      </div>
    </template>
  </section>
</template>

<style scoped>
.submissions { padding-bottom: 48px; }
.submission-totals { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 12px; margin: 0 0 22px; }
.submission-totals div { display: grid; gap: 6px; padding: 14px 16px; background: var(--surface); border: 1px solid var(--line); border-radius: 10px; }
.submission-totals dt { font-size: 12px; color: var(--muted); }
.submission-totals dd { margin: 0; color: var(--accent); font-size: 27px; font-weight: 700; font-variant-numeric: tabular-nums; }
.directory-toolbar { display: flex; justify-content: space-between; align-items: center; gap: 12px; flex-wrap: wrap; margin-bottom: 14px; }
.directory-toolbar input { font-size: 13px; width: min(240px, 100%); }
.submission-grid { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 14px; }
.submission-card { min-width: 0; background: var(--surface); border: 1px solid var(--line); border-radius: 12px; overflow: hidden; }
.submission-card:hover { border-color: #9cb5e8; }
.submission-cover { display: block; height: 105px; background: var(--soft); }
.submission-cover :deep(.poster-image) { height: 100%; }
.submission-cover :deep(img) { object-fit: cover; }
.submission-body { padding: 14px; display: grid; gap: 11px; }
.submission-meta { display: flex; flex-wrap: wrap; justify-content: space-between; gap: 4px 8px; align-items: center; color: var(--muted); font-size: 11px; }
.submission-body h2 { font-size: 16px; line-height: 1.45; }
.submission-body h2 a:hover { color: var(--accent); }
.submission-counts { display: flex; flex-wrap: wrap; gap: 6px 16px; margin: 0; font-size: 12px; }
.submission-counts div { display: flex; gap: 5px; align-items: baseline; }
.submission-counts dt { color: var(--muted); }
.submission-counts dd { margin: 0; font-weight: 700; font-variant-numeric: tabular-nums; }
.submission-counts dd.pending { color: #996219; }
.submission-actions { display: flex; flex-wrap: wrap; gap: 8px 14px; padding-top: 10px; border-top: 1px solid var(--line); color: var(--accent); font-size: 12px; }
.submission-actions a { padding-block: 3px; }
@media (max-width: 850px) { .submission-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); } }
@media (max-width: 520px) {
  .submission-totals { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .submission-grid { grid-template-columns: minmax(0, 1fr); }
}
</style>
