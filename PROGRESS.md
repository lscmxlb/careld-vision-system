# PROGRESS — 开发进度看板

> 多人/多会话协作看板：开工前先读一遍，收工时更新。
> **规则：每完成一个小功能就提交到 dev 并更新本文件**；改动长期停留在未提交状态 = 别人覆盖你的风险。

**最后更新**：2026-12-21
**当前版本**：v2.3.6（dev = main = 61dd0b6，tag v2.3.6）

## 已上线（生产 182.92.100.21，最近部署 2026-12-21）

| 功能 | 相关迁移 | 状态 |
|---|---|---|
| ⚠️ 登录端级角色隔离恢复（v2.3.5 隐私合规重写 AuthServiceImpl 时误删隔离块→家长可登医生端/管理端；auth 2.3.6 已上生产并验证 1007/200，历史第二次同类事故，教训见 AGENTS.md） | — | ✅ 已上线 |
| 医院数据统计「数据统计」弹窗：本月预约改总预约数量，新增按时间段筛选统计（新增儿童档案数量/授权记录数量/授权次数 A/B/预约次数/养护次数；弹窗点遮罩不关闭；user-service + admin-web） | — | ✅ 已上线 |
| 授权记录「取消授权」（必填原因弹窗；作废原记录加备注含时间/操作人/原因、冲销流水 change_type=7、扣减可用次数；store-web/parent-h5/doctor-h5） | 43 | ✅ 已上线 |
| 体验服务建档赠送（基础信息「体验服务」二选一 + 建档自动赠授权，store-web/schedule/child） | 42 | ✅ 已上线 |
| 医务人员删除（软删 + 姓名追加「[已经删除]」+ 释放手机号 + 4 表姓名快照）及两端列表「已经删除」筛选（v2.3.6） | — | ✅ 已上线 |
| 运营中心体验卡「导出 Excel」按钮权限（center_admin 追加 export，v2.3.6） | 41 | ✅ 已上线 |
| 家长端隐私政策合规改造（注册必选勾选 + 政策全文页 + 登录提示 + 我的入口 + user_consent 留痕，v2.3.5） | 40 | ✅ 已上线 |
| 验证码校验超级密码放行（231218，v2.3.5 auth） | — | ✅ 已上线 |
| 基础信息页「预约规则设置」注释同行显示（v2.3.4 store-web） | — | ✅ 已上线 |
| 登录端级角色隔离（医生端仅医务人员、管理端拒家长） | — | ✅ 已上线 |
| child/vision/sync 接入 GuardFilter 轻量鉴权 | — | ✅ 已上线 |
| 爽约次数返还配置（appointment_config.no_show_refund） | 38 | ✅ 已上线 |
| 用户禁用存量治理（ZF- 前缀/清手机号） | 39 | ✅ 已上线 |
| 微信支付证书恢复（dev + 生产均验证 realReady=true） | — | ✅ 已上线 |
| 医院类型与品牌 Logo（v2.3.2） | 37 | ✅ 已上线 |
| 体验卡功能（v2.3.1） | — | ✅ 已上线 |

## 医院数据统计按时间段筛选生产部署记录（2026-12-21）

