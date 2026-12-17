# 开发计划

## 当前接续点

- **第一期（v1 通用 MES + AgentScope-Java 接入）**：已完成建表、16 个核心模块、AgentScope-Java 2.0.5 流式工作台/悬浮窗、首页权限驱动 ECharts 控制台及演示数据导入。
- **第二期（v2 开源 MES 对标增强）**：**P0 ~ P2 全部 9 项规划功能已 100% 闭环落地**（含 P0-1 追溯、P0-2 排产甘特图、P0-3 缺陷库+检验方案模板+返工/CAPA、P0-4 工序防错与电子 SOP、P1-5 设备 OEE 与 MQTT 采集、P1-6 工位扫码报工终端、P1-7 工单 BOM 齐套检查、P2-8 Excel 导入导出与流转卡打印、P2-9 Agent 定时巡检简报）。

---

## 第一期（v1）：通用 MES + AgentScope-Java 基础闭环（已完成）

- [x] Phase 0：工程维护体系与架构/契约/决策笔记落盘
- [x] Phase 1：16 张 `mes_*` 表建表（`sql/mes_schema.sql` 同步至 `sql/init.sql`）与 `Generator` 批量生成
- [x] Phase 2：主数据、生产工单状态机、工序报工回写、质检与异常告警、设备运维、线边库存流水
- [x] Phase 3：AgentScope-Java 2.0.5 接入（OpenAI 兼容模型、Redis 会话与历史消息、只读+受控写两段式确认、SSE 思考/工具可展开步骤条）
- [x] Phase 4：`grandy-ui` MES 全套页面、侧边栏收缩、无遮罩可拖拽悬浮 `MES AGENT`、首页权限驱动 ECharts 控制台
- [x] Phase 5：演示数据（`sql/mes_demo_data.sql`）、前后端构建与单测、联调缺陷修复

---

## 第二期（v2）：对标开源 MES 的高价值功能演进（P0 ~ P2）

### P0｜核心车间闭环补强
- [x] **P0-1 条码 / 批次正反向追溯（Genealogy & Traceability）** *(Sprint 2.1 已完成)*
  - 建表 `mes_trace_record`（记录成品 SN/批次、工单、工序、工位、设备、领料批次、操作员、质检结果与父子件绑定关系）
  - 提供正向追溯（按原料批次/物料追影响的工单与成品）与反向追溯（按成品 SN/工单追完整生产履历与用料批次）接口、前端追溯查询页及 `MES AGENT` 追溯工具 `trace_production`
- [x] **P0-2 甘特图排产与工位派工（Scheduling & Dispatching）** *(Sprint 2.2 已完成)*
  - 建表 `mes_dispatch_task`（工位级派工任务单、班次、计划/实际时间窗、状态机与延期预警）
  - 提供按工艺路线一键自动排产（`POST /mes/dispatch/autoSchedule/{workOrderId}`）、ECharts 工位甘特图视图与 `MES AGENT` 排产分析工具 `get_schedule_overview`
- [x] **P0-3 标准质量体系（缺陷代码库 + 检验方案模板 + 返工/CAPA）** *(全部完成)*
  - [x] 建表 `mes_defect_code`（标准缺陷代码、分类、默认严重等级、建议处置措施）
  - [x] 质检记录快速选用标准缺陷代码，提供缺陷 Top N 柏拉图统计接口、前端管理页及 `MES AGENT` 工具 `get_defect_pareto`
  - [x] 建表 `mes_inspect_template`、`mes_inspect_template_item`（检验方案模板与公差上下限，质检录入自动匹配并超差判定）及 `mes_rework_order`（不合格质检一键发起返工与 CAPA 闭环单）
- [x] **P0-4 工序防错与电子作业指导书 SOP（Poka-Yoke & Digital Traveler）** *(Sprint 2.2 已完成)*
  - 报工前自动校验前序工序完工与必检点（`check_point=1`）质检放行状态，并提供 `GET /mes/workReport/checkPokaYoke` 实时预检
  - 扩展 `mes_process` 支持电子 SOP（标题、附件链接、Markdown 正文），在工序管理、排产派工与报工弹窗中直接预览

### P1｜复用现有技术栈的高回报能力
- [x] **P1-5 设备 OEE 计算与停机原因分析 + MQTT 实时采集** *(Sprint 2.3 已完成)*
  - 建表 `mes_equipment_oee`，实现时间稼动率 × 性能稼动率 × 良品率 = OEE 自动计算、设备 OEE 对比与停机原因分布看板
  - 基于 `org.eclipse.paho.mqttv5.client` 实现 `MesMqttIngestionService`（订阅 `grandy/mes/equipment/+/telemetry`）与模拟遥测上报接口 + `MES AGENT` 工具 `get_equipment_oee`
- [x] **P1-6 工位触控端 / 扫码报工极简工作台（Shop-Floor Operator Terminal）** *(Sprint 2.3 已完成)*
  - 新增 `mes/terminal` 工位终端：扫码回车锁定工单/SN、大按钮触控报工（联动 Poka-Yoke 防错与追溯写入）、一键安灯呼叫（Andon）与右侧实时电子 SOP 展示
- [x] **P1-7 工单 BOM 齐套检查（Kitting / 简易缺料运算）** *(Sprint 2.1 已完成)*
  - 按「工单计划量 × BOM 单耗 × (1 + 损耗率)」自动对比 `mes_inventory` 可用库存，计算齐套率并输出缺料明细
  - 工单页一键“齐套检查”弹窗 + `MES AGENT` 齐套分析工具 `check_work_order_kitting`

### P2｜平台化与 Agent 差异化亮点
- [x] **P2-8 Excel 批量导入导出 & 工单流转卡打印** *(Sprint 2.4 已完成)*
  - 复用 EasyExcel 实现物料导入模板下载、物料批量导入/导出（`GET /mes/material/template|export`、`POST /mes/material/import`）及工单导出（`GET /mes/workOrder/export`）
  - 新增工单流转卡接口（`GET /mes/workOrder/{id}/traveler`）与带 Code128 条码的 A4 可打印流转卡（含工序签收表与 BOM 领料清单）
- [x] **P2-9 Agent 主动定时巡检与异常归因** *(Sprint 2.4 已完成)*
  - 启用 `@EnableScheduling`，实现 `MesInspectionService` 按班次（`0 0 8,14,20 * * ?`）或控制台「一键巡检」汇总延期派工、未闭环异常、高频不良、故障/低 OEE 设备与低库存风险，自动推送简报至 `sys_message`，并注册 `MES AGENT` 工具 `run_plant_inspection`
