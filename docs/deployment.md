# 生产部署与安全清单

## 1. Docker Compose 一键部署

1. 复制生产配置文件并根据实际环境修改：
   ```bash
   cp grandy-web/src/main/resources/application-prod.yml.example grandy-web/src/main/resources/application-prod.yml
   ```
2. 准备环境变量（禁止提交至 Git）：
   - `DB_ROOT_PASSWORD` / `DB_PASSWORD` / `REDIS_PASSWORD`
   - `MINIO_ACCESS_KEY` / `MINIO_SECRET_KEY`
   - `MES_AGENT_BASE_URL` / `MES_AGENT_API_KEY` / `MES_AGENT_MODEL`
   - `COOKIE_SECURE=true`（HTTPS 域名下开启）
3. 启动全套服务（MySQL 8 + Redis 7 + MinIO + EMQX MQTT + Backend + Frontend Nginx）：
   ```bash
   docker compose -f docker-compose.prod.yml up -d --build
   ```

## 2. 数据库演进（Flyway）

- 首次建库由 `sql/init.sql` 完成全量结构初始化（或增量执行 `sql/mes_v2_5_prod_hardening.sql` 初始化工厂标准岗位角色与测试账号）。
- 生产环境 `application-prod.yml` 默认开启 `spring.flyway.enabled=true`（`baseline-on-migrate=true`），后续结构变更直接以 `V3__*.sql` 放入 `grandy-web/src/main/resources/db/migration/` 即可随启动自动演进。

## 3. 生产安全核查项

- [ ] 首次登录立即修改 `admin` 及所有默认岗位账号密码（`PUT /user/password`）。
- [ ] HTTPS 反向代理后启用 `COOKIE_SECURE=true`（`httpOnly=true`、`sameSite=Lax` 已默认开启）。
- [ ] 核对 Nginx 已针对 `/api/mes/agent/chat/stream` 关闭缓冲（`proxy_buffering off`、`proxy_read_timeout 300s`，见 `docker/nginx.conf`）。
- [ ] 生产环境关闭 `jimmer.show-sql` 与 `druid.stat-view-servlet`（已在 `application-prod.yml.example` 默认关闭）。
- [ ] 已为登录（20次/分/IP）、Agent 对话（30次/分/人）、Excel 导入（10次/分/人）、附件上传（30次/分/人）启用 `@RateLimit` 接口限流。

## 4. 标准工厂演示角色与账号（测试密码均为 `Mes@2026`）

| 账号 | 姓名 | 角色 | 车间数据范围 | 核心职责 |
| --- | --- | --- | --- | --- |
| `admin` | 管理员 | `admin` | 全厂 | 全局管理、全厂巡检、用户与角色授权 |
| `pmc01` | 李华(计划员) | `pmc` | 全厂 | 主数据、工单下达、齐套检查、自动排产、流转卡/ZPL |
| `wms01` | 王芳(仓管员) | `warehouse` | 全厂 | 线边库领料/退料/入库、库存流水 |
| `op01` | 陈涛(操作员) | `operator` | 总装集成车间 (`WS-02`) | 工位终端扫码报工、Poka-Yoke 防错、电子 SOP、安灯呼叫 |
| `qc01` | 赵静(质检员) | `qc` | 全厂 | 检验方案公差录入、质检判定、发起返工与 CAPA 闭环、正反向追溯 |
| `eq01` | 张伟(设备员) | `maintenance` | 全厂 | 设备点检报修、设备 OEE 看板与 MQTT 遥测、生产异常处理 |
