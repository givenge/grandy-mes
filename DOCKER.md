# Docker 部署说明

## 镜像信息
- 镜像地址: `arm.grandy.fun:8082/grandy-mes:latest`
- 镜像大小: 543 MB
- 基础镜像: eclipse-temurin:25-jre-noble

## JVM 参数（已优化为演示环境）
```
-Xms64m           # 初始堆内存 64MB
-Xmx128m          # 最大堆内存 128MB
-XX:MetaspaceSize=64m
-XX:MaxMetaspaceSize=128m
-XX:+UseCompactObjectHeaders
-XX:+UseStringDeduplication
```

**内存占用预估**: 约 200-250MB（包含JVM本身）

## 配置说明

镜像使用 `application-docker.yml` 配置文件，支持通过环境变量覆盖以下配置：

### MySQL 数据库
```bash
MYSQL_URL=jdbc:mysql://host:3306/database
MYSQL_USERNAME=root
MYSQL_PASSWORD=password
```

### Redis
```bash
REDIS_HOST=192.168.1.100
REDIS_PORT=6379
REDIS_DATABASE=0
REDIS_PASSWORD=password
```

### MinIO
```bash
MINIO_URL=http://minio.example.com:9000
MINIO_ACCESS_KEY=access-key
MINIO_SECRET_KEY=secret-key
MINIO_BUCKET=bucket-name
```

### MQTT
```bash
MQTT_HOST=tcp://mqtt.example.com:1883
MQTT_USERNAME=user
MQTT_PASSWORD=password
MQTT_CLIENT_ID=client-id
```

### Druid 监控
```bash
DRUID_USERNAME=admin
DRUID_PASSWORD=admin123
```

### 微信配置
```bash
WX_APPID=wxappid
WX_SECRET=wxsecret
```

## 运行示例

### 基础运行
```bash
docker run -d \
  --name grandy-mes \
  -p 9301:9301 \
  arm.grandy.fun:8082/grandy-mes:latest
```

### 自定义配置运行
```bash
docker run -d \
  --name grandy-mes \
  -p 9301:9301 \
  -e MYSQL_URL="jdbc:mysql://your-mysql:3306/your-db" \
  -e MYSQL_USERNAME="your-user" \
  -e MYSQL_PASSWORD="your-password" \
  -e REDIS_HOST="your-redis" \
  -e REDIS_PORT="6379" \
  -e MINIO_URL="http://your-minio:9000" \
  -e MINIO_ACCESS_KEY="your-key" \
  -e MINIO_SECRET_KEY="your-secret" \
  arm.grandy.fun:8082/grandy-mes:latest
```

### 使用 Docker Compose
```yaml
version: '3.8'
services:
  grandy-mes:
    image: arm.grandy.fun:8082/grandy-mes:latest
    container_name: grandy-mes
    ports:
      - "9301:9301"
    environment:
      - MYSQL_URL=jdbc:mysql://mysql:3306/water-manager
      - MYSQL_USERNAME=root
      - MYSQL_PASSWORD=password
      - REDIS_HOST=redis
      - REDIS_PORT=6379
      - MINIO_URL=http://minio:9000
      - MINIO_ACCESS_KEY=minioadmin
      - MINIO_SECRET_KEY=minioadmin
    depends_on:
      - mysql
      - redis
    restart: unless-stopped
    healthcheck:
      test: ["CMD", "curl", "-f", "http://localhost:9301/actuator/health"]
      interval: 1m
      timeout: 10s
      retries: 3

  mysql:
    image: mysql:8.0
    environment:
      MYSQL_ROOT_PASSWORD: password
      MYSQL_DATABASE: water-manager
    volumes:
      - mysql-data:/var/lib/mysql

  redis:
    image: redis:7-alpine
    volumes:
      - redis-data:/data

volumes:
  mysql-data:
  redis-data:
```

## 健康检查

应用暴露了健康检查端点：
```bash
curl http://localhost:9301/actuator/health
```

## 日志查看

```bash
# 查看容器日志
docker logs grandy-mes

# 查看 GC 日志
docker exec grandy-mes cat /app/logs/gc.log
```

## 推送镜像问题解决

如果推送遇到 TLS 错误，需要在 Docker daemon 配置中添加 insecure registry：

### macOS (Docker Desktop)
1. 打开 Docker Desktop 设置
2. Docker Engine 配置中添加：
```json
{
  "insecure-registries": ["arm.grandy.fun:8082"]
}
```
3. 重启 Docker

### Linux
编辑 `/etc/docker/daemon.json`:
```json
{
  "insecure-registries": ["arm.grandy.fun:8082"]
}
```
然后重启 Docker：
```bash
sudo systemctl restart docker
```

配置完成后重新推送：
```bash
docker push arm.grandy.fun:8082/grandy-mes:latest
```
