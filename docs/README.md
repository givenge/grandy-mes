# grandy-mes 文档入口

本目录按 `/project-maintenance` 规范维护 `grandy-mes` 的现行架构、跨端契约、开发计划与验证记录。

## 导航

- [系统架构](architecture.md) — 模块分工、通用 MES 领域模型、AgentScope-Java 接入架构与运行边界
- [跨端契约](contract.md) — 后端 REST/SSE 接口约定、权限边界、Jimmer DTO 规范与前端交互约束
- [开发计划](development-plan.md) — 分阶段任务清单、依赖关系、当前接续点与阻塞项
- [验证记录](validation.md) — 按日期记录的实际验证命令、结果与未验证范围
- [生产部署与安全清单](deployment.md) — Docker/Nginx/Flyway 生产部署指南与标准工厂演示账号

## 相关规范与决策

- 仓库开发规范：[AGENTS.md](../AGENTS.md)
- 工程决策笔记：`.agents/notes/`（按状态 `proposed` / `implemented` / `rejected` / `archived` 分类检索）
