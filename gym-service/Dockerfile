# syntax=docker/dockerfile:1
# 构建上下文是 gym-service/ 目录（多模块 Maven 父工程），由项目根目录的 docker-compose.yml 调用

# ---------- 第一阶段：Maven + JDK 25 编译打包 ----------
FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /build

# 先只拷 pom.xml：依赖没变时这一层直接走缓存，不用重新下载依赖
COPY pom.xml .
COPY gym-common/pom.xml gym-common/
COPY gym-pojo/pom.xml gym-pojo/
COPY gym-server/pom.xml gym-server/
# --mount=type=cache 把 ~/.m2 挂成构建缓存，第二次构建开始不用再下依赖
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -q -pl gym-server -am dependency:go-offline

# 再拷源码编译，只打包 gym-server 及它依赖的两个模块，跳过测试
COPY gym-common gym-common
COPY gym-pojo gym-pojo
COPY gym-server gym-server
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -q -pl gym-server -am package -DskipTests

# ---------- 第二阶段：只带 JRE 25 的运行镜像 ----------
FROM eclipse-temurin:25-jre
WORKDIR /app
ENV TZ=Asia/Shanghai \
    # JVM 自动读取这个变量；MaxRAMPercentage 让堆按容器内存上限自动分配
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -Duser.timezone=Asia/Shanghai"
COPY --from=build /build/gym-server/target/gym-server-*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
