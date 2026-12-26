<script setup>
import SlidingGroup from './SlidingGroup.vue'
</script>

<template>
 <SlidingGroup as="nav" class="admin-nav" aria-label="管理功能" :selection="$route.path">
  <RouterLink to="/admin/overview" exact-active-class="selected">运营概览</RouterLink>
  <RouterLink to="/admin" exact-active-class="selected">赛事与评审</RouterLink>
  <RouterLink to="/admin/entries" :class="{selected:$route.path.startsWith('/admin/competitions/')}" exact-active-class="selected">投稿与团队</RouterLink>
  <RouterLink to="/admin/users" exact-active-class="selected">用户管理</RouterLink>
  <RouterLink to="/admin/teams" exact-active-class="selected">队伍管理</RouterLink>
  <RouterLink to="/admin/announcements" exact-active-class="selected">公告管理</RouterLink>
  <RouterLink to="/admin/news" exact-active-class="selected">新闻管理</RouterLink>
 </SlidingGroup>
</template>
