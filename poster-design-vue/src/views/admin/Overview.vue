<script setup>
import { computed, onMounted, ref } from 'vue'
import api, { dateText, statusName } from '@/utils/request'
import AdminNav from '@/components/AdminNav.vue'
import { accountRoles } from '@/utils/roles'

const data = ref(null)
const loading = ref(true)
const failed = ref(false)
const series = [
  { key: 'WORKS', label: '投稿', color: '#2456c5' },
  { key: 'USERS', label: '账号', color: '#6b9fef' },
  { key: 'TEAMS', label: '队伍', color: '#14877e' },
]
const activeSeries = ref(series.map(item => item.key))
const stageColors = { OPEN: '#2456c5', JUDGING: '#c18427', PUBLISHED: '#14877e', DRAFT: '#a2adbd' }
const metrics = [
  { key: 'competitions', label: '赛事', to: '/admin', tone: 'blue' },
  { key: 'works', label: '投稿', to: '/admin/entries', tone: 'blue' },
  { key: 'teams', label: '队伍', to: '/admin/teams', tone: 'green' },
  { key: 'awards', label: '获奖作品', to: '/gallery', tone: 'green' },
  { key: 'users', label: '账号', to: '/admin/users', tone: 'slate' },
  { key: 'announcements', label: '已发布公告', to: '/admin/announcements', tone: 'slate' },
  { key: 'news', label: '已发布新闻', to: '/admin/news', tone: 'slate' },
]

const stages = computed(() => Object.keys(stageColors).map(status => ({
  status,
  color: stageColors[status],
  total: Number(data.value?.statuses.find(row => row.status === status)?.total || 0),
})))
const stageGradient = computed(() => {
  const total = Number(data.value?.totals.competitions || 0)
  if (!total) return 'var(--line)'
  let start = 0
  const segments = stages.value.filter(stage => stage.total > 0).map(stage => {
    const end = start + stage.total / total * 100
    const segment = stage.color + ' ' + start + '% ' + end + '%'
    start = end
    return segment
  })
  return 'conic-gradient(' + segments.join(', ') + ')'
})

const days = computed(() => {
  if (!data.value) return []
  const rows = new Map(data.value.activity.map(row => [row.date + ':' + row.kind, Number(row.total)]))
  const today = Date.parse((data.value.today || new Date().toISOString().slice(0, 10)) + 'T00:00:00Z')
  return Array.from({ length: 14 }, (_, index) => {
    const date = new Date(today - (13 - index) * 86400000).toISOString().slice(0, 10)
    return { date, values: Object.fromEntries(series.map(({ key }) => [key, rows.get(date + ':' + key) || 0])) }
  })
})
const visibleSeries = computed(() => series.filter(item => activeSeries.value.includes(item.key)))
const trendLimit = computed(() => {
  const highest = Math.max(1, ...days.value.flatMap(day => activeSeries.value.map(key => day.values[key])))
  return Math.max(4, Math.ceil(highest / 4) * 4)
})
const scoreBands = computed(() => {
  const rows = new Map((data.value?.scoreBands || []).map(row => [Number(row.band), Number(row.total)]))
  return [0, 60, 70, 80, 90].map(band => ({
    label: ({ 0: '60 以下', 60: '60–69', 70: '70–79', 80: '80–89', 90: '90–100' })[band],
    total: band === 0 ? [0, 10, 20, 30, 40, 50].reduce((sum, key) => sum + (rows.get(key) || 0), 0) : rows.get(band) || 0,
  }))
})

function toggleSeries(key) {
  if (activeSeries.value.includes(key)) {
    if (activeSeries.value.length > 1) activeSeries.value = activeSeries.value.filter(value => value !== key)
  } else {
    activeSeries.value = [...activeSeries.value, key]
  }
}
function scale(value, limit) {
  return (Number(value) / Math.max(1, Number(limit)) * 100) + '%'
}
function biggest(rows) {
  return Math.max(1, ...rows.map(row => Number(row.total)))
}
function dayLabel(day) {
  return day.date + '　' + visibleSeries.value.map(item => item.label + ' ' + day.values[item.key]).join('，')
}
async function load() {
  loading.value = true
  failed.value = false
  try {
    data.value = await api.get('/admin/overview')
  } catch {
    failed.value = true
  } finally {
    loading.value = false
  }
}
onMounted(load)
</script>

