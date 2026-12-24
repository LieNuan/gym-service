# 24hFitness 健身房管理系统

基于 Spring Boot 3 + Vue 3 + 微信小程序的健身房管理系统，包含管理后台、小程序端和后端服务三个模块，覆盖会员开卡/续费、教练管理、课程与排期、课程预约、签到核销等完整业务链路。

## 项目结构

```
24hFitness
├── gym-service/          # 后端（Spring Boot 多模块）
│   ├── gym-common/       # 公共模块：枚举、异常、统一响应 Result、Redis key 常量
│   ├── gym-pojo/         # 数据模型：实体、DTO、VO
│   ├── gym-server/       # 业务模块：controller / service / mapper
│   └── db/               # 建表 SQL 与排期种子数据
├── gym-admin/            # 管理后台（Vue3 + Vite + TypeScript + Element Plus + Pinia）
└── gym-app/              # 微信小程序（原生小程序 + TypeScript + Less）
```

## 技术栈

| 模块 | 技术 |
|---|---|
| 后端 | JDK 25、Spring Boot 3.5、MyBatis-Plus 3.5、MySQL、Redis、RabbitMQ、Spring AI（DeepSeek）、JWT、Knife4j |
| 管理后台 | Vue 3、Vite 6、TypeScript、Element Plus、Pinia、Vue Router、Axios |
| 小程序 | 微信小程序原生框架、TypeScript、Less |
| 构建 | Maven 3.9.x（避免使用 3.10.x） |

## 架构说明

```
┌──────────────────┐        ┌──────────────────┐
│  管理后台 gym-admin │        │  小程序 gym-app   │
│  (Vue3, :5173)    │        │  (微信开发者工具)  │
└────────┬─────────┘        └────────┬─────────┘
         │ /api 代理                  │ HTTP 直连
         └──────────────┬────────────┘
                        ▼
             ┌─────────────────────┐
             │  gym-server :8080   │
             │  Controller →       │
             │  Service → Mapper   │
             └──────┬───────┬──────┘
                    │       │
              ┌─────▼──┐ ┌──▼─────┐
              │ MySQL  │ │ Redis  │
              │gym-user│ │登录态/缓存│
              └────────┘ └────────┘
```

- 管理端接口统一前缀 `/api/admin/**`，请求头 `admin-token` 携带裸 JWT；登录态存 Redis，支持主动失效。
- 小程序端接口统一前缀 `/api/app/**`，请求头 `authorization` 携带裸 JWT；登录态同样存 Redis。
- 课程列表 `/api/app/courses` 与教练列表 `/api/app/coach` 免登录访问。
- 统一响应格式：`{ "code": 1, "msg": "success", "data": ... }`，`code=0` 为业务失败。

## 功能模块

### 管理后台

- 首页概览：会员总数/有效会员/今日预约/今日签到/上架课程统计卡片，ECharts 近 7 天预约趋势折线图与会员类型分布饼图，以及今日排期列表
- 会员管理：分页查询、前台开卡、续费、注销（修改状态，保留历史数据）
- 教练管理：分页查询、新增、修改、离职
- 课程管理：分页查询、新增、修改、下架
- 排期管理：分页查询、单条新建、批量生成一周排期、取消排期（校验教练与场地冲突）
- 预约管理：按日期/课程/手机号/状态分页查询预约，支持直接核销签到
- 签到核销：按日期/手机号查询预约并核销课程签到、会员入场签到、签到记录查询

### 小程序端

- 微信登录（code2session + JWT）、绑定手机号
- 个人资料查看与编辑
- 在线开卡 / 续费（模拟支付）
- 课程页：按日期查看排期、约课、取消预约
- 我的预约：预约记录与取消
- 教练列表
- AI 助手：Spring AI 对接 DeepSeek，支持课程查询工具调用、SSE 流式输出、多会话历史记录

### 后端定时任务

- `NoShowMarkTask`：课程结束后将未签到的预约自动标记为爽约

## 快速开始

### 0. Docker Compose 一键部署（可选）

本地不想逐个装中间件的话，可以直接用 Docker 一键起全套（MySQL、Redis、RabbitMQ、后端、Nginx 管理后台）：

```bash
cp .env.example .env   # 填写数据库密码、JWT 密钥、微信与 DeepSeek 密钥
docker compose up -d --build
```

- 管理后台：`http://localhost`（Nginx 托管并反向代理 `/api`）
- 后端与接口文档：`http://localhost:8080/doc.html`
- MySQL 首次启动自动建库建表并导入课程/排期种子数据，数据持久化在 Docker 卷中

