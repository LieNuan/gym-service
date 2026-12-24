# syntax=docker/dockerfile:1
# 构建上下文是 gym-admin/ 目录，由项目根目录的 docker-compose.yml 调用

# ---------- 第一阶段：Node 编译 Vue3 管理端 ----------
FROM node:22-alpine AS build
WORKDIR /app
# 先装依赖再拷源码：package-lock.json 没变时直接走缓存
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
RUN npm run build

# ---------- 第二阶段：Nginx 托管静态文件，并把 /api 反向代理到后端 ----------
FROM nginx:stable-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80
