<script setup>
import {ref,computed} from 'vue'
import {onLoad,onShow} from '@dcloudio/uni-app'
import {request,loginRequired} from '../../api'
const cid=ref(''),team=ref(null),competition=ref(null),loading=ref(true),failed=ref(false),busy=ref(false),name=ref(''),code=ref(''),advisor=ref(''),invitee=ref('')
const enrollmentOpen=computed(()=>competition.value?.status==='OPEN'&&new Date(competition.value.deadline)>new Date())
const enabled=computed(()=>enrollmentOpen.value&&!team.value?.submitted)
const advisorText=value=>(value||'').replace(/、/g,'\n')
const base=()=>'/competitions/'+cid.value+'/team'
async function load(){if(!cid.value||!loginRequired('/pages/team/index?cid='+cid.value,true))return;loading.value=true;failed.value=false;try{const [t,c]=await Promise.all([request(base()),request('/competitions/'+cid.value)]);team.value=t.id?t:null;name.value=t.name||'';advisor.value=advisorText(t.advisor);competition.value=c}catch{failed.value=true}finally{loading.value=false}}
async function act(method,suffix='',data){if(busy.value)return;busy.value=true;try{const result=await request(base()+suffix,method,data);if(suffix==='/invitations')invitee.value='';else await load();uni.showToast({title:result.message||'队伍信息已更新',icon:'none'})}catch{}finally{busy.value=false}}
function create(){if(!name.value.trim()){uni.showToast({title:'请填写队伍名称',icon:'none'});return}act('POST','',{name:name.value})}
function join(){if(!/^[a-fA-F0-9]{16}$/.test(code.value.trim())){uni.showToast({title:'请输入16位邀请码',icon:'none'});return}act('POST','/join',{code:code.value.trim()})}
function confirm(method,suffix,label){uni.showModal({title:label,content:'确认'+label+'？此操作不能撤销。',success:r=>{if(r.confirm)act(method,suffix)}})}
function submit(){if(team.value.members.length<2){uni.showToast({title:'队伍至少需要两人才能投稿',icon:'none'});return}uni.navigateTo({url:'/pages/submit/index?cid='+cid.value})}
onLoad(o=>cid.value=o.cid||'');onShow(load)
</script>
<template>
 <view class="page team-page"><view class="title">我的队伍</view><view v-if="competition" class="muted">{{competition.title}}</view>
 <view v-if="loading" class="state">正在加载队伍…</view><view v-else-if="failed" class="state"><view>队伍暂时无法加载</view><button @click="load">重试</button></view>
 <template v-else-if="team"><view class="team-card panel gap"><view class="row"><view class="team-title">{{team.name}}</view><text class="badge">{{team.members.length}} / 4 人</text></view><view class="members"><view v-for="m in team.members" :key="m.id" class="member"><view class="member-avatar">{{m.display_name.slice(0,1)}}</view><text>{{m.display_name}}</text><text v-if="m.id===team.captain_id" class="captain">队长</text><button v-else-if="enabled&&team.is_captain" class="remove" :disabled="busy" @click="confirm('DELETE','/members/'+m.id,'移除成员')">移除</button></view></view>
 <view v-if="team.advisor" class="muted gap">指导教师 · {{team.advisor}}</view>
 <view v-if="enrollmentOpen&&team.is_captain" class="field">
  <text class="label">指导教师</text>
  <textarea v-model.trim="advisor" class="advisor-names" maxlength="800" placeholder="每行填写一位指导教师"/>
  <button :disabled="busy||advisor===advisorText(team.advisor)" class="small-button" @click="act('PUT','/advisor',{advisor})">{{team.advisor?'保存指导教师':'添加指导教师'}}</button>
 </view>
 <template v-if="enabled">
  <view class="invite-box"><view class="muted">本赛事邀请码</view><view class="row"><text selectable class="invite-code">{{team.invite_code}}</text><button class="copy" @click="uni.setClipboardData({data:team.invite_code})">复制</button></view></view><template v-if="team.is_captain"><view class="field"><text class="label">队伍名称</text><view class="row"><input v-model="name" maxlength="40"/><button :disabled="busy||!name.trim()" class="small-button" @click="act('PUT','',{name})">改名</button></view></view>
     <view class="field"><text class="label">受邀人登录账号</text><view class="row"><input v-model.trim="invitee" maxlength="24"/><button :disabled="busy||!invitee||team.members.length>=4" class="small-button" @click="act('POST','/invitations',{username:invitee})">发送邀请</button></view></view>
     <button class="gap" @click="uni.navigateTo({url:'/pages/invitations/index'})">查看组队邀请 →</button>
     <button :disabled="busy" class="primary gap" @click="submit">提交团队作品 ↗</button><view class="team-tools"><button :disabled="busy" @click="act('POST','/invite-code')">更新邀请码</button><button :disabled="busy" class="danger" @click="confirm('DELETE','','解散队伍')">解散队伍</button></view></template><button v-else class="gap" :disabled="busy" @click="confirm('POST','/leave','退出队伍')">退出队伍</button></template></view></template>
 <template v-else-if="enabled"><view class="panel gap"><view class="team-title">创建队伍</view><view class="field"><text class="label">队伍名称</text><input v-model="name" maxlength="40" placeholder="输入队伍名称"/></view><button class="primary" :disabled="busy" @click="create">创建队伍 ＋</button></view><view class="panel gap"><view class="team-title">加入队伍</view><view class="field"><text class="label">邀请码</text><input v-model="code" maxlength="32" placeholder="输入队长分享的16位邀请码"/></view><button :disabled="busy" @click="join">加入队伍 →</button></view></template><view v-else class="state">当前赛事已结束组队。</view>
 </view>
</template>
<style scoped>
.team-title{font-size:34rpx;font-weight:600}.team-card{padding:30rpx}.members{display:flex;flex-direction:column;gap:18rpx;margin:30rpx 0}.member{display:flex;align-items:center;gap:16rpx;font-size:27rpx;padding:14rpx 0}.member-avatar{display:flex;align-items:center;justify-content:center;width:66rpx;height:66rpx;border-radius:50%;background:var(--soft);color:var(--accent);font-size:28rpx}.captain{color:var(--accent);font-size:24rpx}.remove{margin-left:auto;padding:12rpx;color:var(--danger);font-size:24rpx;background:transparent}.invite-box{padding:22rpx;border:1rpx dashed var(--line);border-radius:6rpx;background:var(--soft)}.invite-code{font-size:26rpx;letter-spacing:2rpx;overflow-wrap:anywhere}.copy{font-size:24rpx;color:var(--accent);background:transparent;padding:14rpx}.team-tools{display:flex;justify-content:space-between;margin-top:24rpx}.team-tools button{font-size:24rpx;background:transparent;padding:16rpx 0;color:var(--accent)}.team-tools .danger{color:var(--danger)}.small-button{font-size:24rpx;white-space:nowrap;padding:20rpx;border:1rpx solid var(--line)}.advisor-names{height:135rpx;width:100%}.team-page button:after{border:0}.field .row input{flex:1;min-width:0;width:0}
</style>