<template>
  <section class="page workspace dashboard">
    <AdminNav />
    <header class="dashboard-header">
      <div>
        <h1>运营概览</h1>
        <p v-if="data">{{ dateText(data.today) }} <span aria-hidden="true">·</span> 见形管理工作台</p>
      </div>
      <div class="header-actions">
        <button class="button" :disabled="loading" @click="load">↻ 刷新数据</button>
        <RouterLink class="button primary" to="/admin/entries">查看投稿与团队 <span aria-hidden="true">→</span></RouterLink>
      </div>
    </header>

    <p v-if="loading && !data" class="loading-state" role="status">正在统计…</p>
    <div v-else-if="failed" class="empty-state">
      <p>统计暂不可用。</p>
      <button class="button" @click="load">重新加载</button>
    </div>
    <template v-else-if="data">
      <div class="metric-grid">
        <RouterLink v-for="metric in metrics" :key="metric.key" :to="metric.to" class="metric" :class="metric.tone">
          <span class="metric-top"><span>{{ metric.label }}</span><span class="metric-arrow" aria-hidden="true">↗</span></span>
          <strong>{{ data.totals[metric.key] }}</strong>
        </RouterLink>
      </div>

      <div class="visual-grid">
        <section class="dashboard-panel trend-panel">
          <header class="panel-head">
            <div><h2>新增记录</h2><p>最近 14 天</p></div>
            <div class="series-controls" role="group" aria-label="选择统计指标">
              <button v-for="item in series" :key="item.key" type="button" :aria-pressed="activeSeries.includes(item.key)"
                :style="{ '--dot': item.color }" @click="toggleSeries(item.key)">{{ item.label }}</button>
            </div>
          </header>
          <div class="trend-chart" role="group" aria-label="按日期统计新增记录">
            <div class="trend-axis" aria-hidden="true"><span v-for="step in [4, 3, 2, 1, 0]" :key="step">{{ trendLimit / 4 * step }}</span></div>
            <div class="trend-days">
              <div v-for="day in days" :key="day.date" class="trend-day" tabindex="0" :aria-label="dayLabel(day)">
                <div class="day-bars">
                  <div v-for="item in visibleSeries" :key="item.key" class="trend-bar" :style="{ height: scale(day.values[item.key], trendLimit), '--dot': item.color }"></div>
                </div>
                <span class="day-label" aria-hidden="true">{{ day.date.slice(5).replace('-', '.') }}</span>
                <span class="day-popover" aria-hidden="true">{{ dayLabel(day) }}</span>
              </div>
            </div>
          </div>
        </section>

        <section class="dashboard-panel stage-panel">
          <header class="panel-head"><h2>赛事阶段</h2><RouterLink to="/admin">赛事管理 →</RouterLink></header>
          <div class="stage-content">
            <div class="donut" :style="{ background: stageGradient }" aria-hidden="true"><div><strong>{{ data.totals.competitions }}</strong><span>赛事总数</span></div></div>
            <ul class="stage-legend">
              <li v-for="stage in stages" :key="stage.status"><i :style="{ background: stage.color }"></i><span>{{ statusName[stage.status] }}</span><strong>{{ stage.total }}</strong></li>
            </ul>
          </div>
        </section>

        <section class="dashboard-panel">
          <header class="panel-head"><div><h2>赛事类别</h2><p>按赛事数量排序</p></div></header>
          <ul v-if="data.categories.length" class="distribution">
            <li v-for="row in data.categories" :key="row.category">
              <span>{{ row.category }}</span><span class="bar-track" aria-hidden="true"><i :style="{ width: scale(row.total, biggest(data.categories)) }"></i></span><strong>{{ row.total }}</strong>
            </li>
          </ul>
          <p v-else class="panel-empty">暂无赛事。</p>
        </section>

        <section class="dashboard-panel">
          <header class="panel-head"><div><h2>作品分数</h2><p>已公布作品按均分分布</p></div></header>
          <ul class="distribution scores">
            <li v-for="row in scoreBands" :key="row.label">
              <span>{{ row.label }}</span><span class="bar-track" aria-hidden="true"><i :style="{ width: scale(row.total, biggest(scoreBands)) }"></i></span><strong>{{ row.total }}</strong>
            </li>
          </ul>
        </section>

        <section class="dashboard-panel account-panel">
          <header class="panel-head"><h2>账号分布</h2><RouterLink to="/admin/users">用户管理 →</RouterLink></header>
          <ul class="distribution">
            <li v-for="row in data.accountRoles" :key="row.role">
              <span>{{ accountRoles[row.role]?.label || row.role }}</span><span class="bar-track" aria-hidden="true"><i :style="{ width: scale(row.total, data.totals.users) }"></i></span><strong>{{ row.total }}</strong>
            </li>
          </ul>
          <div class="quick-links">
            <RouterLink to="/admin/teams">队伍管理 <span aria-hidden="true">↗</span></RouterLink>
            <RouterLink to="/admin/announcements">公告管理 <span aria-hidden="true">↗</span></RouterLink>
            <RouterLink to="/admin/news">新闻管理 <span aria-hidden="true">↗</span></RouterLink>
          </div>
        </section>

        <section class="dashboard-panel deadlines">
          <header class="panel-head"><h2>近期投稿截止</h2><RouterLink to="/admin/entries">全部赛事 →</RouterLink></header>
          <ul v-if="data.upcoming?.length" class="dashboard-list">
            <li v-for="row in data.upcoming" :key="row.id">
              <RouterLink :to="'/admin/competitions/' + row.id + '/entries'"><strong>{{ row.title }}</strong><span>{{ dateText(row.deadline) }} 截止 · {{ row.entry_count }} 份投稿</span></RouterLink>
            </li>
          </ul>
          <p v-else class="panel-empty">暂无即将截止的赛事。</p>
        </section>

        <section class="dashboard-panel">
          <header class="panel-head"><h2>作品点赞</h2><RouterLink to="/gallery">作品展 →</RouterLink></header>
          <ol v-if="data.popularWorks.length" class="dashboard-list">
            <li v-for="row in data.popularWorks" :key="row.id">
              <RouterLink :to="'/gallery/' + row.id"><strong>{{ row.title }}</strong><span>{{ row.likes }} 赞</span></RouterLink>
            </li>
          </ol>
          <p v-else class="panel-empty">暂无点赞记录。</p>
        </section>
      </div>
    </template>
  </section>
