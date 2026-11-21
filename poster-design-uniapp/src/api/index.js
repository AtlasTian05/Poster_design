import {reactive} from 'vue'
function stored(key){try{return uni.getStorageSync(key)||null}catch{return null}}
export const auth=reactive({token:stored('jianxing.token')||'',user:stored('jianxing.user')})
export function session(data){auth.token=data?.token||'';auth.user=data?.user||null;try{uni.setStorageSync('jianxing.token',auth.token);uni.setStorageSync('jianxing.user',auth.user)}catch{}}
let base=import.meta.env.VITE_API_BASE||'/api'
// #ifndef H5
base=import.meta.env.VITE_API_BASE||'http://127.0.0.1:8080/api'
// #endif
export const statusName={DRAFT:'草稿',OPEN:'征集中',JUDGING:'评审中',PUBLISHED:'已公布'}
export const dateText=s=>String(s||'').slice(0,10).replaceAll('-','.')
function publicRead(path,method){return method==='GET'&&/^\/competitions(?:\/recommendations|\/\d+(?:\/(?:results|announcements))?)?$/.test(path.split('?')[0])}
export function request(path,method='GET',data,options={}){
 const token=path.startsWith('/auth/')?'':auth.token
 return new Promise((resolve,reject)=>uni.request({url:base+path,method,data,timeout:15000,
  header:{'Content-Type':'application/json',...(token?{Authorization:`Bearer ${token}`}:{})},
  success:r=>{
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
export function upload(filePath){return new Promise((resolve,reject)=>uni.uploadFile({url:base+'/files',filePath,name:'file',header:{Authorization:`Bearer ${auth.token}`},success:r=>{try{const data=JSON.parse(r.data);if(r.statusCode===201)resolve(data);else{uni.showToast({title:data.message||'图片上传失败',icon:'none'});reject(new Error(data.message))}}catch(e){reject(e)}},fail:e=>{uni.showToast({title:'图片上传失败，请重试',icon:'none'});reject(e)}}))}
export function image(id){return new Promise((resolve,reject)=>uni.downloadFile({url:base+'/files/'+id,header:auth.token?{Authorization:`Bearer ${auth.token}`}:{},success:r=>r.statusCode===200?resolve(r.tempFilePath):reject(new Error('Image unavailable')),fail:reject}))}
export function loginRequired(returnTo='',replace=false){if(auth.token&&auth.user?.role==='PARTICIPANT')return true;uni[replace?'redirectTo':'navigateTo']({url:'/pages/login/index'+(returnTo?'?redirect='+encodeURIComponent(returnTo):'')});return false}
