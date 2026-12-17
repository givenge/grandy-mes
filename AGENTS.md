# 项目架构与技术约定

- **技术栈**：Java 25 + Spring Boot 4.0.3 + Jimmer ORM 0.10.6 + Sa-Token 1.45.0 + MySQL 8.0+ + Redis + MQTT v5 + AgentScope-Java 2.0.5；前端为 `grandy-ui`（Vue 3 + TypeScript + Element Plus + Pinia + ECharts）。
- **模块划分**：
  - `grandy-framework`：通用框架能力（全局异常、`Result<T>`、Sa-Token、Redis、操作日志 `@Log`、对象存储、MQTT）。
  - `grandy-web`：业务应用层（`domain` Jimmer 接口实体、`service`、`controller`、`agent`、`src/main/dto/*.dto`）。
  - `grandy-generator`：从 MySQL 表元数据生成 Jimmer 代码骨架的工具（通过环境变量或本地 `application-dev.yml` 读取连接，禁止硬编码凭证）。
  - `grandy-ui`：前端管理台与 `MES AGENT` 工作台/悬浮窗。
- **编码约定**：
  - Jimmer 实体必须为 `interface`（继承 `BaseEntity`），禁止手写 MyBatis XML；复杂查询统一使用 Jimmer `JSqlClient` 类型安全 DSL 与 `Fetcher`。
  - 所有普通 REST 接口统一返回 `Result<T>`，分页使用 `PageQuery` 且 `fetchPage(pageQuery.getOffset() / pageQuery.getPageSize(), pageQuery.getPageSize())`。
  - 表命名：系统表 `sys_*`，MES 业务表 `mes_*`；Java 类采用大驼峰（如 `MesWorkOrder` / `MesWorkOrderService` / `MesWorkOrderController`）。
- **工程文档入口**：[docs/README.md](docs/README.md)（架构、跨端契约、开发计划、验证记录与 `.agents/notes/` 决策笔记）。

# 后端开发流程规范

新增后端业务模块或 CRUD 功能时，严格遵循以下顺序，禁止跳过建表与代码生成直接手写全套样板代码：

1. **先设计并建表**
   - 在 MySQL 数据库中完成建表，字段使用 `snake_case` 命名，补齐表注释与字段注释，并同步更新 `sql/init.sql`。
   - `create_by`、`create_time`、`update_by`、`update_time`、`remark` 为 `BaseEntity` 通用字段，按项目约定保留。
2. **使用 `Generator` 生成基础代码**
   - 打开 `grandy-generator/src/main/java/com/grandy/framework/generator/Generator.java`。
   - 确认数据库连接配置，修改 `tableName` 与 `tablePrefix` 后运行 `main` 方法。
   - 由生成器自动创建 `grandy-web` 下的基础 `Domain`、`DTO (.dto)`、`Service`、`Controller` 代码（已存在的文件会自动跳过）。
3. **基于生成代码进行业务开发**
   - 在生成代码的基础上补充 Jimmer 实体关联关系（`@ManyToOne` / `@OneToMany` / `@ManyToMany`）、DTO 字段裁剪与校验、权限控制及具体业务逻辑。
4. **按 Jimmer 规范在 `src/main/dto/*.dto` 中定义入参与出参**
   - 所有接口接收参数（`input`、`specification`）与返回视图（`View`）均须按照 Jimmer DTO 规范编写在对应模块的 `src/main/dto/` 目录下的 `.dto` 文件中，交由 Jimmer APT 自动生成对应 Java 类，禁止在 `src/main/java` 下手写同类 DTO。
   
# Astryx UI 组件库使用规范

## 框架兼容性

- Astryx 官方组件基于 React 19+。当前 `grandy-ui` 使用 Vue 3，不能在 Vue SFC 中直接导入 Astryx React 组件。
- 需要在当前前端使用 Astryx 时，先将前端迁移到 React 19+，并一并处理路由、状态管理、构建配置和页面；不要通过添加依赖或临时封装来伪装 Vue 兼容。
- Astryx 基于 StyleX 构建；组件使用预构建样式，项目自定义样式可通过 `className`、CSS Modules 或普通 CSS 编写。

