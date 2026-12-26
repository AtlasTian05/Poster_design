export const accountRoles = {
  PARTICIPANT: {label: '学生', home: '/mine'},
  JUDGE: {label: '教师', home: '/judge'},
  ADMIN: {label: '管理员', home: '/admin/overview'},
}

export function signedInDestination(router, role, redirect) {
  const home = accountRoles[role].home
  if (typeof redirect !== 'string' || !redirect.startsWith('/') || redirect.startsWith('//')) return home
  const target = router.resolve(redirect)
  if (target.name === 'login' || (target.meta.role && target.meta.role !== role)) return home
  return target.fullPath
}
