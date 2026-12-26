<script setup>
import { imageAccept } from '@/utils/imageUpload'
import {onMounted, reactive, ref} from 'vue'
import {useRouter} from 'vue-router'
import api, {auth, notify, session} from '@/utils/request'
import PosterImage from '@/components/PosterImage.vue'

const router = useRouter()
const form = reactive({displayName: '', school: '', email: '', phone: '', gender: '', avatarId: null})
const passwords = reactive({currentPassword: '', newPassword: '', repeat: ''})
const loading = ref(true), failed = ref(false), busy = ref(false), sms = ref(false), verifiedPhone = ref('')

async function load() {
  loading.value = true
  failed.value = false
  try {
    const data = await api.get('/me/profile')
    verifiedPhone.value = data.verified_phone || ''
    Object.assign(form, {
      displayName: data.display_name, school: data.school, email: data.email,
      phone: data.phone, gender: data.gender, avatarId: data.avatar_id ?? null
    })
  } catch {
    failed.value = true
  } finally {
    loading.value = false
  }
}

async function upload(event) {
  const file = event.target.files[0]
  event.target.value = ''
  if (!file || busy.value) return
  busy.value = true
  const data = new FormData()
  data.append('file', file)
  try {
    form.avatarId = (await api.post('/files', data)).id
  } catch {} finally {
    busy.value = false
  }
}

async function save() {
  if (busy.value || !form.displayName.trim()) return
  busy.value = true
  const token = auth.token
  try {
    const data = await api.put('/me/profile', {...form, displayName: form.displayName.trim()})
    if (token === auth.token) session({token, user: {...auth.user, display_name: data.display_name}})
    notify('资料已保存')
  } catch {} finally {
    busy.value = false
  }
}

async function changePassword() {
  if (busy.value) return
  if (passwords.newPassword !== passwords.repeat) {
    notify('两次输入的新密码不一致', 'error')
    return
  }
  busy.value = true
  try {
    await api.put('/me/password', {currentPassword: passwords.currentPassword, newPassword: passwords.newPassword})
    session(null)
    notify('密码已更新，请重新登录')
    await router.replace('/login')
  } catch {} finally {
    busy.value = false
  }
}
onMounted(async () => {
  await load()
  try { sms.value = (await api.get('/auth/sms', {silent:true})).enabled } catch {}
})
</script>

<template>
  <section class="page workspace">
    <div class="workspace-heading"><h1>个人资料</h1><RouterLink v-if="auth.user?.role==='PARTICIPANT'" class="button" to="/certificates">我的证书</RouterLink></div>
    <div v-if="loading" class="loading-state">正在加载资料…</div>
    <div v-else-if="failed" class="empty-state"><button class="button" @click="load">重新加载</button></div>
    <div v-else class="profile-forms">
      <form class="profile-form" @submit.prevent="save">
        <div class="profile-avatar">
          <PosterImage v-if="form.avatarId" :id="form.avatarId" alt="头像"/>
          <span v-else class="avatar">{{form.displayName.slice(0,1)}}</span>
          <label>头像 <input type="file" :accept="imageAccept" :disabled="busy" @change="upload"></label>
          <button v-if="form.avatarId" type="button" class="button small" @click="form.avatarId=null">移除头像</button>
        </div>
        <label>显示名称<input v-model="form.displayName" maxlength="30" required></label>
        <label>学校<input v-model.trim="form.school" maxlength="100"></label>
        <label>邮箱<input v-model.trim="form.email" type="email" maxlength="254"></label>
        <label>联系手机号<input v-model.trim="form.phone" type="tel" maxlength="24"></label>
        <label>性别<select v-model="form.gender"><option value="">保密</option><option>女</option><option>男</option><option>其他</option></select></label>
        <button class="button primary" :disabled="busy||!form.displayName.trim()">保存资料</button>
      </form>
      <form class="profile-form" @submit.prevent="changePassword">
        <h2>修改密码</h2>
        <RouterLink v-if="sms" class="button" to="/profile/phone">{{verifiedPhone?'更换已验证手机号 '+verifiedPhone:'绑定手机号用于找回密码'}}</RouterLink>
        <label>当前密码<input v-model="passwords.currentPassword" type="password" autocomplete="current-password" maxlength="72" required></label>
        <label>新密码<input v-model="passwords.newPassword" type="password" autocomplete="new-password" minlength="8" maxlength="72" required></label>
        <label>确认新密码<input v-model="passwords.repeat" type="password" autocomplete="new-password" minlength="8" maxlength="72" required></label>
        <button class="button" :disabled="busy">更新密码并重新登录</button>
      </form>
    </div>
  </section>
</template>

<style scoped>
.profile-forms{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(100%,320px),1fr));gap:24px;align-items:start}
.profile-form{display:grid;gap:16px;border:1px solid var(--line);padding:24px;background:var(--paper)}
.profile-form label{display:grid;gap:6px}.profile-form input,.profile-form select{min-width:0;width:100%}
.profile-avatar{display:grid;justify-items:start;gap:8px}.profile-avatar :deep(.poster-image){width:80px;height:80px}
</style>
