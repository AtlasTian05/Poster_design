# 见形网站及管理端

Vue3.5.17、Vue Router4.5.1、Axios1.10.0、Vite7.0.1。

```sh
npm ci
npm run dev
npm run build
```

开发端口5173，/api通过Vite代理到本机8080；可用API_TARGET配置目标。
生产dist需静态服务器提供SPA路由回退，并将/api代理到Java后端，不能依赖开发代理。

src/views包含赛事发现、详情与投稿、Login、个人参赛、评委工作台和admin管理页；
src/components包含团队管理、公告、后台导航和受控图片组件。
当前无Pinia、Element Plus、ECharts、Tailwind依赖，历史无效公共index已归档。

详见工程根目录README、docs/api.md、docs/运行与验收.md。
