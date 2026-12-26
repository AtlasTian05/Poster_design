import {reactive} from 'vue'
import {normalizeServerAddress} from './server-address.mjs'
function stored(key){try{return uni.getStorageSync(key)||null}catch{return null}}
let defaultBase=import.meta.env.VITE_API_BASE||'/api'
export let serverAddressEditable=false
// #ifndef H5
defaultBase=import.meta.env.VITE_API_BASE||'http://127.0.0.1:8080/api'
serverAddressEditable=true
// #endif
let initialBase=defaultBase
if(serverAddressEditable){try{const value=stored('jianxing.server');if(value)initialBase=normalizeServerAddress(value)}catch{}}
export const network=reactive({base:initialBase})
// Native session keys include the server so a token is never sent to a different host.
function authKey(name){return serverAddressEditable?'jianxing.server.'+encodeURIComponent(network.base)+'.'+name:'jianxing.'+name}
export const auth=reactive({token:stored(authKey('token'))||'',user:stored(authKey('user'))})
export function session(data){auth.token=data?.token||'';auth.user=data?.user||null;try{uni.setStorageSync(authKey('token'),auth.token);uni.setStorageSync(authKey('user'),auth.user)}catch{}}
export const roleLabels={PARTICIPANT:'学生',JUDGE:'教师',ADMIN:'管理员'}
export function completeLogin(data,returnTo=''){
 const role=data?.user?.role
 if(!data?.token||!Object.prototype.hasOwnProperty.call(roleLabels,role)){uni.showToast({title:'登录结果无效，请重试',icon:'none'});return}
 session(data)
 if(role==='PARTICIPANT'&&returnTo)uni.redirectTo({url:returnTo})
 else uni.switchTab({url:'/pages/mine/index'})
}
export function configureServerAddress(value){
 if(!serverAddressEditable)throw new Error('H5通过当前网站代理连接，不在页面中修改跨域地址')
 const next=value?normalizeServerAddress(value):defaultBase
 if(next===network.base)return false
 // If storage is unavailable, fail before changing the active connection.
 uni.setStorageSync('jianxing.server',next)
 session(null);network.base=next;session(null)
 return true
}
export function checkServerAddress(value){
 const endpoint=serverAddressEditable?normalizeServerAddress(value):network.base
 return new Promise((resolve,reject)=>uni.request({url:endpoint+'/health',method:'GET',timeout:5000,
  success:r=>r.statusCode===200&&r.data?.status==='UP'?resolve(true):reject(new Error('未返回有效的服务健康状态')),
  fail:()=>reject(new Error('无法连接：检查同一局域网、电脑IP、后端端口及防火墙规则'))}))
}
export const statusName={DRAFT:'草稿',OPEN:'征集中',JUDGING:'评审中',PUBLISHED:'已公布'}
export const dateText=s=>String(s||'').slice(0,10).replace(/-/g,'.')
function publicRead(path,method){return method==='GET'&&/^(?:\/competitions(?:\/recommendations|\/\d+(?:\/(?:results|announcements))?)?|\/(?:gallery|news|public-announcements)(?:\/\d+)?)$/.test(path.split('?')[0])}
export function request(path,method='GET',data,options={}){
 const endpoint=network.base,token=path.startsWith('/auth/')?'':auth.token
 return new Promise((resolve,reject)=>uni.request({url:endpoint+path,method,data,timeout:15000,
  header:{'Content-Type':'application/json',...(token?{Authorization:`Bearer ${token}`}:{})},
  success:r=>{
   if(endpoint!==network.base){reject(new Error('服务器地址已切换，请重新操作'));return}
   if(r.statusCode>=200&&r.statusCode<300){resolve(r.data);return}
   if(r.statusCode===401&&token){
    if(auth.token===token)session(null)
    if(publicRead(path,method)&&!options.guestRetry){request(path,method,data,{...options,guestRetry:true}).then(resolve,reject);return}
   }
   const message=r.data?.message||(r.statusCode===401?'请重新登录':r.statusCode===403?'无权执行此操作':'请求失败，请稍后重试')
   if(!options.silent)uni.showToast({title:message,icon:'none'});reject(new Error(message))
  },fail:e=>{if(!options.silent)uni.showToast({title:'无法连接服务器，请检查网络',icon:'none'});reject(e)}
 }))
}
export function upload(filePath){const endpoint=network.base;return new Promise((resolve,reject)=>uni.uploadFile({url:endpoint+'/files',filePath,name:'file',header:{Authorization:`Bearer ${auth.token}`},success:r=>{if(endpoint!==network.base){reject(new Error('服务器地址已切换，请重新上传'));return}try{const data=JSON.parse(r.data);if(r.statusCode===201)resolve(data);else{uni.showToast({title:data.message||'图片上传失败',icon:'none'});reject(new Error(data.message))}}catch(e){reject(e)}},fail:e=>{uni.showToast({title:'图片上传失败，请重试',icon:'none'});reject(e)}}))}
export function download(path){const endpoint=network.base,token=auth.token;return new Promise((resolve,reject)=>uni.downloadFile({url:endpoint+path,header:token?{Authorization:`Bearer ${token}`}:{},success:r=>endpoint===network.base&&token===auth.token&&r.statusCode===200?resolve(r.tempFilePath):reject(new Error('文件无法下载')),fail:reject}))}
export function image(id){return download('/files/'+id)}
export function loginRequired(returnTo='',replace=false){
 if(auth.token){
  if(auth.user?.role==='PARTICIPANT')return true
  uni.switchTab({url:'/pages/mine/index'})
  return false
 }
 uni[replace?'redirectTo':'navigateTo']({url:'/pages/login/index'+(returnTo?'?redirect='+encodeURIComponent(returnTo):'')})
 return false
}
export function loginRedirect(raw){
 if(typeof raw!=='string')return ''
 let target=raw
 if(!target.startsWith('/'))try{target=decodeURIComponent(target)}catch{return ''}
 return /^\/pages\/(?:detail|team|submit|favorites|inbox|artwork|invitations|account|certificates)\/index(?:\?[^#]*)?$/.test(target)?target:''
}
