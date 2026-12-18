# grandy-mes

`grandy-mes` 是一套面向制造执行场景的 MES 平台，包含系统管理、基础主数据、生产执行、质量与追溯、设备运维、线边库存，以及基于 AgentScope-Java 的 `MES AGENT`。

- 后端：Java 25 + Spring Boot 4.0.3 + Jimmer 0.10.6 + Sa-Token 1.45.0
- 前端：Vue 3 + TypeScript + Element Plus + Pinia + ECharts
- 数据与集成：MySQL 8 + Redis + MQTT v5 + MinIO / 阿里云 OSS + OpenAI 兼容模型
- 当前进度：v1 通用 MES 与 AgentScope-Java 闭环、v2 P0 ~ P2 功能均已落地，详见 [开发计划](docs/development-plan.md)

## 功能特性

| 模块 | 能力 |
| --- | --- |
| 系统管理 | 登录认证、用户/角色/菜单/按钮权限、车间数据范围、消息通知、操作日志、在线用户、对象存储 |
| 基础主数据 | 物料与 BOM、车间与工位、标准工序与电子 SOP、工艺路线与工序步骤 |
| 生产执行 | 工单状态机、工序报工与工单回写、Poka-Yoke 防错、自动排产与工位甘特派工 |
| 质量与追溯 | 质检记录、缺陷代码与柏拉图、检验方案模板与公差判定、返工/CAPA 闭环、条码/批次正反向追溯 |
| 异常与设备 | 生产异常/Andon、设备台账、点检报修、OEE 看板、MQTT v5 遥测采集与停机原因分析 |
| 库存与物料 | 线边库存、领料/退料/入库/盘点流水、工单 BOM 齐套检查、Excel 导入导出、流转卡/Code128/ZPL 标签 |
| 工位终端 | 扫码锁定工单/SN、触控报工、安灯呼叫、实时电子 SOP |
| MES AGENT | OpenAI 兼容模型、Redis 会话持久化、SSE 流式输出、只读分析工具、受控写操作、定时巡检简报与悬浮窗 |

## MES AGENT 权限与确认机制

`MES AGENT` 的写操作采用“先校验权限，再人工确认，确认时二次校验后执行”的两段式流程：

1. 对话与只读查询需要 `mes:agent:chat`；写操作还需要 `mes:agent:action` 及对应业务权限。
2. 当 Agent 调用写工具时，后端先校验当前登录用户与权限，校验通过后只在 Redis 创建待确认动作（默认 10 分钟过期），不直接写入业务表。
3. 后端通过 SSE `action_confirm` 事件通知前端弹出确认弹窗，展示操作标题与参数。
4. 用户确认后调用 `POST /mes/agent/action/{actionId}/confirm`，后端再次校验动作归属与权限后执行真实业务操作并记录操作日志；拒绝则调用 `/mes/agent/action/{actionId}/reject` 取消动作。

受控写操作包括创建生产工单草稿、提交工序报工、登记生产异常并推送告警、发起线边领料。用户与会话上下文通过 AgentScope `RuntimeContext` 注入，会话按用户和 `sessionId` 隔离。未配置模型或 API Key 时，Agent 不影响常规 MES 功能启动。

完整的 REST/SSE 事件与权限标识约定见 [跨端契约](docs/contract.md)。

## 技术栈

- **后端**：Java 25、Spring Boot 4.0.3、Jimmer ORM 0.10.6、Sa-Token 1.45.0、Druid 1.2.28、MySQL Connector/J 9.6.0、Flyway、EasyExcel 4.0.3、Eclipse Paho MQTT v5 1.2.5、MinIO 8.6.0、阿里云 OSS 3.18.5
- **Agent**：AgentScope-Java 2.0.5（`agentscope-core`、OpenAI 模型扩展、Redis 状态存储扩展）
- **前端**：Vue 3、TypeScript、Vite 5、Element Plus、Pinia、Vue Router、ECharts、Axios
- **基础设施**：MySQL 8.0+、Redis 7、Nginx、Docker Compose、EMQX 5.8

## 项目结构