### 1. 环境准备

- JDK 25
- Maven 3.9.x
- MySQL 8.x
- Redis
- RabbitMQ（可用 Docker 启动，带管理界面）
- Node.js 18+（管理后台）
- 微信开发者工具（小程序）

### 2. 初始化数据库

```bash
mysql -uroot -p -e "CREATE DATABASE \`gym-user\` DEFAULT CHARACTER SET utf8mb4;"
mysql -uroot -p gym-user < gym-service/db/gym-user.sql
# 可选：导入课程与排期测试数据
mysql -uroot -p gym-user < gym-service/db/seed-course-schedule.sql
```

> 数据库名 `gym-user` 含连字符，SQL 与 JDBC 配置中必须使用反引号包裹。

启动 RabbitMQ（Docker，管理界面 `http://localhost:15672`，账号密码 `guest / guest`）：

```bash
docker run -d --name gym-rabbitmq -p 5672:5672 -p 15672:15672 rabbitmq:3-management
```

### 3. 配置后端

复制配置模板并按本地环境填写（`application-dev.yaml` 已被 `.gitignore` 忽略，不会提交到仓库）：

```bash
cp gym-service/gym-server/src/main/resources/application-dev.yaml.example \
   gym-service/gym-server/src/main/resources/application-dev.yaml
```

需要配置的项：

- 数据库连接：`spring.datasource.url / username / password`
- Redis：`spring.data.redis.host / port / password`
- RabbitMQ：`spring.rabbitmq.host / port / username / password`
- JWT 密钥：`gym.jwt.secret`（小程序端）与 `gym.admin-jwt.secret`（管理端，需与前者不同）
- 微信小程序：`gym.wx.appid / secret`

### 4. 启动后端

```bash
cd gym-service
mvn clean package -DskipTests
java -jar gym-server/target/gym-server-0.0.1-SNAPSHOT.jar
# 或在 IDEA 中直接运行 GymServerApplication
```

启动后：

- 后端服务：`http://localhost:8080`
- 接口文档（Knife4j）：`http://localhost:8080/doc.html`
- 首次启动且管理员表为空时，会自动创建默认管理员账号：`admin / admin123`（请登录后尽快修改）

### 5. 启动管理后台

```bash
cd gym-admin
npm install
npm run dev
```

浏览器访问 `http://localhost:5173`，使用默认管理员账号登录。开发环境下 Vite 已将 `/api` 代理到 `http://localhost:8080`。

打包部署：

```bash
npm run build   # 产物输出到 gym-admin/dist
```

### 6. 运行小程序

1. 用微信开发者工具导入 `gym-app` 目录。
2. 修改 `gym-app/miniprogram/config/env.ts` 中的 `baseUrl`：
   - 模拟器调试：`http://localhost:8080`
   - 真机预览：改为电脑局域网 IP，例如 `http://192.168.1.10:8080`
3. 在开发者工具中关闭「校验合法域名」（详情 → 本地设置 → 不校验合法域名）。
4. 点击编译即可预览。

## 接口说明

完整接口文档见 Knife4j（`/doc.html`），以下为主要接口概览。

