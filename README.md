# 见形 · 高校海报设计竞赛管理系统

基于 Poster_design 工程改进的双端海报竞赛管理系统，覆盖赛事、团队、投稿、评审、结果、新闻与站内互动。默认以 MySQL 和本地图片目录运行；短信验证可按部署环境单独启用。

## 当前功能

| 使用者 | 已实现功能 |
|---|---|
| 游客 | 赛事搜索与分类、详情、全站公告与新闻、推荐理由、已发布作品及获奖结果 |
| 学生 | 注册登录、个人资料与改密、个人投稿、截止前修改、参赛记录、作品点赞、获奖证书 |
| 团队 | 每场赛事独立组队，邀请码或定向邀请加入、指导教师、成员管理、队长投稿、成员共享记录与获奖证书 |
| 教师（评委） | 已分配任务、待评/已评筛选、评分评语、发布前修改、发布后冻结 |
| 管理员 | 运营统计、赛事草稿及阶段控制、账号、跨赛事队伍查询、作品审核、双评委进度、奖项规则、结果发布、公告及新闻管理、推荐精选 |

网站、手机 H5 和 App 均提供学生、教师、管理员三种登录身份。学生可组队投稿，`JUDGE` 对应教师，可在评审工作台查看任务并评分，`ADMIN` 对应管理员，可查看运营概览及赛事的投稿、评分和团队名单。游客可直接浏览公开内容。

新增公开作品展（搜索/分类/获奖筛选/独立说明）、跨端赛事收藏、带持久化已读的站内消息中心。默认虚构样例为19场赛事、56份作品和34条公开成绩，封面与作品不再混用。自查与验证边界见[功能自查与提升](docs/功能自查与提升.md)。

推荐采用可解释的规则排序：后台精选、历史参赛类别、可投稿状态和截止时间；排除已参与的赛事及已过期的征集。不宣称使用机器学习，也不伪造用户行为数据。

### 业务约束

- 一人每场赛事只能参加一份作品，个人参赛与团队参赛互斥。团队默认 2—4 人；创建后可先邀请成员，满两人才可投稿。
- 仅队长提交、修改团队作品。团队一旦投稿，名单锁定；其他成员可查看作品、审核意见、成绩和奖项，不能冒充队长操作。
- `DRAFT → OPEN → JUDGING → PUBLISHED`。截止后禁止投稿和修改；未完成审核不能进入评审。审核不通过的作品不参与评分与排名。
- 一份合格作品分配两位不同评委。评分范围 0—100，最多两位小数。均分使用十进制定点计算，同分按 1、1、3 排名。
- 全部合格作品完成双评委评分后，管理员才能发布。名次、均分及奖项写入结果快照，发布后不可随意改分或改奖。
- 重要写操作使用事务与统一的赛事行锁；数据库外键、唯一键作一致性兜底。未公开作品仅本人、团队成员、指定评委及管理员可访问。

## 工程与技术

```text
poster-design-springboot/  Java 17 / Spring Boot 3.5.7 / MyBatis / Security
poster-design-vue/         Vue 3 / Vue Router / Axios / Vite，含管理端
poster-design-uniapp/      UniApp Vue3 参赛者手机端
sql/schema.sql            当前 21 张表，空库建表入口
sql/migrate-v2-teams.sql   旧课程版个人模型升级为团队模型，一次性迁移
sql/migrate-v3-platform.sql 团队模型升级审核/公告/精选/奖项，一次性迁移
sql/migrate-v4-discovery.sql 收藏与消息已读状态，非破坏性升级
sql/migrate-v5-feature-parity.sql v1 功能补齐，保留现有业务数据
sql/migrate-v6-news-covers.sql    为平台新闻添加封面
sql/migrate-v7-announcement-covers.sql 为赛事公告添加独立封面
sql/migrate-v8-team-advisors.sql       扩展指导教师名单字段
tools/manage.py           构建、启动、隔离集成测试工具
docs/                     运行、API、技术映射和素材说明
```

实际验证环境：Temurin JDK 17.0.21.1+2、Maven 3.9.9、MySQL 8.4.4、Node 22.13.1、Python 3.10.11。网站 Vue 3.5.17 / Vite 7.0.1；UniApp 使用锁定的 DCloud 版本及 Vue 3.4.21 / Vite 5.2.8。使用各自的 package-lock.json，不混装两端依赖。

旧模型 SQL 保存在 `v1` 分支的 `sql/poster_design.sql`，不能用于初始化当前系统。

