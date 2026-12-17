# 系统架构

## 1. 总体分层

`grandy-mes` 基于 Spring Boot 4.0.3 + Java 25 + Jimmer 0.10.6 + Sa-Token 1.45.0 + MySQL 8 + Redis，前端为 `grandy-ui`（Vue 3 + TypeScript + Element Plus + Pinia）。

- `grandy-framework`：通用框架能力（全局异常、`Result<T>`、Sa-Token 认证与角色权限缓存、Redis、操作日志 `@Log`、对象存储、MQTT）。
- `grandy-web`：业务应用层（系统管理 + 通用 MES 业务域 + AgentScope-Java 智能体模块）。
- `grandy-generator`：基于 MySQL 表结构生成 Jimmer 实体、`.dto`、Service、Controller、Vue API/页面骨架的代码生成器。
- `grandy-ui`：前端管理台（系统管理、MES 业务页面、SSE 流式 Agent 工作台）。

## 2. 通用 MES 领域模型

所有业务表统一前缀 `mes_`，继承 `BaseEntity`（`create_by`、`create_time`、`update_by`、`update_time`、`remark`），逻辑删除字段统一使用 `del_flag`（`0` 存在 / `2` 删除）。

### 2.1 基础主数据域（Master Data）
- `mes_material`（物料/产品主数据）：编码、名称、规格、类型（RAW 原料 / SEMI 半成品 / FINISHED 成品）、单位、安全库存、状态。
- `mes_bom` / `mes_bom_item`（物料清单）：父物料、版本号、是否默认版本、子物料与单耗/损耗率。
- `mes_workshop`（车间）与 `mes_workstation`（产线/工位）：车间 → 工位层级，关联状态与负责人。
- `mes_process`（标准工序）与 `mes_route` / `mes_route_step`（工艺路线与工序步骤）：定义产品的标准加工顺序、工位类型、标准工时、是否质检点。

### 2.2 生产执行域（Production Execution）
- `mes_work_order`（生产工单）：工单号、产品物料、工艺路线、车间、计划数量、完工/报废数量、计划起止时间、状态机（`DRAFT` → `RELEASED` → `IN_PROGRESS` → `COMPLETED` / `CLOSED`）。
- `mes_work_report`（工序报工记录）：关联工单、工序步骤、工位、报工人、合格数、不良数、工时、批次号、报工时间；报工自动回写工单完工/报废进度。

### 2.3 质量与异常域（Quality & Exception）
- `mes_quality_record`（质检记录）：关联工单/报工、检验类型（`IQC` / `IPQC` / `FQC`）、抽检数、合格数、不良数、判定结果（`PASS` / `FAIL`）、不良原因与处置措施。
- `mes_exception`（生产异常/安灯记录）：关联工单/工位/设备、异常类型（`EQUIPMENT` / `MATERIAL` / `QUALITY` / `PROCESS`）、等级、状态（`OPEN` → `HANDLING` → `CLOSED`）、上报人、处理人、关闭结论；上报高级别异常可联动 `sys_message` 发送告警通知。

### 2.4 设备运维域（Equipment）
- `mes_equipment`（设备台账）：设备编码、名称、型号、所属工位、状态（`RUNNING` / `IDLE` / `MAINTENANCE` / `FAULT`）、责任人、最近点检时间。
- `mes_equipment_log`（设备点检与报修记录）：类型（`INSPECTION` 点检 / `REPAIR` 报修）、设备、结果/故障描述、处理状态、处理人。

### 2.5 线边库存域（Inventory）
- `mes_inventory`（线边物料库存）：物料、车间/库位、批次号、当前数量、锁定数量。
- `mes_inventory_txn`（领料/退料/入库流水）：单据号、类型（`ISSUE` 领料 / `RETURN` 退料 / `INBOUND` 完工入库 / `ADJUST` 盘点）、关联工单、物料、数量变化与结余。

## 3. AgentScope-Java 接入架构

基于 AgentScope Java `2.0.5`（`agentscope-core` + `agentscope-extensions-model-openai` + `agentscope-extensions-redis`）：

- **模型层**：使用 `OpenAIChatModel`（OpenAI 兼容协议），通过 `application.yml` / 环境变量配置 `base-url`、`api-key`、`model-name`，默认关闭或未配置 key 时给出明确业务提示而不影响常规 MES 启动。
- **状态与会话持久化**：使用 `RedisAgentStateStore`（复用项目 Redis 配置，独立 key 前缀 `grandy:mes:agent:session:`）持久化多轮上下文，并以 `RuntimeContext(userId, sessionId)` 实现多用户与多会话隔离。
- **工具层（Toolkit）**：
  - **只读分析工具（`readOnly = true`）**：工单进度查询、产能/良率统计汇总、生产异常与质检不良查询、BOM/工艺路线检索、设备状态与线边库存查询。
  - **受控写操作工具（`readOnly = false`）**：创建生产工单草稿、提交工序报工、登记生产异常并推送告警消息、发起线边领料申请。
- **权限与安全边界**：
  - 所有工具执行均绑定当前 Sa-Token 登录用户身份与权限标识（`@SaCheckPermission` 等价校验在工具入口强制检查）。
  - 写操作工具接入 AgentScope `PermissionContextState`（`ASK` 策略）或两段式人工确认机制：Agent 先生成待确认操作卡片并返回前端，用户点击确认后才执行真实落库，并记录操作审计日志。
- **流式传输**：后端提供 `SseEmitter` / `Flux` SSE 接口，消费 `agent.streamEvents(...)` 的 `TEXT_BLOCK_DELTA`、`TOOL_CALL_START`、`TOOL_RESULT_END`、待确认事件等，实时推送至 `grandy-ui` Agent 工作台。
