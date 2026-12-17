# Grandy UI

基于 Vue 3 + TypeScript + Element Plus + Vite 的管理系统前端项目。

## 功能特性

- 🎯 **用户管理** - 用户登录、CRUD、导出、在线用户管理
- 🔐 **角色管理** - 角色CRUD、菜单权限分配
- 📂 **菜单管理** - 树形菜单管理
- 📨 **消息通知** - 消息列表、已读/未读状态管理
- 📋 **操作日志** - 系统操作日志查看

## 技术栈

- Vue 3.4+
- TypeScript
- Element Plus 2.5+
- Vue Router 4
- Pinia
- Axios
- Vite 5

## 开发指南

### 安装依赖

```bash
npm install
```

### 启动开发服务器

```bash
npm run dev
```

### 构建生产版本

```bash
npm run build
```

### 预览生产构建

```bash
npm run preview
```

## 项目结构

```
src/
├── api/              # API接口层
├── views/            # 页面视图
│   ├── login/        # 登录页
│   ├── layout/       # 布局组件
│   ├── dashboard/    # 首页
│   ├── user/         # 用户管理
│   ├── role/         # 角色管理
│   ├── menu/         # 菜单管理
│   ├── message/      # 消息通知
│   └── operLog/      # 操作日志
├── router/           # 路由配置
├── store/            # 状态管理
├── utils/            # 工具函数
├── types/            # TypeScript类型定义
└── App.vue           # 根组件
```

## 环境配置

开发环境配置文件 `.env.development`:

```
VITE_APP_TITLE=Grandy管理系统
VITE_APP_BASE_API=/api
```

后端 API 代理配置在 `vite.config.ts` 中，默认代理到 `http://localhost:8080`。

## 默认登录

请使用后端配置的用户账号进行登录。

## 注意事项

- 确保后端服务已启动并可访问
- 开发环境下前端端口为 5173，后端为 8080
- 如需修改后端地址，请编辑 `vite.config.ts` 中的 proxy 配置
