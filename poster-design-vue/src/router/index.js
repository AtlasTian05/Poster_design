import {createRouter,createWebHistory} from 'vue-router'
import {auth,notify} from '@/utils/request'
const router=createRouter({history:createWebHistory(),scrollBehavior(to,from,saved){
 if(saved)return saved
 if(to.path==='/'&&to.hash==='#calls')return {el:'#calls',top:24}
 if(to.path==='/'&&from.path==='/')return false
 return {top:0}
},routes:[
 {path:'/',component:()=>import('@/views/competitionlist/index.vue')},
 {path:'/competitions/:id',component:()=>import('@/views/competition/components/detail/index.vue')},
 {path:'/gallery',component:()=>import('@/views/discovery/Gallery.vue')},
 {path:'/gallery/:id',component:()=>import('@/views/discovery/GalleryWork.vue')},
 {path:'/updates',component:()=>import('@/views/discovery/Updates.vue')},
 {path:'/updates/:kind(news|announcements)/:id',component:()=>import('@/views/discovery/UpdateDetail.vue')},
 {path:'/favorites',component:()=>import('@/views/discovery/Favorites.vue'),meta:{login:true}},
 {path:'/inbox',component:()=>import('@/views/discovery/Inbox.vue'),meta:{login:true}},
 {path:'/invitations',component:()=>import('@/views/personal-center/Invitations.vue'),meta:{role:'PARTICIPANT'}},
 {path:'/profile',component:()=>import('@/views/personal-center/Profile.vue'),meta:{login:true}},
 {path:'/profile/phone',component:()=>import('@/views/personal-center/SmsAccess.vue'),meta:{login:true,bindPhone:true}},
 {path:'/certificates',component:()=>import('@/views/personal-center/Certificates.vue'),meta:{role:'PARTICIPANT'}},
 {path:'/login',component:()=>import('@/views/Login.vue')},
 {path:'/sms',component:()=>import('@/views/personal-center/SmsAccess.vue')},
 {path:'/mine',component:()=>import('@/views/personal-center/competition/index.vue'),meta:{role:'PARTICIPANT'}},
 {path:'/judge',component:()=>import('@/views/competitionjudge/index.vue'),meta:{role:'JUDGE'}},
 {path:'/admin/users',component:()=>import('@/views/admin/Users.vue'),meta:{role:'ADMIN'}},
 {path:'/admin/teams',component:()=>import('@/views/admin/Teams.vue'),meta:{role:'ADMIN'}},
 {path:'/admin/announcements',component:()=>import('@/views/admin/Announcements.vue'),meta:{role:'ADMIN'}},
 {path:'/admin/news',component:()=>import('@/views/admin/News.vue'),meta:{role:'ADMIN'}},
 {path:'/admin/overview',component:()=>import('@/views/admin/Overview.vue'),meta:{role:'ADMIN'}},
 {path:'/admin/competitions/:id/entries',component:()=>import('@/views/admin/Entries.vue'),meta:{role:'ADMIN'}},
 {path:'/admin',component:()=>import('@/views/admin/Competition.vue'),meta:{role:'ADMIN'}},
 {path:'/:pathMatch(.*)*',component:()=>import('@/views/NotFound.vue')}
]})
router.beforeEach(to=>{
 if((to.meta.role||to.meta.login)&&!auth.token)return {path:'/login',query:{redirect:to.fullPath}}
 if(to.meta.role&&auth.user?.role!==to.meta.role){notify('当前账号无法访问此页面','error');return '/'}
 return true
})
export default router
