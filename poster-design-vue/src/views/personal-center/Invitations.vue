<script setup>
import {ref, watch} from 'vue'
import api, {notify} from '@/utils/request'

const sent = ref(false), page = ref(1), items = ref([])
const loading = ref(true), failed = ref(false), busy = ref(false)
const labels = {PENDING:'待处理', ACCEPTED:'已接受', DECLINED:'已拒绝', WITHDRAWN:'已撤回'}
let serial = 0

async function load() {
  const version = ++serial
  loading.value = true
  failed.value = false
  try {
    const result = await api.get('/me/team-invitations', {params:{sent:sent.value,page:page.value}})
    if (version === serial) items.value = result
  } catch {
    if (version === serial) failed.value = true
  } finally {
    if (version === serial) loading.value = false
  }
}

async function respond(invite, status) {
  if (busy.value) return
  busy.value = true
  try {
    await api.put(`/me/team-invitations/${invite.competition_id}/${invite.id}`, {status})
    notify('邀请状态已更新')
    await load()
  } catch {} finally {
    busy.value = false
  }
}
function select(value) {
  sent.value = value
  page.value = 1
}
watch([sent,page], load, {immediate:true})
</script>

<template>
  <section class="page workspace">
    <div class="workspace-heading"><h1>组队邀请</h1><RouterLink class="button" to="/inbox">赛事消息</RouterLink></div>
    <div class="category-tabs">
      <button :class="{active:!sent}" :aria-pressed="!sent" @click="select(false)">收到的邀请</button>
      <button :class="{active:sent}" :aria-pressed="sent" @click="select(true)">发出的邀请</button>
    </div>
    <p v-if="loading" class="loading-state">正在加载邀请…</p>
    <div v-else-if="failed" class="empty-state"><button class="button" @click="load">重新加载</button></div>
    <template v-else>
      <div v-if="!items.length" class="empty-state">此页暂无邀请。</div>
      <article v-for="invite in items" :key="invite.id" class="inbox-message">
        <div class="inbox-meta"><span>{{labels[invite.status]}}</span><time>{{String(invite.created_at).replace('T',' ').slice(0,16)}}</time></div>
        <h2>{{invite.team_name}}</h2>
        <p>{{sent?'受邀人':'邀请人'}} · {{sent?invite.recipient_name:invite.sender_name}}</p>
        <div class="inbox-actions">
          <RouterLink :to="`/competitions/${invite.competition_id}`">{{invite.competition_title}}</RouterLink>
          <template v-if="invite.status==='PENDING'">
            <button v-if="sent" class="button small" :disabled="busy" @click="respond(invite,'WITHDRAWN')">撤回</button>
            <template v-else>
              <button class="button small primary" :disabled="busy||!invite.can_accept" @click="respond(invite,'ACCEPTED')">接受</button>
              <button class="button small" :disabled="busy" @click="respond(invite,'DECLINED')">拒绝</button>
            </template>
          </template>
        </div>
      </article>
      <div v-if="page>1||items.length===20" class="inline-actions">
        <button class="button small" :disabled="page===1" @click="page--">上一页</button>
        <button class="button small" :disabled="items.length<20" @click="page++">下一页</button>
      </div>
    </template>
  </section>
</template>