### 管理端接口（`/api/admin/**`）

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/api/admin/auth/login` | 管理员登录 |
| GET | `/api/admin/dashboard/stats` | 首页统计数据 |
| GET | `/api/admin/member/page` | 会员分页查询 |
| GET | `/api/admin/member/{mobile}` | 按手机号查询会员 |
| POST | `/api/admin/member` | 新增会员（开卡） |
| PUT | `/api/admin/member/{id}/renew` | 会员续费 |
| PUT | `/api/admin/member/{mobile}/cancel` | 注销会员 |
| GET | `/api/admin/coach/page` | 教练分页查询 |
| POST | `/api/admin/coach` | 新增教练 |
| PUT | `/api/admin/coach/{id}` | 修改教练 |
| DELETE | `/api/admin/coach/{id}` | 教练离职 |
| GET | `/api/admin/course/page` | 课程分页查询 |
| POST | `/api/admin/course` | 新增课程 |
| PUT | `/api/admin/course/{id}` | 修改课程 |
| DELETE | `/api/admin/course/{id}` | 下架课程 |
| GET | `/api/admin/schedule/page` | 排期分页查询 |
| POST | `/api/admin/schedule` | 新增排期 |
| POST | `/api/admin/schedule/batch` | 批量生成排期 |
| DELETE | `/api/admin/schedule/{id}` | 取消排期 |
| GET | `/api/admin/booking/page` | 预约分页查询 |
| POST | `/api/admin/checkin/booking/{bookingId}` | 课程签到核销 |
| POST | `/api/admin/checkin/entry` | 会员入场签到 |
| GET | `/api/admin/checkin/page` | 签到记录分页查询 |

### 小程序端接口（`/api/app/**`）

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/api/app/auth/login` | 微信登录 |
| GET | `/api/app/member/profile` | 查看个人资料 |
| PUT | `/api/app/member/profile` | 编辑个人资料 |
| POST | `/api/app/member/bind-mobile` | 绑定手机号 |
| POST | `/api/app/member/open-card` | 在线开卡 / 续费（模拟支付） |
| GET | `/api/app/courses` | 按日期查询课程排期（免登录） |
| GET | `/api/app/coach` | 在职教练列表（免登录） |
| POST | `/api/app/booking` | 预约课程 |
| POST | `/api/app/booking/{id}/cancel` | 取消预约 |
| GET | `/api/app/booking` | 我的预约分页查询 |
| GET | `/api/app/booking/booked` | 查询指定日期已预约排期 ID |
| POST | `/api/app/ai/chat` | 发送消息给 AI 助手（同步回复） |
| POST | `/api/app/ai/chat/stream` | 发送消息给 AI 助手（SSE 流式回复） |
| DELETE | `/api/app/ai/memory` | 清空当前会话记忆 |
| GET | `/api/app/ai/sessions` | 历史会话列表 |
| GET | `/api/app/ai/sessions/{sessionId}/messages` | 指定会话的历史消息 |

## 核心设计说明

- **防超卖**：预约通过 `UPDATE ... SET booked_count = booked_count + 1 WHERE id = ? AND booked_count < capacity` 原子扣减名额，并发下不会超卖。
- **取消记录复用**：同一会员同一排期只保留一条预约记录（唯一索引 `uk_member_schedule`），取消后再次预约会复用原记录并显式清空取消信息。
- **软删除/状态保留**：会员注销、教练离职、课程下架、排期取消均只修改状态，不物理删除，保留关联历史数据。
- **统一异常处理**：业务异常抛 `BusinessException`，由 `GlobalExceptionHandler` 统一转为标准 `Result` 响应；业务异常 `warn` 日志，系统异常 `error` 打印堆栈。
- **双端鉴权隔离**：管理端与小程序端使用独立的 JWT 密钥、请求头和拦截器，登录态写入 Redis，重新登录后旧 token 立即失效。
- **免登录列表缓存**：小程序课程排期列表与教练列表接入 Redis 缓存（30 分钟过期），后台修改教练/课程/排期或会员预约/取消时按前缀清理缓存，避免读到旧数据。课程页「已预约场次」按会员+日期缓存 5 分钟，预约/取消/核销/爽约时清理。
- **预约成功异步通知**：预约事务提交后发送消息到 RabbitMQ（`gym.booking.exchange` → `gym.booking.notify.queue`），消费者异步记录通知日志，后续可扩展微信订阅消息；消费失败重试 3 次后进入死信队列 `gym.booking.notify.dlq`。
- **AI 智能助手**：Spring AI 对接 DeepSeek（OpenAI 兼容协议），注册课程查询工具（Function Calling），模型基于真实数据库回答课程类问题；对话通过 `SseEmitter` 流式输出，回复完成后整体落库。
- **AI 会话记忆**：`t_ai_session` / `t_ai_message` 两张表持久化完整对话历史，每轮对话成功后即时追加写库；给模型的短期上下文只缓存最近 20 条到 Redis；会话查询统一 `member_id + session_id` 双条件防越权。
- **定时任务**：课程结束后自动将未签到预约标记为爽约。

## 数据库表

| 表名 | 说明 |
|---|---|
| `t_member` | 会员表（openid、会员卡号、手机号唯一） |
| `t_coach` | 教练表（手机号唯一） |
| `t_course` | 课程表 |
| `t_course_schedule` | 课程排期表 |
| `t_booking` | 课程预约表（`member_id + schedule_id` 唯一） |
| `t_checkin` | 签到记录表 |
| `t_admin_user` | 管理员表 |
| `t_ai_session` | AI 会话表（member_id + session_id） |
| `t_ai_message` | AI 消息流水表（session_id、role、content） |