## React 项目中的使用方式

- 以 [Astryx 官方仓库](https://github.com/meta/astryx)、[组件文档](https://astryx.atmeta.com) 和项目当前安装版本为准；不要凭记忆猜测组件属性、变体或组合方式。
- 开始页面工作前，使用官方 CLI 查询可用组件、组件 API 和页面模板：

  ```sh
  npx @astryxdesign/cli component --list
  npx @astryxdesign/cli component Button
  npx @astryxdesign/cli build "要实现的页面或交互"
  npx @astryxdesign/cli template --list
  ```

- 新接入 Astryx 时，安装 `@astryxdesign/core`、所选主题、`@stylexjs/stylex` 和对应版本的 `@astryxdesign/cli`，然后运行一次 `npx @astryxdesign/cli init`，按生成的项目指引完成配置。React 和 React DOM 必须满足 Astryx 的 peer dependency 要求。
- 使用 `@astryxdesign/cli` 这个完整包名；不要在依赖未安装时调用可能指向其他 npm 包的非限定 `astryx` 命令。
- 按官方指引加载字体、reset、Astryx 组件样式和主题样式，并在应用根部使用官方 `Theme` provider。主题 CSS 的导入顺序和组件 API 以当前安装版本的文档为准。
- 页面优先从 Astryx 模板和组件组合；使用主题 token 和公开样式接口定制。只有公开 API 无法满足明确需求时才扩展或 swizzle 组件。
- 保持 UI 文案克制，沿用本文档下方的「UI 文案克制原则」。

# UI 文案克制原则（Minimal UI Copy）

设计和实现所有前端页面时，严格遵循以下规则。

## 1. 默认不添加解释性文案

- 不要为了让页面显得完整而添加描述性文字。
- 不要在页面标题下方自动添加副标题、介绍或说明。
- 不要在表单、按钮、卡片、菜单和设置项旁边添加不必要的解释。
- 不要重复解释用户通过页面标题、字段名称、按钮文字或图标已经能够理解的信息。
- 不要为了填补页面留白而增加文字内容。
- 如果没有明确的文案需求，默认不生成辅助说明。

## 2. 禁止 AI 式填充文案

避免以下类型的内容：

- “欢迎使用 XXX 平台”
- “在这里，您可以……”
- “使用管理员分配的账户登录”
- “轻松管理您的设备”
- “通过以下操作完成配置”
- “请根据实际需求进行选择”
- “为您提供便捷、高效的管理体验”

以上只是示例，不是固定禁用词。任何没有实际信息价值的类似表达都应删除。

## 3. 每一段文案必须有存在的理由

添加任何可见文字之前，先判断：

- 是否提供了用户无法从现有界面直接理解的信息？
- 是否解释了重要限制、操作后果或安全风险？
- 是否能够帮助用户避免错误操作？
- 是否是完成当前操作所必需的信息？

如果以上均不成立，删除这段文案。

## 4. 保留真正有价值的信息

不要为了极简而牺牲可用性。

以下内容应当保留：

- 必要的字段标签和输入格式要求。
- 用户容易忽略的重要限制。
- 权限不足、操作失败等必要反馈。
- 删除、支付等具有重要后果的确认信息。
- 用户无法通过界面结构直接理解的必要提示。

## 5. 视觉设计优先于文字解释

- 使用布局、间距、分组、图标和控件状态传达信息。
- 使用清晰的字段标签代替冗长的字段说明。
- 使用具体的操作名称代替功能介绍。
- 使用 Tooltip 或按需展开的帮助信息承载非必要说明。
- 不要通过增加文字来弥补糟糕的布局设计。

## 6. 实施前端任务时的检查

完成页面后，主动检查所有可见文案：

- 删除没有实际信息价值的副标题。
- 删除重复的解释性文字。
- 删除为了填充空间而生成的描述。
- 检查是否存在未经需求确认而擅自添加的产品规则或业务说明。

最终目标：让界面通过结构、控件和交互表达功能，而不是依靠大量文字解释界面。

**核心原则：没有必要说的话，就不要出现在 UI 中。**