```text
grandy-mes/
├── grandy-framework/       # 通用框架：全局异常、Result、Sa-Token、Redis、@Log、限流、对象存储、MQTT
├── grandy-web/             # 业务应用：系统管理、MES 业务、Agent、REST/SSE 接口
│   └── src/main/dto/       # Jimmer DTO 定义（input / specification / View）
├── grandy-generator/       # 独立 Maven 代码生成器：按 MySQL 元数据生成 Jimmer 代码骨架
├── grandy-ui/              # Vue 3 管理台、MES 页面、工位终端与 MES AGENT 工作台/悬浮窗
├── sql/                    # 全量初始化、生产加固、演示数据与历史增量脚本
├── docker/                 # 前后端 Dockerfile 与 Nginx 配置
├── docs/                   # 架构、跨端契约、开发计划、验证记录与部署文档
├── docker-compose.prod.yml # 生产环境一键编排
├── AGENTS.md               # 项目开发规范
└── Readme.md
```

## 快速开始

### 1. 环境要求

- JDK 25
- Maven 3.9+
- Node.js 22+ 与 npm
- MySQL 8.0+
- Redis（Docker Compose 使用 Redis 7）

可选依赖：MinIO 或阿里云 OSS、EMQX/MQTT Broker、OpenAI 兼容模型服务。

### 2. 初始化数据库

```bash
mysql -u root -p -e "CREATE DATABASE IF NOT EXISTS grandy_mes CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"

mysql -u root -p grandy_mes < sql/init.sql
mysql -u root -p grandy_mes < sql/mes_v2_5_prod_hardening.sql

# 可选：导入幂等演示数据
mysql -u root -p grandy_mes < sql/mes_demo_data.sql
```

`sql/init.sql` 包含全量表结构与菜单种子；`sql/mes_v2_5_prod_hardening.sql` 补齐车间数据权限字段、MES 按钮权限和标准工厂角色/账号。其余历史增量脚本仅用于已有数据库升级，按版本依次执行。标准工厂演示账号与生产安全检查见 [生产部署与安全清单](docs/deployment.md)。

### 3. 启动后端

复制开发配置并填写数据库、Redis、MinIO、模型等连接信息（`application-dev.yml` 已被 `.gitignore` 忽略，禁止提交真实凭证）：

```bash
cp grandy-web/src/main/resources/application-dev.yml.example \
   grandy-web/src/main/resources/application-dev.yml
```

在 IDE 中运行 `com.grandy.GrandyWebApplication`，或使用 Maven 打包后启动：

```bash
mvn -pl grandy-web -am package -DskipTests
java -jar grandy-web/target/grandy-web.jar --spring.profiles.active=dev
```

后端默认监听 `http://localhost:8080`，健康检查地址为 `http://localhost:8080/actuator/health`。

### 4. 启动前端

```bash
cd grandy-ui
cp .env.development.example .env.development
npm ci
npm run dev
```

访问 `http://localhost:5173`。开发环境中 `/api` 默认代理到 `http://localhost:8080`，可通过 `VITE_PROXY_TARGET` 覆盖代理目标。

## 配置说明

开发环境配置示例：

- 后端：`grandy-web/src/main/resources/application-dev.yml.example`
- 生产环境：`grandy-web/src/main/resources/application-prod.yml.example`
- 前端：`grandy-ui/.env.development.example`

生产环境常用环境变量：

| 配置组 | 变量 |
| --- | --- |
| 数据库 | `DB_HOST`、`DB_PORT`、`DB_NAME`、`DB_USER`、`DB_PASSWORD` |
| Redis | `REDIS_HOST`、`REDIS_PORT`、`REDIS_DB`、`REDIS_PASSWORD` |
| 对象存储 | `MINIO_URL`、`MINIO_ACCESS_KEY`、`MINIO_SECRET_KEY`、`MINIO_BUCKET` |
| MES AGENT | `MES_AGENT_ENABLED`、`MES_AGENT_BASE_URL`、`MES_AGENT_API_KEY`、`MES_AGENT_MODEL`、`MES_AGENT_MAX_ITERS` |
| 智能巡检 | `MES_INSPECTION_ENABLED`、`MES_INSPECTION_CRON` |
| MQTT | `MES_MQTT_ENABLED`、`MES_MQTT_BROKER_URL`、`MES_MQTT_CLIENT_ID`、`MES_MQTT_TOPIC`、`MES_MQTT_USERNAME`、`MES_MQTT_PASSWORD` |
| 安全与迁移 | `COOKIE_SECURE`、`FLYWAY_ENABLED` |

后端端口和默认值见 `grandy-web/src/main/resources/application.yml`；生产配置覆盖项见 `application-prod.yml.example`。HTTPS 域名下应将 `COOKIE_SECURE=true`。

## 测试与构建

