# grandy-mes

## 简介 | Introduction

grandy-mes 是一个基于 Spring Boot 3 和 Jimmer ORM 的现代化 Java 后端项目。它集成了 Sa-Token 权限认证、MinIO/阿里云 OSS 对象存储、EasyExcel 数据处理等常用功能，旨在提供一个高效、易用的开发框架。

## 技术栈 | Tech Stack

- **核心框架**: Spring Boot 4.0.3
- **ORM 框架**: Jimmer 0.10.6
- **数据库**: MySQL 8+ (Connector 9.6.0)
- **权限认证**: Sa-Token 1.45.0 (集成Redis)
- **对象存储**: MinIO 8.6.0, Aliyun OSS 3.18.5


## 模块说明 | Modules

本项目采用多模块 Maven 架构：

- **grandy-framework**: 核心框架模块，包含通用工具、配置、基础组件等。
- **grandy-web**: Web 应用模块，包含 Controller、Service、业务逻辑等。

## 快速开始 | Quick Start

### 1. 环境准备

- JDK 21+
- Maven 3.8+
- MySQL 8.0+
- Redis

### 2. 数据库初始化

请执行 `sql/init.sql` 脚本初始化数据库结构和基础数据。

### 3. 配置修改

修改 `grandy-web/src/main/resources/application.yml` (或对应环境的配置文件) 中的数据库、Redis 等连接信息。

### 4. 编译与运行

在项目根目录下执行以下命令进行编译：

```bash
mvn clean package
```

运行 `grandy-web` 模块下的启动类。

## 目录结构 | Directory Structure

```
grandy-mes
├── grandy-framework  # 核心框架
├── grandy-web        # Web 业务模块
├── sql               # SQL 脚本
├── pom.xml           # Maven 根配置
└── Readme.md         # 项目说明
```

## 许可证 | License

[MIT License](LICENSE)