- 无数据库迁移、无全库备份变更（脚本仅涉及 user-service jar 与 admin-web dist）
- 后端：沙箱构建 `careld-user-service-2.3.6.jar`（58,658,092 bytes，md5 `ab2e427e79dd74c638ffa2c5b6fd1c22`），生产旧 jar（md5 `73f1098b00498557f9cca3382b167557`）备份 `/root/backups/careld-user-service-2.3.6.bak-20261221-123621.jar`；文件名不变 ExecStart 无需改，原子替换后重启 careld-user（5.98s 启动、8282 监听、无 ERROR）
- 前端：admin-web `index-DGfP_jaj.js` / `index-89g2NKq3.css`（52 文件，属主 www-data）；旧版备份 `/root/backups/admin-web.bak-20261221-123621`；bundle 含「总预约数量」1 处、「授权记录数量/授权次数」1 处、旧提示「授权以 A/B 显示」0 处
- 验证（只读）：8 服务 active、8281-8288 全部监听、ops/med/staff/appt 均 200；超密登录后 `store-overview?storeId=7` 返回 code=200，含 `totalReserveCount`=6（不再含 `monthlyReserveCount`），`childCount`=8、`careCount`=6；`store-period-stats?storeId=7&startDate=2026-12-01&endDate=2026-12-21` 返回 code=200 且含 `newChildCount`/`grantTimes`/`grantCount`/`reserveCount`/`careCount` 五字段，start/end 回显正确
- 说明：生产未创建任何测试数据；未写 GitHub push、未 bump 版本号（沿用 2.3.6）；脚本 `.remote-tools/deploy-period.sh`、`prod-deploy-period.sh`

## 进行中

| 功能 | 相关迁移 | 状态 |
|---|---|---|

### 医院数据统计按时间段筛选（2026-12-21，沙箱验收并已上线生产）

- 后端（user-service）：`GET /api/v1/statistics/store-period-stats?storeId=&startDate=yyyy-MM-dd&endDate=yyyy-MM-dd`
  - 返回 `StorePeriodStats`：`storeId`、`startDate`、`endDate`、`newChildCount`、`grantTimes`、`grantCount`、`reserveCount`、`careCount`
  - 口径：新增儿童档案=child_profile 按 created_at 落在 [startDate, endDate+1天) 且未删除且 status<>2；授权次数=child_service_record change_type IN (1,6) 且 voided=0 且未删除的记录条数（按 created_at）；授权数量=上述记录 change_count 合计；预约次数=reserve_order 按 reserve_date 落在区间且 status<>4 且未删除；养护次数=care_record 按 care_date 落在区间且 status IN (1,2) 且未删除
  - 校验：缺日期或 startDate>endDate → 400；医院不存在 → 404；`DataScopeHelper.resolveStoreId` 仍生效（门店用户只能查本店）
- 原有动态统计调整（2026-12-21 追加）：`storeOverview` 的 `monthlyReserveCount` 改为 `totalReserveCount`（总预约数量：全部未删除且 status<>4 的预约记录，不再限定当月），前端卡片文案改为「总预约数量」；按时间段统计中授权两项合并为一张卡，以 `A/B` 显示（A=授权记录数量 grantTimes，B=授予次数合计 grantCount），卡片文案「授权记录数量/授权次数」，4 张卡片同排；数据统计弹窗加 `:close-on-click-modal="false"`，点击遮罩不自动关闭（沙箱浏览器验证点击遮罩后弹窗保持打开，✕ 按钮仍可关闭）；按用户要求移除查询结果上方的「统计时段：… 授权以 A/B 显示…」提示行
- 前端（admin-web 医院列表「数据统计」弹窗）：动态统计数据下方新增「按时间段统计」区块，含日期范围选择器（value-format YYYY-MM-DD、不可清空、默认当月 1 日至今天）+ 查询按钮；查询后展示统计时段提示、口径提示（不含已作废）及 4 张统计卡（新增儿童档案数量/授权记录数量/授权次数/预约次数/养护次数）
- 沙箱验证：`/tmp/test_period_stats.py` ALL PASS（基线对账、临时数据增量 newChild+2/grantTimes+2/grantCount+6/reserveCount+3/careCount+2、单日边界、start>end 400、缺参 400、医院不存在 404、无 token 拒绝、门店用户强制本店；临时数据已物理清理 leftover 0/0/0）；admin-web 5172 浏览器端到端：打开弹窗默认 2026-12-01~2026-12-21，改用日期选择器查询 2026-09-01~2026-09-30 后展示 2 / 4/22 / 2 / 2，与 SQL 对账完全一致，4 张卡片同排；`store-overview` 总预约数量在门店 2/7/10/11 与 SQL 对账一致（3/20/1/2），接口不再返回 monthlyReserveCount
- 说明：已上线生产（2026-12-21，见上方生产部署记录），未写 GitHub；测试脚本 /tmp/test_period_stats.py 已从沙箱删除

