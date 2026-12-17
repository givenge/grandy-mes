# 基础镜像
FROM --platform=linux/arm64 eclipse-temurin:25-jre-noble

# 设置环境变量
ENV LANG=C.UTF-8 \
TZ=Asia/Shanghai \
APP_HOME=/app \
APP_NAME=grandy-mes.jar

# 安装必要的工具和设置时区
RUN apt-get update && \
apt-get install -y --no-install-recommends tzdata curl && \
ln -snf /usr/share/zoneinfo/$TZ /etc/localtime && \
echo $TZ > /etc/timezone && \
apt-get clean && \
rm -rf /var/lib/apt/lists/*

# 创建应用目录和日志目录
WORKDIR $APP_HOME
RUN mkdir -p logs

# 使用 mvn -Pdocker -Dmaven.test.skip=true package 生成不含开发配置的 JAR 文件。
ARG APP_JAR=grandy-web/target/grandy-web.jar
COPY ${APP_JAR} $APP_HOME/$APP_NAME

# 创建非 root 用户运行应用
RUN groupadd -r appuser && useradd -r -g appuser appuser && \
chown -R appuser:appuser $APP_HOME

# 切换到非 root 用户
USER appuser

# JVM 参数配置 (Java 25) - 演示环境优化
ENV JAVA_OPTS="-Dname=$APP_NAME \
-Dfile.encoding=UTF-8 \
-Duser.timezone=Asia/Shanghai \
-Xms64m \
-Xmx128m \
-XX:MetaspaceSize=64m \
-XX:MaxMetaspaceSize=128m \
-XX:+UseCompactObjectHeaders \
-XX:+UseStringDeduplication \
-Xlog:gc*:file=$APP_HOME/logs/gc.log:time,tid,tags" \
# Spring 环境
SPRING_PROFILES_ACTIVE=docker

# 暴露端口
EXPOSE 8080

# 健康检查
HEALTHCHECK --interval=1m --timeout=10s CMD curl -f http://127.0.0.1:8080/actuator/health || exit 1

# 启动应用
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar $APP_NAME"]
