import axios from 'axios'
import { reactive } from 'vue'
function stored(key,fallback){try{return JSON.parse(localStorage.getItem(key))??fallback}catch{return fallback}}
export const auth=reactive({token:stored('jianxing.token',''),user:stored('jianxing.user',null)})
export const notice=reactive({message:'',kind:'info'})
let timer
export function notify(message,kind='info'){notice.message=message;notice.kind=kind;clearTimeout(timer);timer=setTimeout(()=>notice.message='',4500)}
export function session(data){auth.token=data?.token||'';auth.user=data?.user||null;try{localStorage.setItem('jianxing.token',JSON.stringify(auth.token));localStorage.setItem('jianxing.user',JSON.stringify(auth.user))}catch{}}
const api=axios.create({baseURL:'/api',timeout:15000})
// Retry only anonymous-safe reads, never submissions or state-changing calls.
function publicRead(config){return (!config.method||config.method.toLowerCase()==='get')&&/^(?:\/competitions(?:\/recommendations|\/\d+(?:\/(?:results|announcements))?)?|\/(?:gallery|news|public-announcements)(?:\/\d+)?)$/.test((config.url||'').split('?')[0])}
api.interceptors.request.use(config=>{
 if(auth.token&&!config.url?.startsWith('/auth/'))config.headers.Authorization=`Bearer ${auth.token}`
 else config.headers.delete?.('Authorization')
 return config
})
api.interceptors.response.use(response=>response.data,error=>{
 const config=error.config||{},sentToken=config.headers?.Authorization
 if(error.response?.status===401&&sentToken){
  if(sentToken===`Bearer ${auth.token}`){session(null);if(!publicRead(config))window.dispatchEvent(new Event('session-expired'))}
  if(publicRead(config)&&!config.guestRetry){config.guestRetry=true;config.headers.delete?.('Authorization');return api.request(config)}
 }
 const message=error.response?.data?.message||(error.response?.status===403?'没有访问权限':error.response?.status===401?'请重新登录':'网络连接失败，请稍后重试')
 if(!config.silent)notify(message,'error')
 return Promise.reject(error)
})
export const imageUrl=id=>`/api/files/${id}`
export const statusName={DRAFT:'草稿',OPEN:'征集中',JUDGING:'评审中',PUBLISHED:'已公布'}
export const dateText=value=>value?String(value).slice(0,10).replaceAll('-','.'):''
export default api
