<script setup>
import {computed, ref, watch} from 'vue'
import {useRoute} from 'vue-router'
import api from '@/utils/request'
import PosterImage from '@/components/PosterImage.vue'

const route = useRoute(), item = ref(null), loading = ref(true), failed = ref(false)
const isNews = computed(() => route.params.kind==='news')
const channel = computed(() => isNews.value?'平台新闻':'赛事公告')
const date = computed(() => (item.value?.published_at || item.value?.updated_at || '').slice(0,10))
const paragraphs = computed(() => (item.value?.content || '').trim().split(/\r?\n(?:[ \t]*\r?\n)+/).filter(Boolean))
const listing = computed(() => ({path:'/updates',query:{kind:route.params.kind,page:route.query.page}}))
let serial = 0
async function load() {
  const version = ++serial
  loading.value = true
  failed.value = false
  try {
    const base = isNews.value ? '/news/' : '/public-announcements/'
    const data = await api.get(base+route.params.id,{silent:true})
    if (version === serial) item.value = data
  } catch {
    if (version === serial) failed.value = true
  } finally {
    if (version === serial) loading.value = false
  }
}
watch(() => [route.params.kind,route.params.id], load, {immediate:true})
</script>

<template>
  <section class="page article-page">
    <nav class="article-path" aria-label="当前位置">
      <RouterLink to="/updates">新闻与公告</RouterLink><span aria-hidden="true">›</span><RouterLink :to="listing">{{channel}}</RouterLink>
    </nav>
    <p v-if="loading" class="loading-state" role="status">正在加载内容…</p>
    <div v-else-if="failed" class="empty-state"><h2>内容暂不可用</h2><button class="button" @click="load">重新加载</button></div>
    <article v-else-if="item" class="update-article">
      <header class="article-header">
        <h1>{{item.title}}</h1>
        <div class="article-meta">
          <span v-if="date">{{isNews?'发布于':'更新于'}} <time :datetime="date">{{date}}</time></span>
          <RouterLink v-if="item.competition_id" :to="`/competitions/${item.competition_id}`">{{item.competition_title}} <span aria-hidden="true">↗</span></RouterLink>
        </div>
      </header>
      <div class="article-content" :class="{'with-cover':item.cover_id}">
        <figure v-if="item.cover_id" class="article-cover">
          <PosterImage :id="item.cover_id" :alt="item.competition_title||item.title" preview />
        </figure>
        <div class="article-body">
          <p v-for="(paragraph,index) in paragraphs" :key="index">{{paragraph}}</p>
        </div>
      </div>
    </article>
  </section>
</template>

<style scoped>
.article-page{max-width:960px;min-height:68vh;padding-block:38px 70px}
.article-path{display:flex;align-items:center;gap:9px;flex-wrap:wrap;margin-bottom:18px;color:var(--muted);font-size:13px}
.article-path a{padding-block:6px}.article-path a:hover{color:var(--accent);text-decoration:underline}
.update-article{padding:clamp(24px,5vw,60px);border:1px solid var(--line);border-top:3px solid var(--accent);background:var(--surface)}
.article-header{padding-bottom:24px;border-bottom:1px solid var(--line)}
.article-header h1{font-size:clamp(26px,4vw,42px);line-height:1.35;letter-spacing:-.025em;text-wrap:wrap;overflow-wrap:anywhere}
.article-meta{display:flex;flex-wrap:wrap;gap:10px 20px;margin-top:15px;font-size:13px;color:var(--muted);line-height:1.6}
.article-meta a{color:var(--accent);overflow-wrap:anywhere}.article-meta a:hover{text-decoration:underline}
.article-content{margin-top:28px}
.article-content.with-cover{display:grid;grid-template-columns:minmax(0,1fr) minmax(150px,30%);gap:28px;align-items:start}
.article-cover{grid-column:2;grid-row:1;margin:0;min-width:0;overflow:hidden;border:1px solid var(--line);border-radius:6px;aspect-ratio:3/4;background:var(--soft)}
.article-cover :deep(img){object-fit:contain}
.article-body{color:var(--ink);font-size:17px;overflow-wrap:anywhere}
.with-cover .article-body{grid-column:1;grid-row:1}
.article-body p{line-height:1.95;white-space:pre-wrap}.article-body p+p{margin-top:1.1em}
@media(max-width:700px){
 .article-page{padding-block:21px 48px}.article-path{margin-bottom:12px}
 .update-article{padding:21px 17px 26px}.article-header{padding-bottom:16px}
 .article-content{margin-top:19px}.article-body{font-size:16px}
 .article-content.with-cover{display:flex;flex-direction:column;gap:18px}
 .article-cover{align-self:center;width:min(68%,220px)}
}
</style>