### 页面交互

- 网站搜索、类别、状态与页码写入 URL，返回列表保留条件；快速筛选丢弃过时响应。
- 双端详情及作品支持海报大图；网站可按 Escape 关闭。
- 投稿草稿在本机暂存，可恢复或舍弃；未保存关闭会确认。草稿不是云备份，清理浏览器数据后可能丢失。
- 手机登录后返回投稿或组队操作；公开浏览遇到失效身份自动转为游客。
- 写操作不自动重试，保存期间防止重复提交；评分单独保存，不清空其他未保存意见。

## 运行

详见 [运行与验收](docs/运行与验收.md)。MySQL 数据库和应用用户需要先由部署者建立，不能把已有数据库直接当作测试库。

已有数据库按顺序执行适用的 v6、v7、v8 迁移。升级演示库时，将 `sql/seed-files` 中的 `editorial-*.png` 和 `catalog-cover-*.png` 复制到 `APP_STORAGE`，再执行 `sql/seed-editorial-covers.sql` 和 `sql/seed-platform-news.sql`。配图的原始出处及授权见[素材来源](docs/editorial-image-credits.md)。

```powershell
python tools/manage.py init
# 在本地 .local/config.json 配置数据库，按文档建立库并授权
python tools/manage.py schema
python tools/manage.py build
python tools/manage.py start
# 另外两个终端分别执行
python tools/manage.py web
python tools/manage.py mobile
```

默认：API http://127.0.0.1:8080；网站 http://127.0.0.1:5173；手机 H5 http://127.0.0.1:5174。首次启动仅在显式启用 APP_SEED 且空用户表时写入虚构种子数据，演示密码来自本地配置，不硬编码进源码。

已另在独立源码目录通过通用manage.py构建、14项隔离测试、真实API及后端重启，开发MySQL/图片持久化也已复核。当前已实际通过 14 项真实 MySQL 集成测试，以及个人投稿和跨端团队投稿、审核、双评委评分、奖项发布、手机 H5 结果查询等浏览器交互。测试覆盖边界不等于生产安全认证。

**Android 状态须分别判断：H5 已联调，App 资源已构建；尚无 APK，也未进行 Android 真机验收。** HBuilderX 的 appid、签名与打包仍需实际配置。App 资源目录不是 APK。教师模板Word/Excel及SQL已生成，Word保留DOCX并实际转换和重开DOC。个人材料是待本人核对稿。真人录音视频与Android仍缺，因此当前交付不称为已全部交齐。

## 来源和许可

上游：https://github.com/AtlasTian05/Poster_design ，基准提交 `c429d8c377cb59a2a78fe0cd6d0b13457beb905d`。保留 Maven 模块与赛事业务来源，但本次对权限、数据模型、事务、存储和界面进行了较大重构，并新增 UniApp。

原 LICENSE 是 **GNU GPL v3**；上游 README 的 MIT 表述与该文件不符，本版已纠正。详见 [LICENSE](LICENSE)、[NOTICE](NOTICE.md)。不将派生代码称为独立原创。摄影素材使用另列的 Unsplash License，不改称 GPL。


### 2026-12-18 交付补齐

- 手机“我的→服务器连接设置”：原生端配置可信电脑API地址；H5仅同源代理。切换服务器退出登录，令牌/草稿按服务器隔离。
- `cd poster-design-uniapp && npm run test:address`：10项连接配置测试（不是Android真机验证）。
- [Android打包与真机验收](docs/Android打包与真机验收.md)：本地检查、联网、APK与设备步骤。`python tools/check_device_readiness.py`不会上传源码或改变防火墙。
- `python tools/check_video.py 演示.mp4`：本地核对时长≤120秒及音视频流；仍须人工核对真人讲解与实际画面。

### 原版功能对照

对照远端 `v1` 的 `c429d8c`。赛事、报名、投稿、评审和公布在当前工作流中运行。2026-12-20 补齐公开作品点赞、定向邀请及指导教师、资料修改、新闻、后台统计、规则计算奖项和证书下载。支持原版比例规则，管理员在双评委评分齐全后计算并核定奖项，再执行发布。同名次分配同等级奖项，已发布结果与证书名单保留发布时的快照。

已有 v4 库按 [运行与验收](docs/运行与验收.md) 应用 v5 迁移。账号、赛事、队伍、作品及原评分保留，已有获奖结果可补建证书快照。
