# AgentScope-Java 2.0.5 接入通用 MES 的架构选型

- **Status**: implemented
- **Scope**: `pom.xml`, `grandy-web/pom.xml`, `grandy-web` (`com.grandy.web.agent.*`), `grandy-ui/src/views/mes/agent/index.vue`

## Problem

需要在 `grandy-mes`（Spring Boot 4.0.3 + Java 25 + Jimmer 0.10.6 + Sa-Token + Redis）中引入通用 MES 智能体能力，支持：
1. 对接 OpenAI 兼容模型（DeepSeek / 通义千问 / OpenAI / Ollama 等可配置切换）；
2. 多轮对话隔离与持久化；
3. 生产数据查询分析 + 受控写操作（受 Sa-Token 权限和人工确认约束）。

## Decision

1. **核心依赖选型**：采用 AgentScope Java `2.0.5` 的 `agentscope-core` + `agentscope-extensions-model-openai` + `agentscope-extensions-redis`，而非完整的 `agentscope-harness`。
   - 理由：本项目自身已是 Spring Boot 业务系统，不需要本地文件系统 Workspace/Sandbox/Shell 执行；`ReActAgent` + `Toolkit` + `RedisAgentStateStore` 更轻量、安全且无 Spring Boot 4 自动装配版本冲突风险。
2. **模型层**：使用 `OpenAIChatModel.builder()` 手动注入配置（`baseUrl`、`apiKey`、`modelName`），避免直接依赖可能绑定 Spring Boot 3 的 `agentscope-openai-spring-boot-starter`。
   - 实现入口：`grandy-web/src/main/java/com/grandy/web/agent/MesAgentService.java`、`MesAgentProperties.java`
3. **写操作安全边界**：只读工具标记 `readOnly = true` 直接执行；写操作工具不直接落库，而是通过 `MesAgentActionService` 先校验登录用户与业务权限，通过后才生成待确认动作（持久化到 Redis，绑定 `userId`、`sessionId`、所需权限标识与参数快照），再经 SSE `action_confirm` 事件推给前端弹出确认弹窗，用户确认后经 `/mes/agent/action/{actionId}/confirm` 二次校验 Sa-Token 权限并调用对应 MES Service 落库。请求上下文通过 AgentScope `RuntimeContext` 按类型注入工具方法，避免异步调度线程中 `ThreadLocal` 丢失。
   - 规范入口：`docs/contract.md`；验证记录：`docs/validation.md`

## Alternatives considered

1. **使用 `agentscope-harness`**：自带 Workspace/Memory/Skill/Sandbox，但面向长程编码/文件任务，引入额外本地文件状态与复杂度，不适合纯业务型 MES 后台。
2. **使用 `agentscope-openai-spring-boot-starter`**：本项目使用 Spring Boot 4.0.3（Jakarta/Spring Framework 7），starter 自动装配可能存在版本兼容问题；直接使用 `agentscope-core` + `OpenAIChatModel` 由项目自行注册 Bean 更可控。
3. **仅靠 Prompt 约束写操作**：不可靠，模型可能绕过口头确认直接调用写工具；必须由后端代码层强制拦截并做两段式确认。

## Consequences

- **收益**：依赖精简、与 Spring Boot 4 / Java 25 兼容；多用户会话通过 Redis 隔离；所有写操作具备明确的权限校验、人工确认与审计轨迹。
- **代价**：需自行维护确认动作的 Redis 暂存与前端确认弹窗交互；暂不启用 AgentScope Harness 的文件系统 Skill/Subagent。
- **重评条件**：若后续需要多 Agent 编排（如独立排产规划 Agent + 质检诊断 Agent 协作）或长程后台巡检任务，可再评估升级引入 `agentscope-harness` 或 AgentScope Durable。
