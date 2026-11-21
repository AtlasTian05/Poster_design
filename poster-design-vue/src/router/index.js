import {createRouter,createWebHistory} from 'vue-router'
import {auth,notify} from '@/utils/request'
const router=createRouter({history:createWebHistory(),scrollBehavior:(to,from,saved)=>saved||({top:0}),routes:[
 {path:'/',component:()=>import('@/views/competitionlist/index.vue')},
 {path:'/competitions/:id',component:()=>import('@/views/competition/components/detail/index.vue')},
 {path:'/login',component:()=>import('@/views/Login.vue')},
 {path:'/mine',component:()=>import('@/views/personal-center/competition/index.vue'),meta:{role:'PARTICIPANT'}},
 {path:'/judge',component:()=>import('@/views/competitionjudge/index.vue'),meta:{role:'JUDGE'}},
 {path:'/admin/users',component:()=>import('@/views/admin/Users.vue'),meta:{role:'ADMIN'}},
 {path:'/admin/announcements',component:()=>import('@/views/admin/Announcements.vue'),meta:{role:'ADMIN'}},
 {path:'/admin/competitions/:id/entries',component:()=>import('@/views/admin/Entries.vue'),meta:{role:'ADMIN'}},
 {path:'/admin',component:()=>import('@/views/admin/Competition.vue'),meta:{role:'ADMIN'}},
 {path:'/:pathMatch(.*)*',component:()=>import('@/views/NotFound.vue')}
]})
router.beforeEach(to=>{if(to.meta.role&&!auth.token)return {path:'/login',query:{redirect:to.fullPath}};if(to.meta.role&&auth.user?.role!==to.meta.role){notify('当前账号无法访问此页面','error');return '/'}return true})
export default router