</template>

<style scoped>
.dashboard { padding-bottom: 48px; }
.dashboard-header {
  display: flex; align-items: end; justify-content: space-between; gap: 18px; flex-wrap: wrap; margin-bottom: 26px;
}
.dashboard-header h1 { font-size: clamp(29px, 3.1vw, 43px); letter-spacing: -.045em; line-height: 1.12; }
.dashboard-header p { margin-top: 10px; color: var(--muted); font-variant-numeric: tabular-nums; }
.dashboard-header p span { margin-inline: 5px; }
.header-actions { display: flex; gap: 10px; flex-wrap: wrap; }
.header-actions .button { padding: 10px 16px; font-size: 13px; gap: 10px; }
.metric-grid { display: grid; grid-template-columns: repeat(7, minmax(0, 1fr)); gap: 12px; margin-bottom: 18px; }
.metric { --metric: #2456c5; display: grid; gap: 12px; min-width: 0; border: 1px solid var(--line); border-radius: 11px; background: var(--surface); padding: 14px 16px; transition: border-color .2s, transform .2s; }
.metric.green { --metric: #13776f; }
.metric.slate { --metric: #47596f; }
.metric:hover { border-color: var(--metric); transform: translateY(-2px); }
.metric-top { display: flex; justify-content: space-between; gap: 6px; color: var(--muted); font-size: 12px; }
.metric-arrow { color: var(--metric); }
.metric strong { color: var(--metric); font-size: clamp(25px, 2.6vw, 36px); line-height: 1; font-variant-numeric: tabular-nums; }
.visual-grid { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 16px; }
.dashboard-panel { min-width: 0; padding: 20px; border-radius: 13px; border: 1px solid var(--line); background: var(--surface); }
.trend-panel, .deadlines { grid-column: span 2; }
.panel-head { display: flex; justify-content: space-between; align-items: start; gap: 10px; flex-wrap: wrap; margin-bottom: 16px; }
.panel-head h2 { font-size: 17px; font-weight: 700; }
.panel-head p { margin-top: 5px; color: var(--muted); font-size: 12px; }
.panel-head a { color: var(--accent); font-size: 12px; }
.series-controls { display: flex; gap: 5px; flex-wrap: wrap; }
.series-controls button { display: inline-flex; align-items: center; gap: 6px; padding: 5px 9px; background: var(--bg); color: var(--muted); border-radius: 5px; font-size: 11px; }
.series-controls button::before, .stage-legend i { content: ''; width: 7px; height: 7px; flex: 0 0 7px; border-radius: 2px; background: var(--dot); }
.series-controls button[aria-pressed=true] { color: var(--ink); background: var(--soft); }
.series-controls button[aria-pressed=false]::before { opacity: .35; }
.trend-chart { height: 190px; display: grid; grid-template-columns: 28px minmax(0, 1fr); padding-top: 8px; }
.trend-axis { display: flex; flex-direction: column; justify-content: space-between; padding-bottom: 19px; transform: translateY(-6px); font-size: 10px; color: var(--muted); }
.trend-days { display: grid; grid-template-columns: repeat(14, minmax(0, 1fr)); background: repeating-linear-gradient(to top, var(--line) 0, var(--line) 1px, transparent 1px, transparent 25%) 0 0 / 100% calc(100% - 23px) no-repeat; }
.trend-day { position: relative; display: grid; grid-template-rows: minmax(0, 1fr) 23px; outline-offset: 1px; border-radius: 2px; }
.day-bars { display: flex; align-items: end; justify-content: center; gap: 2px; padding-inline: 2px; }
.trend-bar { max-width: 12px; width: 25%; background: var(--dot); border-radius: 3px 3px 0 0; }
.day-label { align-self: end; overflow: hidden; text-align: center; white-space: nowrap; font-size: 9px; color: var(--muted); }
.day-popover { display: none; position: absolute; z-index: 3; bottom: 36px; left: 50%; transform: translateX(-50%); padding: 6px 9px; background: var(--ink); border-radius: 5px; white-space: nowrap; color: white; font-size: 11px; pointer-events: none; }
.trend-day:nth-child(-n+3) .day-popover { left: 0; transform: none; }
.trend-day:nth-last-child(-n+3) .day-popover { left: auto; right: 0; transform: none; }
.trend-day:hover, .trend-day:focus { background: #eaf0fa70; }
.trend-day:hover .day-popover, .trend-day:focus .day-popover { display: block; }
.stage-content { min-height: 189px; display: flex; flex-wrap: wrap; align-items: center; gap: 18px; justify-content: center; }
.donut { flex: 0 0 126px; width: 126px; height: 126px; border-radius: 50%; display: grid; place-items: center; }
.donut > div { width: 96px; aspect-ratio: 1; display: grid; align-content: center; justify-items: center; border-radius: 50%; background: var(--surface); }
.donut strong { font-size: 30px; line-height: 1.05; font-variant-numeric: tabular-nums; }
.donut span { margin-top: 4px; font-size: 10px; color: var(--muted); }
.stage-legend, .distribution, .dashboard-list { list-style: none; margin: 0; padding: 0; }
.stage-legend { display: grid; gap: 9px; flex: 1 1 102px; }
.stage-legend li { display: grid; grid-template-columns: auto 1fr auto; gap: 9px; align-items: center; font-size: 12px; color: var(--muted); }
.stage-legend strong, .distribution strong { color: var(--ink); font-variant-numeric: tabular-nums; }
.distribution { display: grid; gap: 10px; }
.distribution li { display: grid; grid-template-columns: 54px 1fr 22px; align-items: center; gap: 9px; font-size: 12px; }
.distribution li > strong { text-align: right; }
.bar-track { height: 7px; border-radius: 6px; background: var(--bg); overflow: hidden; }
.bar-track i { display: block; height: 100%; border-radius: inherit; background: #658dde; }
.scores .bar-track i { background: #14877e; }
.account-panel .bar-track i { background: #72849f; }
.quick-links { display: flex; flex-wrap: wrap; gap: 7px; margin-top: 16px; }
.quick-links a { display: flex; gap: 6px; padding: 6px 8px; color: var(--accent); background: var(--soft); border-radius: 5px; font-size: 11px; }
.dashboard-list li + li { border-top: 1px solid var(--line); }
.dashboard-list a { display: flex; justify-content: space-between; flex-wrap: wrap; gap: 5px 12px; padding: 9px 0; font-size: 12px; }
.dashboard-list a:hover strong { color: var(--accent); }
.dashboard-list span, .panel-empty { color: var(--muted); font-size: 12px; }
@media (max-width: 1080px) { .metric-grid { grid-template-columns: repeat(4, minmax(0, 1fr)); } }
@media (max-width: 850px) {
  .visual-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .trend-panel { grid-column: 1 / -1; }
  .deadlines { grid-column: auto; }
}
@media (max-width: 560px) {
  .metric-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .visual-grid { grid-template-columns: minmax(0, 1fr); }
  .dashboard-panel { padding: 14px; }
  .trend-day:not(:nth-child(3n+1)):not(:last-child) .day-label { visibility: hidden; }
  .trend-axis { font-size: 9px; }
}
</style>
