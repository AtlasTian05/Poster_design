# API 约定

## v5 原版功能补齐

| 方法与路径 | 作用 |
|---|---|
| PUT /api/gallery/{workId}/like，DELETE 同路径 | 对已公开作品点赞或取消，重复操作不增加重复记录。作品详情返回当前账号状态与总数。 |
| GET、PUT /api/me/profile | 查看、更新本人显示名称、学校、邮箱、联系手机号、性别和头像。 |
| PUT /api/me/password | 校验当前密码并修改，旧会话随凭据版本失效。 |
| POST /api/competitions/{id}/team | 使用 `name` 创建队伍。 |
| PUT /api/competitions/{id}/team/advisor | 建队后，队长在征集截止前直接更新指导教师名单。`advisor` 支持每行一位，保存后可继续更换或移除。 |
| POST /api/competitions/{id}/team/invitations | 队长按参赛账号发出邀请。 |
| GET /api/me/team-invitations | 通过 sent 和 page 查询收到或发出的邀请。 |
| PUT /api/me/team-invitations/{competitionId}/{id} | 受邀人接受或拒绝，发出方可撤回。接受时复用同赛事唯一成员和名额约束。 |
| GET /api/news、/api/public-announcements 及其 /{id} | 公开新闻和赛事公告列表与详情。 |
| GET、POST /api/admin/news 及 GET、PUT、DELETE /api/admin/news/{id} | 管理新闻草稿、发布、撤回和删除。 |
| GET /api/admin/overview | 数据概览、阶段、类别、最近 14 天活动及高赞作品。 |
| DELETE /api/admin/competitions/{id} | 删除没有关联公告的赛事草稿。 |
| POST /api/admin/competitions/{id}/apply-award-rules | 在结果预览阶段按名次更新建议奖项。 |
| GET /api/me/certificates 和 /api/me/certificates/{workId}/download | 获奖者和对应团队成员查看或下载证书。 |

GET /api/auth/sms 返回 enabled。启用短信后，/api/auth/sms/code 支持 LOGIN、RESET、REGISTER 用途，分别在 /api/auth/sms/login、/reset、/register 提交验证码。已有账号通过 /api/me/sms/code 与 /api/me/sms/phone 在核对密码后绑定手机号。用户资料里的联系手机号始终与验证过的登录手机号独立维护。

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

## 作品展、收藏与消息（2026-12-05）

| 方法 | 路径（`/api`前缀） | 权限与说明 |
|---|---|---|
| GET | /gallery | 游客；`q`最多80字符，`category`最多20，`awarded=true/false`，`page=1..1000`；返回items/total/page/pageSize，每页12条 |
| GET | /gallery/{workId} | 游客；仅已发布且审核通过的结果作品，返回说明、作者或团队名、赛事、均分、名次与奖项；未公开返回404 |
| GET | /me/favorites | 已登录；`page=1..1000`，每页24条，返回items/total/page/pageSize；不返回赛事草稿 |
| GET | /me/favorites/{cid} | 已登录；返回`{"saved":true/false}` |
| PUT | /me/favorites/{cid} | 已登录；收藏公开赛事，无需请求体，重复保存幂等 |
| DELETE | /me/favorites/{cid} | 已登录；取消自己的收藏，无需请求体，重复取消幂等 |
| GET | /me/notifications | 已登录；返回items/unread，最多100条；kind为ANNOUNCEMENT/AUDIT/RESULT/DEADLINE |
| PUT | /me/notifications/read | 已登录；`{"keys":["消息key"]}`，最多100个；只允许标记当前账号可见消息 |

消息item包含key、kind、competition_id、title、content、time、read。相关赛事是已收藏或本人/团队已投稿的赛事；只显示已发布公告。审核与成绩消息只属于本人及实际团队成员，不因收藏而获得他人私有反馈。截止提醒只覆盖未来7天、仍为OPEN的相关赛事；不是系统推送或短信。

已读状态按当前用户保存。公告更新或审核状态变化时形成相应消息标识；已发布成绩使用冻结结果。未读数针对当前可见的最多100条消息，不声称覆盖全部历史。收藏不自动报名或创建队伍。新增功能不会重放失败的写请求。
