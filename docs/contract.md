# 跨端契约与工程边界

## 1. 后端接口与 DTO 约束

- **统一响应**：普通 REST 接口统一返回 `com.grandy.framework.domain.Result<T>`（`code` / `msg` / `data`）；分页返回 Jimmer `Page<T>`（`rows`、`totalRowCount`、`totalPageCount`）。
- **DTO 强制规范**：所有请求入参（`input`、`specification`）与响应视图（`View`）均定义在 `grandy-web/src/main/dto/*.dto`，禁止在 `src/main/java` 下手写同类 DTO。
- **路由前缀**：
  - MES 主数据：`/mes/material`（含 `GET /template`、`GET /export`、`POST /import`）、`/mes/bom`、`/mes/workshop`、`/mes/workstation`、`/mes/process`、`/mes/route`
  - 生产执行：`/mes/workOrder`（含 `GET /export`、`GET /{id}/kitting` BOM 齐套检查、`GET /{id}/traveler` 流转卡）、`/mes/workReport`（含 `GET /checkPokaYoke` 工序防错与 SOP 预检）、`/mes/dispatch`（含 `GET /gantt`、`POST /autoSchedule/{workOrderId}`、开工/暂停/完工）
  - 质量与异常：`/mes/quality`、`/mes/exception`、`/mes/defectCode`（含 `GET /pareto` 柏拉图统计）、`/mes/trace`（含 `GET /search` 正反向追溯）、`/mes/inspectTemplate`（含 `GET /match`）、`/mes/rework`（含 `POST /fromQuality/{id}`、`POST /{id}/start|close`）
  - 设备与库存：`/mes/equipment`、`/mes/equipmentLog`、`/mes/oee`（含 `GET /dashboard`、`GET /mqtt/status`、`POST /telemetry/simulate`）、`/mes/inventory`
  - 智能体：`/mes/agent`（含 `GET /inspection/latest`、`POST /inspection/run` 智能巡检简报）
- **分页参数修正**：`PageQuery` 的 `pageIndex` 从 0 开始（`pageQuery.getOffset() / pageQuery.getPageSize()`），从 `Generator` 生成后须核对 `fetchPage` 第一个参数，避免直接传 `offset`。

## 2. 权限标识约定

遵循现有 `sys_menu` 与 Sa-Token 权限规则（`<域>:<模块>:<动作>`）：

- `mes:material:list|add|edit|remove`
- `mes:bom:list|add|edit|remove`
- `mes:workshop:list|add|edit|remove`
- `mes:route:list|add|edit|remove`
- `mes:workOrder:list|add|edit|release|start|complete|remove`
- `mes:workReport:list|add`
- `mes:dispatch:list|add|edit|remove`
- `mes:quality:list|add|edit`
- `mes:defect:list|add|edit|remove`
- `mes:trace:list|add|remove`
- `mes:inspectTemplate:list|add|edit|remove`
- `mes:rework:list|add|edit|remove`
- `mes:exception:list|add|handle|close`
- `mes:equipment:list|add|edit|log`
- `mes:oee:list|add|edit|remove`
- `mes:inventory:list|txn`
- `mes:agent:chat|action`（`chat` 允许对话与只读查询，`action` 允许触发受控写操作确认）

## 3. Agent SSE 流式协议约定

- `POST /mes/agent/chat/stream`（`text/event-stream`）
  - 入参：`sessionId`、`message`
  - 事件类型：
    - `text_delta`：`{"delta": "..."}`（增量文本）
    - `tool_start`：`{"toolCallId": "...", "name": "...", "input": {...}}`
    - `tool_result`：`{"toolCallId": "...", "name": "...", "status": "SUCCESS|ERROR", "summary": "..."}`
    - `action_confirm`：`{"actionId": "...", "toolName": "...", "title": "...", "payload": {...}}`（写操作权限校验通过后下发的人工确认请求，前端弹出确认弹窗）
    - `done`：`{"sessionId": "...", "replyId": "..."}`
    - `error`：`{"message": "..."}`
- `POST /mes/agent/action/{actionId}/confirm` / `reject`：用户在前端确认或拒绝待执行的写操作，后端校验归属用户与 Sa-Token 权限后执行或取消，并返回结果。
- `GET /mes/agent/sessions` / `DELETE /mes/agent/sessions/{sessionId}`：会话列表与清理。

## 4. 前端约束

- 沿用 `grandy-ui`（Vue 3 + TypeScript + Element Plus + Pinia）。
- 严格遵守 `AGENTS.md` 中的 **UI 文案克制原则**：不添加装饰性副标题、欢迎语或冗余说明，用布局、标签、状态徽章和控件传达信息。
- `grandy-ui` 中新增的 MES 菜单与按钮权限需同步补齐到 `sql/init.sql` 种子数据并授予管理员角色。