## 授权记录取消授权生产部署记录（2026-12-21）

- 数据库：全库备份 `/root/backups/careld_vision-pre-mig43-20261221-112136.sql.gz`（160,078 bytes，`gzip -t` 通过）；执行迁移 43，`child_service_record` 新增 `voided TINYINT NOT NULL DEFAULT 0`；存量 157 条记录 `voided` 均为 0
- 后端：沙箱重新构建 `careld-child-service-2.3.6.jar`（md5 `7a35290b24070c4564c36a572c0dcabe`），生产旧 jar 备份 `/root/backups/careld-child-service-2.3.6.bak-20261221-112136.jar`（md5 `177f8515d33e52464d04558ca20e56ae`）；文件名不变 ExecStart 无需改，原子替换后重启 careld-child（5.6s 启动、8284 监听、无 ERROR）
- 前端：store-web `index-BdX-HOZv.js`（44 文件）、parent-h5 `index-C31KXWj2.js`（60 文件）、doctor-h5 `index-BypGV_u6.js`（60 文件）；旧版备份 `/root/backups/{store-web,parent-h5,doctor-h5}.bak-20261221-112136`；bundle 分别含「取消授权」/「授权作废」
- 验证（只读）：8 服务 active、8281-8288 全部监听、ops/med/staff/appt 均 200；超密登录后 `GET /api/v1/children/service-records/page` 返回 code=200、total=20，列表行含 `voided` 与 `childRemaining` 字段
- 说明：生产未创建任何测试档案/授权记录；未写 GitHub push、未 bump 版本号（沿用 2.3.6）
- 脚本：`.remote-tools/deploy-void-auth.sh`、`prod-deploy-void.sh`

### 授权记录取消授权（2026-12-21 开发与沙箱验证）

- 迁移 43：`child_service_record` 新增 `voided TINYINT NOT NULL DEFAULT 0`
- 后端（child-service）：`POST /api/v1/children/service-records/{id}/cancel`（body `{reason}`）
  - 仅 change_type=1/6（预约授权/体验卡兑换）可取消；家长 userType=3 → 403；已作废/原因空白/原因>100 字 → 400
  - 仅当儿童 `remaining_count >= 该记录 change_count` 允许取消（否则 400 提示剩余不足），扣减用 `remaining_count >= count` 条件 UPDATE 防并发
  - 原记录 `voided=1`，备注追加「yyyy-MM-dd HH:mm 被 {操作人} 作废；取消原因：{原因}」（保留原备注、总长≤255）；写冲销流水 change_type=7、change_count=-N、remark「作废授权记录 #{id}，取消原因：…」；操作日志 action=cancelGrant
  - 授权记录分页补充返回 `voided`、`childRemaining`（儿童当前可用次数）
- 前端：store-web 授权记录页新增「操作」列（已作废 → 标签；剩余不足 → 禁用按钮+tooltip 说明；否则「取消授权」→ 必填原因弹窗 maxlength 100）；导出增加「状态」列；child 页流水、parent-h5/doctor-h5 字典补充 change_type=7「授权作废」
- 沙箱验证：API 全链路通过（合法取消、备注格式、冲销流水、重复取消、次数不足拒绝、家长 403、原因校验）；store-web 5175 浏览器端到端通过（按钮禁用/已作废标签/空原因阻止/成功提交后列表刷新与 DB 扣减）；临时儿童/记录/预约及操作日志已物理清理
- 备注：共享沙箱开发环境中另一会话曾在本次临时儿童上建过预约单（reserve_order 172），已随临时数据清理；非本功能问题

## 体验服务建档赠送生产部署记录（2026-11-10）

