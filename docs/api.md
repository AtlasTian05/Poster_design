# API 约定

基址 `/api`。JSON使用UTF-8；成功响应直接返回对象或数组，不另套统一data层。
需要身份的请求携带 `Authorization: Bearer <token>`，有效期2小时。
下文cid为赛事ID、wid为作品ID、uid为用户ID，id含义按对应行解释。
不能把作品ID、报名ID、评委分配ID或文件ID混用。示例ID需从实际响应获取。

## 认证与公共信息

| 方法 | 路径 | 身份 | 请求/返回 |
|---|---|---|---|
| GET | /health | 公开 | `{"status":"UP"}`，不代替数据库业务验收 |
| POST | /auth/register | 公开 | username/password/displayName；201返回参赛者资料 |
| POST | /auth/login | 公开 | username/password；返回token及user |
| GET | /me | 已登录 | 当前用户资料，不含密码哈希 |
| GET | /competitions | 公开 | q、category、status、page；返回items/page/pageSize |
| GET | /competitions/recommendations | 公开，可带身份 | 最多3条，含recommendation_reason |
| GET | /competitions/{cid} | 公开 | 非草稿赛事详情 |
| GET | /competitions/{cid}/announcements | 公开 | 已发布公告，排除草稿赛事 |
| GET | /competitions/{cid}/results | 公开 | 仅已公布结果，含名次/均分/奖项 |
| GET | /files/{id} | 按对象权限 | PNG二进制，不是JSON |

赛事列表page从1开始，固定每页24条，无total字段。q最长80、category最长20。
status可用OPEN/JUDGING/PUBLISHED；草稿仅后台可见。
推荐排除已参与赛事和过期OPEN，按精选、参赛类别偏好、征集状态、截止排序，理由真实返回。

## 团队和参赛（PARTICIPANT）

| 方法 | 路径 | 请求/返回 |
|---|---|---|
| GET | /me/teams | 当前用户所属赛事队伍 |
| GET | /competitions/{cid}/team | 当前队伍、members、is_captain、submitted；未入队为空对象 |
| POST | /competitions/{cid}/team | `{"name":"队伍名称"}`，201创建队伍 |
| POST | /competitions/{cid}/team/join | `{"code":"16位十六进制邀请码"}` |
| PUT | /competitions/{cid}/team | name，队长改名 |
| POST | /competitions/{cid}/team/invite-code | 队长更新邀请码 |
| DELETE | /competitions/{cid}/team/members/{uid} | 队长移除其他成员 |
| POST | /competitions/{cid}/team/leave | 非队长退出 |
| DELETE | /competitions/{cid}/team | 队长解散 |
| POST | /competitions/{cid}/entries | title/description/fileId；201返回workId |
| GET | /me/entries | 个人和本队参赛记录、审核、can_edit、已发布成绩 |
| PUT | /me/entries/{id}/work | id为报名ID；title/description/fileId |

建队允许暂有1人，至少2人才可投稿，最多4人。个人参赛与入队互斥。
队伍属于单场赛事；所有队伍修改需处于有效征集期且未投稿。投稿后锁定名单。
服务端由成员关系识别团队，不接收teamId；仅队长提交/修改团队作品，普通成员只读。
作品修改后重新待审核；截止后不能修改，即使管理员尚未切换阶段。

## 上传

`POST /files` 使用multipart/form-data，字段file；purpose默认WORK。
参赛者上传WORK，管理员上传COVER。201返回 `{"id":文件ID}`。
不要把文件ID键误写成fileId；提交作品时才使用fileId字段。
限制8MB、2000万像素，实际解码PNG/JPEG后重新编码PNG。
未公开作品文件仅本人、对应团队成员、分配评委、管理员可读；公开作品可公开读取。
文件接口不接受客户端存储路径。

## 评委（JUDGE）

| 方法 | 路径 | 请求/返回 |
|---|---|---|
| GET | /judge/assignments | 本人分配任务、作品、赛事状态和本人已有评分 |
| PUT | /judge/assignments/{id}/review | id为分配ID；score/comment |

分数0至100，最多两位小数，评语必填且最长1000字符。
仅JUDGING阶段可保存；不能为他人的任务评分，发布后冻结。

## 管理员（ADMIN）

| 方法 | 路径 | 请求/返回 |
|---|---|---|
| GET | /admin/competitions | 后台赛事，包含草稿 |
| POST | /admin/competitions | title/category/description/deadline/coverId，201返回id |
| PUT | /admin/competitions/{cid} | 同上，仅编辑草稿 |
| POST | /admin/competitions/{cid}/open | DRAFT转OPEN |
| POST | /admin/competitions/{cid}/start-judging | 截止且审核完成，OPEN转JUDGING |
| GET | /admin/competitions/{cid}/works | 投稿、审核、团队、分配数、评分数和评分明细 |
| GET | /admin/competitions/{cid}/teams | 队长与成员名单及投稿状态，不返回邀请码 |
| PUT | /admin/competitions/{cid}/works/{wid}/audit | status为APPROVED/REJECTED，comment最多500 |
| GET | /admin/judges | 可用评委 |
| PUT | /admin/competitions/{cid}/works/{wid}/assignments | judgeIds，恰好2名不同启用评委 |
| PUT | /admin/competitions/{cid}/works/{wid}/award | label，指定允许奖项 |
| GET | /admin/competitions/{cid}/result-preview | 评审完成后预览，不直接公开 |
| POST | /admin/competitions/{cid}/publish | 写入快照并转PUBLISHED |
| PUT | /admin/competitions/{cid}/featured | `{"featured":true}`或false |
| GET | /admin/users | q/role/page，25条分页 |
| POST | /admin/users | username/password/displayName/role，201返回id |
| PUT | /admin/users/{uid}/enabled | `{"enabled":true}`或false |
| GET | /admin/announcements | 可选competitionId，包含草稿，最多100条 |
| POST | /admin/announcements | competitionId/title/content/published，201返回id |
| PUT | /admin/announcements/{id} | 同上，禁止移动到其他赛事 |
| DELETE | /admin/announcements/{id} | 仅撤回后的草稿可删 |

审核退回必须填写原因，已分配评委的作品不能再改审核。只有APPROVED作品可以分配和发布。
已有评分后不可换评委；评委须回避本人或所在团队作品。
停用仍有进行中评审任务的评委会被拒绝；管理员账号不可停用。
创建账号仅允许PARTICIPANT/JUDGE，不允许由此创建管理员。
所有合格作品均完成两名评分才能预览/发布；同分名次1、1、3，均分使用定点数。
label只允许空串（不授奖）、一等奖、二等奖、三等奖、优秀奖，发布后冻结。

## 请求校验和错误

- username：4至24位英文字母、数字、下划线；displayName：非空且最多30字符。
- password：8至72字符，还须满足BCrypt的UTF-8字节不超过72限制。
- 赛事title最多80、category最多20、description最多3000；deadline为无时区本地日期时间，按服务端Asia/Shanghai解释，如`2099-01-01T12:00:00`。
- 作品title最多80、description最多1500，fileId为本人的正整数文件ID。
- 公告title最多80、content最多3000；队名最多40。
- 400参数不合法；401未登录/token无效；403角色或归属拒绝；404资源不存在；409重复记录或业务状态冲突；413文件过大。
- 业务/校验错误返回message。安全链及容器错误不保证相同JSON结构，客户端须提供状态码及网络错误回退。
- 创建接口一般返回201，其余成功为200。断网后不能靠重复点击判断创建是否成功，应刷新查询核对。
- 并发测试仅在隔离的*_test数据库执行，会清空该测试库业务表。不要将测试配置指向正式数据。
