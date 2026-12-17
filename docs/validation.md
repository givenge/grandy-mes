# 验证记录

按日期记录实际执行的验证命令、结果、证据与未验证范围。

## 2026-12-17

### 1. 环境基线检查
- 命令：`mvn -version` / `node -v`
- 结果：通过 — Apache Maven 3.9.16，Java 25.0.5.1（Temurin），Node.js v24.14.0

### 2. 数据库建表与菜单种子初始化
- 命令：执行 `sql/mes_schema.sql`（16 张 `mes_*` 表 + 16 条菜单/权限种子及 `admin` 角色授权）
- 结果：通过 — `Executed 33 SQL statements successfully.`

### 3. 代码生成器运行
- 命令：`java -cp ... com.grandy.framework.generator.Generator --backend-only mes_material ... mes_inventory_txn`
- 结果：通过 — 全部 16 张表生成基础 Domain / `.dto` / Service / Controller 骨架，随后补充 Jimmer 关联与业务逻辑。

### 4. 后端编译与单元测试
- 命令：`mvn -pl grandy-web -am test -Dtest=MesAgentActionServiceTest -Dsurefire.failIfNoSpecifiedTests=false`
- 结果：通过 — `grandy-framework` 与 `grandy-web` 编译通过（Jimmer APT 正常生成所有 16 个 MES 实体与 DTO），`MesAgentActionServiceTest` 2/2 通过（覆盖权限守卫、归属用户校验、防重复确认与取消流程）。

### 5. 前端类型检查与生产构建
- 命令：`cd grandy-ui && npm run build`（`vue-tsc && vite build`）
- 结果：通过 — 0 TS 错误，1559 个模块打包完成（耗时 6.06s）。

### 6. Sprint 2.1（缺陷代码库、正反向追溯、BOM 齐套检查）
- SQL 初始化：执行 `sql/mes_v2_schema.sql`（建表 `mes_defect_code`、`mes_trace_record`，新增菜单与演示数据，并同步至 `sql/init.sql`）— `Executed 9 SQL statements successfully.`
- 代码生成：`Generator --backend-only mes_defect_code mes_trace_record` — 通过，生成 8 个基础骨架文件后补充 Jimmer 关联与业务接口。
- 后端单测与打包：`mvn -pl grandy-web -am test '-Dtest=MesAgentActionServiceTest' '-Dsurefire.failIfNoSpecifiedTests=false'` + `mvn -pl grandy-web package -DskipTests` — 通过（2/2 测试通过，83 个源文件编译并重新打包 `grandy-web.jar`）。
- 前端构建：`Set-Location d:\project\grandy-mes\grandy-ui; npm run build` — 通过（0 TS 错误，2157 模块构建成功，耗时 5.07s）。

### 7. Sprint 2.2（工位排产甘特图、工序防错 Poka-Yoke 与电子 SOP）
- SQL 初始化：执行 `sql/mes_v2_2_schema.sql`（扩展 `mes_process` SOP 字段、建表 `mes_dispatch_task`、新增菜单与演示数据，并同步至 `sql/init.sql`）— `Executed 14 SQL statements successfully.`
- 代码生成：`Generator --backend-only mes_dispatch_task` — 通过，生成 4 个基础骨架文件后补充 Jimmer 关联、甘特图与自动排产接口。
- 后端单测与打包：`mvn -pl grandy-web -am test '-Dtest=MesAgentActionServiceTest' '-Dsurefire.failIfNoSpecifiedTests=false'` + `mvn -pl grandy-web package -DskipTests` — 通过（2/2 测试通过，86 个源文件编译并重新打包 `grandy-web.jar`）。
- 前端构建：`Set-Location d:\project\grandy-mes\grandy-ui; npm run build` — 通过（0 TS 错误，2171 模块构建成功，耗时 10.76s）。

### 8. Sprint 2.3（设备 OEE、MQTT v5 实时采集与工位触控终端）
- SQL 初始化：执行 `sql/mes_v2_3_schema.sql`（建表 `mes_equipment_oee`，新增 `设备 OEE` 与 `工位终端` 菜单及演示数据，并同步至 `sql/init.sql`）— `Executed 9 SQL statements successfully.`
- 代码生成：`Generator --backend-only mes_equipment_oee` — 通过，生成 4 个基础骨架文件后补充 Jimmer 关联、OEE 计算与 MQTT v5 采集服务。
- 后端编译与单测：`mvn -pl grandy-web -am test '-Dtest=MesAgentActionServiceTest' '-Dsurefire.failIfNoSpecifiedTests=false'` + `mvn -pl grandy-web package -DskipTests` — 通过（2/2 测试通过，91 个源文件编译并重新打包 `grandy-web.jar`）。
- 前端构建：`Set-Location d:\project\grandy-mes\grandy-ui; npm run build` — 通过（0 TS 错误，2177 模块构建成功，耗时 5.69s）。

### 9. Sprint 2.4（Excel 批量导入导出、工单流转卡打印与定时智能巡检）
- 后端单测与打包：`mvn -pl grandy-web -am test '-Dtest=MesAgentActionServiceTest' '-Dsurefire.failIfNoSpecifiedTests=false'` + `mvn -pl grandy-web package -DskipTests` — 通过（2/2 测试通过，93 个源文件编译并重新打包 `grandy-web.jar`）。
- 前端构建：`Set-Location d:\project\grandy-mes\grandy-ui; npm run build` — 通过（0 TS 错误，2179 模块构建成功，耗时 5.68s）。