- 数据库：全库备份 `/root/backups/careld_vision-pre-mig42-20261110-111902.sql.gz`（145,502 bytes，`gzip -t` 通过）；执行迁移 42，`appointment_config` 新增 `trial_gift_enabled`（默认 0）/`trial_gift_count`（默认 1），7 个门店配置行全部保持默认值，未改动任何既有配置
- 后端：`careld-schedule-service-2.3.6.jar`（md5 `cbbc108871a50efd2bea3b2028b7a6b9`）、`careld-child-service-2.3.6.jar`（md5 `177f8515d33e52464d04558ca20e56ae`），生产/构建机一致；备份 unit 后 ExecStart 由 2.3.3 切到 2.3.6，daemon-reload，先 schedule（8285）后 child（8284）分批重启
- 前端：store-web `index-WhOIehKY.js`（44 文件），旧版备份 `/root/backups/store-web.bak-20261110-111956`，原子替换后属主 www-data
- 验证：8 个服务全部 active、8281-8288 全部监听、ops/med/staff/appt 均 200；超密只读登录后 `GET /api/v1/appointment-config` 返回 `trialGiftEnabled=0`、`trialGiftCount=1`（`HAS_TRIAL_FIELDS=True`）；basic-info 页 200，bundle 含「体验服务」与 `trialGiftEnabled`；med 端超密只读登录 UI 验证「体验服务」行渲染、默认「不赠送」、切「赠送」显示次数输入=1，刷新后复位（未保存）；日志仅 2 条探活 `/actuator/health` 的 No static resource，无业务 ERROR
- 说明：未创建任何生产测试档案/授权数据；jar 沿用 2.3.6 版本号（未发新 tag），仅替换 child/schedule 两个 jar

## v2.3.6 生产部署记录（2026-10-29）

- 数据库：部署前全库备份 `/root/backups/careld_vision-pre-v236-20261029-122354.sql.gz`（140,862 bytes）；执行迁移 41，`center_admin` 的 `trialcard:view` actions 已追加 `export`（JSON_CONTAINS=1）；清理 Redis `careld:perm:user:*` 权限缓存
- 后端：`careld-user-service-2.3.6.jar`（md5 `73f1098b00498557f9cca3382b167557`，生产/构建机一致），systemd ExecStart 切换后重启，8 个服务全部 active、8282 监听、日志 0 ERROR
- 前端：admin-web `index-hIpuicQx.js`（52 文件）、store-web `index-DOdBIgJd.js`（44 文件），旧版本备份于 `/root/backups/{admin-web,store-web}.bak-20261029-122419`
- 验证：公网 ops/med/staff/appt 均 200；API 登录成功，`status=2` 返回 200/0 条、`status=1` 11 条；admin-web 医务人员页「已经删除」筛选 UI 9/9 通过（截图 `/tmp/verify-236-prod-shots/`）
- 未覆盖：store-web 医务人员页与运营中心体验卡导出按钮未用真实医院/运营中心账号做 UI 登录验证（已通过 dist bundle 含新代码 + 公网 200 + 权限数据校验替代）

## 待办 / 遗留

- [ ] **支付回调 HTTPS 证书**：dev `https://h5.careld.net`、生产 `https://h51.careld.net` 均未配 SSL 证书，支付成功回调收不到，目前靠人工对账
- [ ] 生产服务器 /root/careld/repo 未重建（仅本地打包上传 jar/dist 的更新方式）
- [ ] 生产旧机 8080/8081/8082 后备入口未在新机配置

## 协作约定（必读）

1. **改代码前先 `git pull origin dev`**，改完尽快小步提交，不要攒大批未提交改动
2. **登录隔离等关键不变量见 [AGENTS.md](AGENTS.md)**——这些代码块任何人（含 AI 会话）不得删除
3. 提交分支为 dev；发布时同步 main（`git push origin dev:main` + 打 tag）
4. 生产部署：本地打包 → 上传 jar/dist → 重启；迁移 SQL 放 `database/mysql/migration/` 递增编号，生产执行前必须先备份库
5. 生产数据库备份放共享盘 db-dumps/，不入仓库
