<script setup>
import {computed, ref, watch} from 'vue'
import {useRoute, useRouter} from 'vue-router'
import api from '@/utils/request'
import SlidingGroup from '@/components/SlidingGroup.vue'
import PosterImage from '@/components/PosterImage.vue'

const route = useRoute(), router = useRouter()
const kind = computed(() => route.query.kind === 'announcements' ? 'announcements' : 'news')
const page = computed(() => Math.min(Math.max(parseInt(route.query.page, 10) || 1, 1), 1000))
const items = ref([]), total = ref(0), pageSize = ref(12), loading = ref(true), failed = ref(false)
const pageCount = computed(() => Math.max(1, Math.ceil(total.value / pageSize.value)))
let serial = 0
async function load() {
  const version = ++serial
  loading.value = true
  failed.value = false
  try {
    const data = await api.get(kind.value === 'news' ? '/news' : '/public-announcements', {params:{page:page.value},silent:true})
    if (version === serial) {
      items.value = data.items
      total.value = data.total
      pageSize.value = data.pageSize
      if(page.value>pageCount.value)router.replace({path:'/updates',query:{kind:kind.value,page:pageCount.value}})
    }
  } catch {
    if (version === serial) failed.value = true
  } finally {
    if (version === serial) loading.value = false
  }
}
function show(nextKind, nextPage = 1) {
  router.push({path:'/updates',query:{kind:nextKind,page:nextPage}})
}
const date = item => (item.published_at || item.updated_at || '').slice(0,10)
watch([kind,page], load, {immediate:true})
</script>

<template>
  <section class="page updates-page" aria-labelledby="updates-heading">
    <h1 id="updates-heading">新闻与公告</h1>
    <div class="updates-toolbar">
      <SlidingGroup class="category-tabs updates-tabs" role="group" aria-label="动态分类" :selection="kind">
        <button :class="{active:kind==='news'}" :aria-pressed="kind==='news'" @click="show('news')">平台新闻</button>
        <button :class="{active:kind==='announcements'}" :aria-pressed="kind==='announcements'" @click="show('announcements')">赛事公告</button>
      </SlidingGroup>
      <span v-if="!loading&&!failed" class="result-count">共 {{total}} 条</span>
    </div>
    <p v-if="loading" class="loading-state" role="status">正在加载动态…</p>
    <div v-else-if="failed" class="empty-state"><h2>暂时无法加载动态</h2><button class="button" @click="load">重新加载</button></div>
    <div v-else-if="!items.length" class="empty-state">暂无已发布的内容。</div>
    <ul v-else class="updates-list">
      <li v-for="item in items" :key="item.id">
        <RouterLink class="update-row" :aria-label="item.competition_title?`${item.title} · ${item.competition_title}`:item.title" :to="{path:`/updates/${kind}/${item.id}`,query:page>1?{page}:undefined}">
          <div v-if="item.cover_id" class="update-cover"><PosterImage :id="item.cover_id" /></div>
          <div class="update-main">
            <h2>{{item.title}}</h2>
            <span v-if="item.competition_title" class="update-competition">{{item.competition_title}}</span>
            <p v-if="item.summary" class="update-summary">{{item.summary}}</p>
          </div>
          <div class="update-meta">
            <time v-if="date(item)" :datetime="date(item)">{{date(item)}}</time>
            <span class="update-arrow" aria-hidden="true">›</span>
          </div>
        </RouterLink>
      </li>
    </ul>
    <nav v-if="!loading&&!failed&&pageCount>1" class="updates-pagination" aria-label="动态分页">
      <button class="button" :disabled="page===1" @click="show(kind,page-1)">上一页</button>
      <span>{{page}} / {{pageCount}}</span>
      <button class="button" :disabled="page>=pageCount" @click="show(kind,page+1)">下一页</button>
    </nav>
  </section>
</template>

<style scoped>
.updates-page{padding-block:54px 72px;min-height:66vh}
.updates-page h1{font-size:clamp(30px,4vw,48px);line-height:1.2;letter-spacing:-.03em;margin-bottom:30px}
.updates-toolbar{display:flex;align-items:center;justify-content:space-between;gap:12px;padding:0 0 14px;border-bottom:2px solid var(--ink)}
.updates-tabs{background:var(--soft);border-radius:9px;padding:4px;--slide-fill:var(--surface);--slide-ink:var(--accent)}
.updates-tabs button{min-height:36px;font-size:14px;font-weight:600}
.result-count,.updates-pagination span{color:var(--muted);font-variant-numeric:tabular-nums;white-space:nowrap}
.updates-list{padding:0;margin:0;list-style:none;background:var(--surface);border-inline:1px solid var(--line)}
.updates-list li{border-bottom:1px solid var(--line)}
.update-row{display:grid;grid-template-columns:minmax(0,1fr) auto;align-items:start;gap:24px;padding:22px 25px;transition:background-color .18s}
.update-row:has(.update-cover){grid-template-columns:84px minmax(0,1fr) auto}
.update-cover{aspect-ratio:3/4;border-radius:5px;overflow:hidden;background:var(--soft)}
.update-cover :deep(img){object-fit:contain}
.update-row:hover,.update-row:focus-visible{background:var(--soft)}
.update-row:focus-visible{outline-offset:-3px}
.update-row h2{font-size:20px;line-height:1.45;text-wrap:wrap;overflow-wrap:anywhere}
.update-row:hover h2,.update-row:focus-visible h2{color:var(--accent)}
.update-competition{display:block;margin-top:5px;font-size:13px;color:var(--accent);overflow-wrap:anywhere}
.update-summary{display:-webkit-box;-webkit-box-orient:vertical;-webkit-line-clamp:2;overflow:hidden;margin-top:7px;font-size:14px;color:var(--muted);line-height:1.75;overflow-wrap:anywhere}
.update-meta{display:flex;gap:16px;align-items:center;min-height:29px;color:var(--muted);font-size:13px;font-variant-numeric:tabular-nums;white-space:nowrap}
.update-arrow{font-size:24px;line-height:1;color:var(--accent)}
.updates-pagination{display:flex;justify-content:center;align-items:center;gap:16px;margin-top:28px}
@media(max-width:700px){
  .updates-page{padding-block:31px 50px}.updates-page h1{margin-bottom:22px}
  .updates-tabs button{min-height:44px;padding-inline:12px;font-size:13px}.result-count{font-size:12px}
  .update-row{grid-template-columns:minmax(0,1fr);gap:7px;padding:17px 15px}
  .update-row:has(.update-cover){grid-template-columns:64px minmax(0,1fr);gap:7px 12px}
  .update-cover{grid-row:span 2}.update-row:has(.update-cover) .update-meta{grid-column:2}
  .update-row h2{font-size:17px}.update-meta{justify-content:space-between;min-height:22px;font-size:12px}
  .update-competition,.update-summary{font-size:13px}.update-arrow{font-size:22px}
}
</style>
