# 见形 · 高校海报设计竞赛管理系统

见形提供网页和 UniApp 手机端，覆盖赛事发布、组队投稿、作品审核、双评委评分和结果公布。网站与手机端共用 Spring Boot API，业务数据存入 MySQL，海报保存在文件目录。

## 功能

| 身份 | 主要操作 |
| --- | --- |
| 游客 | 查找赛事，浏览新闻、公告和公开作品 |
| 学生 | 个人或团队参赛，邀请队友，添加多位指导教师，上传海报，查询成绩和证书 |
| 教师 | 查看分配的评审任务，填写评分和评语 |
| 管理员 | 查看运营数据、评分和团队名单，审核投稿。网页后台还支持赛事管理、评委分配、结果发布及新闻公告管理。 |

赛事按「草稿 → 征集中 → 评审中 → 已公布」推进。团队为 2–4 人，由队长投稿。每份通过审核的作品由两位教师评分。

## 本地运行

准备 Java 17、Maven 3.9、Node.js 22、MySQL 8（含客户端）和 Python 3.10 或更高版本。以下命令均在仓库根目录执行。

**1. 初始化配置和数据库**

```bash
python tools/manage.py init
```

在 `.local/config.json` 中填写数据库连接，创建对应的 MySQL 空库并授权应用账号。脚本生成的配置默认使用 MySQL 端口 `3307`，可改为实际端口。建库与授权步骤见[运行与验收](docs/运行与验收.md#2-数据库初始化)。

**2. 建表、构建并启动后端**

```bash
python tools/manage.py schema
python tools/manage.py build
python tools/manage.py start
```

确认 [API 健康检查](http://127.0.0.1:8080/api/health) 返回 `{"status":"UP"}` 后，再打开客户端。

**3. 启动客户端**

| 客户端 | 命令（各用一个终端） | 本机入口 |
| --- | --- | --- |
| 网页 | `python tools/manage.py web` | [127.0.0.1:5173](http://127.0.0.1:5173/) |
| 手机 H5 | `python tools/manage.py mobile` | [127.0.0.1:5174](http://127.0.0.1:5174/) |

默认配置会在空库首次启动时创建演示数据。学生 `student`、教师 `judge1`、管理员 `admin` 共用配置里的 `APP_SEED_PASSWORD`，登录时选择对应身份。

**Android 调试**　用 HBuilderX 导入 `poster-design-uniapp`，启动后在「我的 → 服务器连接设置」填写设备可访问的后端 API 地址。安装包的签名与生成步骤见[Android 打包说明](docs/Android打包与真机验收.md)。

**已有数据库**　备份后按当前库版本应用 `sql/migrate-*.sql`。从 v5 升级时依次应用 [v6](sql/migrate-v6-news-covers.sql)、[v7](sql/migrate-v7-announcement-covers.sql)、[v8](sql/migrate-v8-team-advisors.sql)。

**固定演示数据**　将[演示 SQL](sql/initialize-with-demo.sql)导入空库，把 `sql/seed-files/` 中的图片复制到 `APP_STORAGE` 目录，并设置 `APP_SEED=false`。

## 项目结构

| 目录 | 内容 |
| --- | --- |
| `poster-design-springboot/` | Java 17、Spring Boot、MyBatis 后端 |
| `poster-design-vue/` | Vue 3 网页端与管理后台 |
| `poster-design-uniapp/` | UniApp Vue 3 手机 H5 与 Android App |
| `sql/` | 建表、迁移与演示数据 |
| `tools/` | 构建、运行及测试脚本 |

## 测试与文档

```bash
python tools/manage.py test
npm --prefix poster-design-uniapp run test:address
```

后端集成测试会清空 `TEST_DB_NAME` 中的业务数据。请使用库名以 `_test` 结尾的独立数据库。

[运行与验收](docs/运行与验收.md) · [API 接口](docs/api.md) · [Android 打包与联网](docs/Android打包与真机验收.md)

## 来源与许可

相关代码开源至https://github.com/AtlasTian05/Poster_design.git（main 分支）。本项目基于 [Poster_design v1](https://github.com/AtlasTian05/Poster_design/tree/v1) 改进，代码采用 [GNU GPL v3](LICENSE)。修改范围和图片授权见[来源说明](NOTICE.md)、[界面素材](docs/图片素材说明.md)与[赛事、新闻和公告配图](docs/editorial-image-credits.md)。