### 10. P0-3 补齐（检验方案模板与不良品返工/CAPA 闭环）
- SQL 初始化：执行 `sql/mes_v2_4_p03_schema.sql`（建表 `mes_inspect_template`、`mes_inspect_template_item`、`mes_rework_order`，新增 `检验方案` 与 `返工与CAPA` 菜单及演示数据，并同步至 `sql/init.sql`）— `Executed 13 SQL statements successfully.`
- 代码生成：`Generator --backend-only mes_inspect_template mes_inspect_template_item mes_rework_order` — 通过，生成 12 个基础骨架文件后补充主子表关联与业务接口。
- 后端单测与打包：`mvn -pl grandy-web -am test '-Dtest=MesAgentActionServiceTest' '-Dsurefire.failIfNoSpecifiedTests=false'` + `mvn -pl grandy-web package -DskipTests` — 通过（2/2 测试通过，100 个源文件编译并重新打包 `grandy-web.jar`）。
- 前端构建：`Set-Location d:\project\grandy-mes\grandy-ui; npm run build` — 通过（0 TS 错误，2183 模块构建成功，耗时 5.69s）。

### 11. 浏览器全量端到端巡检与回归验证
- 覆盖范围：`http://localhost:5173` 登录 + `/dashboard`（含设备状态语义配色、一键巡检弹窗）+ 全部 v2 新增与改造页面（`mes/material`、`mes/workOrder` 齐套与流转卡、`mes/dispatch` 甘特图与 SOP、`mes/terminal` 工位终端与防错、`mes/workReport` 报工防错与 SOP、`mes/quality` 方案公差自动匹配与发起返工、`mes/defectCode` 柏拉图、`mes/trace` 正反向追溯、`mes/inspectTemplate`、`mes/rework`、`mes/oee` 看板与模拟遥测）。
- 发现并修复：
  1. 修复 `dashboard/index.vue` 中 `PageHeading` 默认插槽误写为 `#actions` 导致「一键巡检」「刷新」按钮未显示。
  2. 修复 `workOrder/index.vue` 切换工单打开流转卡/齐套弹窗未先清空旧数据的问题，为 `MesWorkOrderService.getTravelerCard` 增加默认工艺路线回退，并补齐 `RT-GD5000` 演示工序步骤。
  3. 修复 `defectCode/index.vue` 柏拉图图例与右侧 Y 轴标题重叠问题。
- 回归结果：通过 — 全部 13 个功能域与 3 项修复复测通过，0 控制台错误、0 接口异常。

### 12. 生产加固（6项补齐）与 6 角色全流程端到端模拟
- 自动化单测：`mvn -pl grandy-web -am test '-Dtest=MesAgentActionServiceTest,MesEquipmentOeeServiceTest,RateLimitAspectTest,MesWorkReportServiceTest,MesWorkOrderZplTest' '-Dsurefire.failIfNoSpecifiedTests=false'` — 通过（7/7 全部通过，覆盖 OEE 计算、报工回写与删除冲销、ZPL 标签生成、接口限流降级、Agent 确认守卫）。
- 6 角色浏览器全流程实测（`http://localhost:5173`，工单 `WO20261217154748C644`）：
  1. `pmc01`（计划员）：验证菜单隔离、新建工单（计划 10）、BOM 齐套检查、下达、流转卡（Code128 + ZPL）与自动排产生成 3 条派工单。
  2. `wms01`（仓管员）：验证库存行锁领料扣减（`65 -> 63`）且流水自动绑定登录人 `王芳(仓管员)`。
  3. `op01`（操作员，绑定 `WS-02` 车间隔离）：验证无权操作按钮隐藏、操作员锁定 `陈涛(操作员)`、跳序触发 Poka-Yoke 防错拦截、第 1 工序查看电子 SOP 并扫码报工（合格 5 / 不良 1，同步写入 SN `SN-SIM-0001` 追溯链）。
  4. `qc01`（质检员）：验证质检员锁定 `赵静(质检员)`、自动匹配 `TPL-IPQC-GD3000` 公差项、实测超差自动判 `FAIL`、一键发起返工单 `RW20261217155310898B` 并完成 RCA/CAPA 闭环（返工合格 1）、按 `SN-SIM-0001` 反向追溯关联到报工与质检记录。
  5. `eq01`（设备维护员）：验证模拟 MQTT 遥测上报实时重算 `EQ-ASM-001` OEE（`80.21% -> 82.82%`）。
  6. `admin`（厂长）：验证工单 `WO20261217154748C644` 完工数准确为 `6`（报工 5 + 返工闭环自动回写 1），并执行全厂「一键巡检」。
- 模拟过程中发现并修复的 3 个缺陷：
  1. 修复 `grandy-ui/src/directives/permission.ts` 直接 `removeChild` 导致 Vue 3 同级 `v-if` 节点补丁时抛出 `insertBefore NotFoundError` 的问题（改为保留 DOM 锚点并切换 `display: none`）。
  2. 修复 `MesInspectionService` 读取生产良率键名 `yieldRate` -> `yieldRatePercent` 导致简报良率显示 0% 的问题。
  3. 修复 `layout/index.vue` 退出登录时未先清理未读消息轮询引发的控制台竞态日志。

### 未验证范围
- 外部真实 EMQX Broker 与真实斑马打印机硬件联调需在现场环境配置环境变量后验证。
