<script setup>
import {ref,onMounted} from 'vue'
import api,{notify,auth} from '@/utils/request'
const props=defineProps({competitionId:[String,Number],enabled:Boolean,advisorEditable:Boolean})
const emit=defineEmits(['loaded'])
const team=ref(null),expanded=ref(false),loading=ref(true),failed=ref(false),busy=ref(false),name=ref(''),code=ref(''),confirm=ref(null)
const advisor=ref(''),invitee=ref('')
const advisorText=value=>(value||'').replace(/、/g,'\n')
const base=()=>`/competitions/${props.competitionId}/team`
async function load(){loading.value=true;failed.value=false;try{const t=await api.get(base());team.value=t.id?t:null;name.value=t.name||'';advisor.value=advisorText(t.advisor);emit('loaded',team.value)}catch{failed.value=true}finally{loading.value=false}}
async function act(method,suffix='',data){if(busy.value)return;busy.value=true;try{const result=await api.request({method,url:base()+suffix,data});confirm.value=null;if(suffix==='/invitations')invitee.value='';else await load();notify(result.message||'队伍信息已更新')}catch{}finally{busy.value=false}}
async function copy(){try{await navigator.clipboard.writeText(team.value.invite_code);notify('邀请码已复制')}catch{notify('请选中邀请码手动复制')}}
onMounted(load)
</script>
<template>
 <section class="team-panel">
  <div class="team-panel-heading"><div><h3>{{team?team.name:'组队参赛'}}</h3></div><span v-if="team" class="team-count">{{team.members.length}} / 4 人</span><button v-else-if="enabled&&!loading&&!failed" type="button" class="button small" @click="expanded=!expanded">{{expanded?'收起':'组队参赛 ＋'}}</button></div>
  <p v-if="loading" class="form-hint">正在加载队伍…</p>
  <p v-else-if="failed" class="form-hint">队伍暂时无法加载。<button class="text-button accent" @click="load">重试</button></p>
  <template v-else-if="team">
   <p v-if="team.advisor" class="form-hint">指导教师 · {{team.advisor}}</p>
   <div class="team-roster"><div v-for="member in team.members" :key="member.id" class="team-member"><span class="avatar">{{member.display_name.slice(0,1)}}</span><span>{{member.display_name}}</span><span v-if="member.id===team.captain_id" class="team-captain">队长</span><button v-else-if="enabled&&team.is_captain&&!team.submitted" class="text-button muted" :aria-label="`移除${member.display_name}`" @click="confirm={method:'delete',suffix:'/members/'+member.id,label:'移除这位成员'}">×</button></div></div>
   <form v-if="advisorEditable&&team.is_captain" class="team-advisor-form" @submit.prevent="act('put','/advisor',{advisor})">
    <label>指导教师<textarea v-model.trim="advisor" maxlength="800" rows="3" placeholder="每行填写一位指导教师"></textarea></label>
    <button class="button small" :disabled="busy||advisor===advisorText(team.advisor)">{{team.advisor?'保存指导教师':'添加指导教师'}}</button>
   </form>
   <template v-if="enabled&&!team.submitted">
    <div class="team-invite"><div><span class="form-hint">本赛事邀请码</span><code>{{team.invite_code}}</code></div><button type="button" class="text-button accent" @click="copy">复制</button></div>
    <form v-if="team.is_captain" class="team-inline-form" @submit.prevent="act('put','',{name})"><input v-model="name" aria-label="队伍名称" maxlength="40" required placeholder="队伍名称"><button type="submit" class="button small" :disabled="busy">改名</button></form>
    <template v-if="team.is_captain">
     <form class="team-inline-form" @submit.prevent="act('post','/invitations',{username:invitee})"><input v-model.trim="invitee" aria-label="受邀人登录账号" pattern="[a-zA-Z0-9_]{4,24}" maxlength="24" required placeholder="受邀人登录账号"><button class="button small" :disabled="busy||team.members.length>=4">发送邀请</button></form>
     <RouterLink class="accent" to="/invitations">查看发出的邀请</RouterLink>
    </template>
    <div class="team-tools"><button v-if="team.is_captain" type="button" class="text-button accent" :disabled="busy" @click="act('post','/invite-code')">更新邀请码</button><button class="text-button error-text" :disabled="busy" @click="confirm=team.is_captain?{method:'delete',suffix:'',label:'解散队伍'}:{method:'post',suffix:'/leave',label:'退出队伍'}">{{team.is_captain?'解散队伍':'退出队伍'}}</button></div>
   </template>
  </template>
  <template v-else-if="expanded&&enabled">
   <div class="team-join-grid"><form @submit.prevent="act('post','',{name})"><label>队伍名称<input v-model="name" required maxlength="40" placeholder="输入队伍名称"></label><button class="button primary small" :disabled="busy">创建队伍</button></form><form @submit.prevent="act('post','/join',{code})"><label>加入队伍<input v-model="code" required pattern="[a-fA-F0-9]{16}" maxlength="16" placeholder="输入队长分享的16位邀请码"></label><button class="button small" :disabled="busy">加入队伍</button></form></div>
  </template>
  <div v-if="confirm" class="team-confirm" role="alert"><p>确认{{confirm.label}}？此操作不能撤销。</p><button class="button small" @click="confirm=null">取消</button><button class="button small" :disabled="busy" @click="act(confirm.method,confirm.suffix)">确认</button></div>
 </section>
</template>
<style scoped>
.team-advisor-form{display:grid;gap:8px;justify-items:start}
.team-advisor-form label{display:grid;gap:5px;width:100%;font-size:12px}
.team-advisor-form textarea{width:100%;min-height:72px;resize:vertical}
</style>