```bash
# 后端单测（跳过需要 MySQL/Redis 的 Spring 上下文测试）
mvn -pl grandy-web -am -Dtest='!GrandyWebApplicationTests' \
    -Dsurefire.failIfNoSpecifiedTests=false test

# 后端打包
mvn -pl grandy-web -am package -DskipTests

# 前端类型检查与生产构建
cd grandy-ui && npm run build
```

运行完整 Spring 上下文测试前，需要先准备可用的 MySQL 与 Redis。历史验证记录见 [验证记录](docs/validation.md)。

## 生产部署

`docker-compose.prod.yml` 包含 MySQL、Redis、MinIO、EMQX、后端和前端 Nginx：

```bash
cp grandy-web/src/main/resources/application-prod.yml.example \
   grandy-web/src/main/resources/application-prod.yml

docker compose -f docker-compose.prod.yml up -d --build
```

启动前通过环境变量提供至少以下凭证，禁止提交到 Git：

- `DB_ROOT_PASSWORD`、`DB_PASSWORD`
- `REDIS_PASSWORD`
- `MINIO_ACCESS_KEY`、`MINIO_SECRET_KEY`
- `MES_AGENT_BASE_URL`、`MES_AGENT_API_KEY`、`MES_AGENT_MODEL`（需要 Agent 时）
- HTTPS 反向代理下设置 `COOKIE_SECURE=true`

部署注意事项：

- 首次建库由 `sql/init.sql` 初始化；`docker-compose.prod.yml` 会自动挂载该脚本。工厂标准岗位账号、车间权限和按钮权限需按需执行 `sql/mes_v2_5_prod_hardening.sql`，演示数据可执行 `sql/mes_demo_data.sql`。
- `docker/nginx.conf` 已为 Vue Router 配置 `try_files $uri $uri/ /index.html;`，子页面刷新不会 404。若使用外部 Nginx/网关，请保留该 SPA 回退规则及 `/api/` 反向代理。
- `MES AGENT` 的 SSE 接口 `/api/mes/agent/chat/stream` 需要关闭代理缓冲（`proxy_buffering off`）并延长读取超时；仓库的 Nginx 配置已包含该处理。
- 生产环境详细检查项见 [生产部署与安全清单](docs/deployment.md)。

## 开发约定

项目工程规范详见 [AGENTS.md](AGENTS.md)，核心约定包括：

- 新增后端业务模块先设计并建表，同步更新 `sql/init.sql`，再通过 `grandy-generator` 的 `Generator` 生成 Domain、DTO、Service、Controller 骨架，最后补充业务逻辑。
- `Generator` 的数据库连接通过 `GENERATOR_DB_URL` / `GENERATOR_DB_USERNAME` / `GENERATOR_DB_PASSWORD` 或本地 `application-dev.yml` 提供，禁止硬编码凭证。
- Jimmer 实体必须为继承 `BaseEntity` 的 `interface`；复杂查询使用 `JSqlClient` 类型安全 DSL 与 `Fetcher`，不手写 MyBatis XML。
- 普通 REST 接口统一返回 `Result<T>`；分页使用 `PageQuery`，`fetchPage` 首参传 `pageQuery.getOffset() / pageQuery.getPageSize()`，不要直接传 `offset`。
- 接口入参和响应视图定义在 `grandy-web/src/main/dto/*.dto`，由 Jimmer APT 生成，不在 `src/main/java` 下重复手写同类 DTO。
- 前端界面遵循 `AGENTS.md` 中的 UI 文案克制原则，菜单与按钮权限同步维护到数据库种子。

## 文档导航

| 文档 | 内容 |
| --- | --- |
| [docs/README.md](docs/README.md) | 文档总入口 |
| [docs/architecture.md](docs/architecture.md) | 系统分层、MES 领域模型与 AgentScope-Java 架构 |
| [docs/contract.md](docs/contract.md) | REST/SSE 契约、权限标识、DTO 与前端交互约定 |
| [docs/development-plan.md](docs/development-plan.md) | v1 / v2 开发计划与当前完成状态 |
| [docs/validation.md](docs/validation.md) | 构建、单元测试与端到端验证记录 |
| [docs/deployment.md](docs/deployment.md) | Docker/Nginx/Flyway 生产部署、安全清单与演示账号 |
| [AGENTS.md](AGENTS.md) | 后端开发流程、Jimmer 规范与前端设计约定 |

## LinuxDo
https://linux.do/u/grandy/summary
