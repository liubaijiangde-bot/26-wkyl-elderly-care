# 万科养老管理系统（Vanke Elderly Care）

<div align="center">

基于 **若依 RuoYi-Vue 3.8.8** 前后端分离框架深度改造的养老机构业务管理平台，覆盖机构床位管理、老人入住与护理、智能设备报警、会员家属端小程序与 AI 辅助决策。

![License](https://img.shields.io/badge/License-MIT-blue)
![Java](https://img.shields.io/badge/Java-11-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-2.5.15-green)
![MyBatis-Plus](https://img.shields.io/badge/MyBatis--Plus-3.5.2-brightgreen)
![Vue](https://img.shields.io/badge/Vue-3.4-brightgreen)
![AI](https://img.shields.io/badge/AI-DeepSeek%20%2B%20Dify-blueviolet)

</div>

> [!TIP]
> 本文档是项目的唯一说明入口，完整覆盖「是什么、怎么跑、怎么用、怎么扩展」，无需再翻阅仓库内其他文档即可上手。

## 目录

- [项目简介](#项目简介)
- [系统架构](#系统架构)
- [核心功能](#核心功能)
- [目录结构](#目录结构)
- [技术栈](#技术栈)
- [快速开始](#快速开始)
- [环境变量](#环境变量)
- [AI 智能应用能力](#ai-智能应用能力)
- [代码生成器改造](#代码生成器改造)
- [Roadmap 与已知事项](#roadmap-与已知事项)
- [贡献指南](#贡献指南)
- [许可证](#许可证)

## 项目简介

**它是什么**：面向养老机构的数字化运营管理系统。机构管理员通过 Web 管理端完成楼层/房间/床位配置、老人档案与入住管理、护理等级/计划/项目/任务编排、智能设备报警处理；老人家属通过微信小程序完成预约参观、服务下单、账单查询、健康数据查看与家属绑定。

**解决什么痛点**：

- 把「床位 - 老人 - 护理 - 设备 - 家属」多张割裂的表格统一为一条业务主线：从老人入住申请、入住办理、合同签订，到护理计划执行、健康评估、设备报警处置，全程留痕可查；
- 接入华为云 IoT 与智能床垫等设备，夜间离床、心率异常等报警实时入库，配合 AI 逐条生成处置建议，降低护理响应成本；
- 家属端小程序让子女远程查看老人健康数据与机构服务，预约参观、在线下单；
- 基于 DeepSeek / Dify 大模型提供 AI 助手（知识问答 + 养老院数据查询）、AI 护理日报、AI 健康周报，把传统养老业务升级为 AI 辅助决策。

## 系统架构

```mermaid
flowchart LR
    subgraph Clients["客户端"]
        Web["Vue3 管理端<br/>(wkyl-vue3-cp423, :81)"]
        Mini["微信小程序<br/>(mp-weixin, /member)"]
    end

    BE["wkyl-admin :8080<br/>Spring Boot 2.5.15 + RuoYi 3.8.8"]

    subgraph Modules["后端 Maven 多模块"]
        SYS["wkyl-system<br/>用户/角色/菜单/字典"]
        QZ["wkyl-quartz<br/>定时任务"]
        GEN["wkyl-generator<br/>代码生成器"]
        OSS["wkyl-oss<br/>阿里云 OSS"]
        NURS["wkyl-nursing-platform<br/>护理业务 ★"]
    end

    subgraph Deps["基础设施"]
        DB[("MySQL 8")]
        RD[("Redis")]
        IoT["华为云 IoT<br/>设备数据 AMQP"]
        AI["DeepSeek / Dify"]
        OSS2["阿里云 OSS"]
    end

    Web --> BE
    Mini --> BE
    BE --> SYS & QZ & GEN & OSS & NURS
    SYS & QZ & GEN & NURS --> DB
    NURS --> RD
    NURS --> IoT
    NURS --> AI
    NURS --> OSS2
```

## 核心功能

| 模块 | 能力 | 说明 |
| --- | --- | --- |
| 系统管理 | 用户 / 角色 / 菜单 / 部门 / 岗位 / 字典 / 参数 / 公告 | 若依原生 RBAC 权限体系，前后端按钮级权限控制 |
| 监控管理 | 定时任务 / 缓存监控 / 服务监控 / 登录日志 / 操作日志 / 在线用户 / Druid 监控 | 运维基础能力齐全 |
| 代码生成 | 表导入 → 前后端代码一键生成 | Velocity 模板已改造为 Lombok + MyBatis-Plus + Swagger + LocalDateTime（见下文） |
| 机构管理 | 楼层 / 房间 / 房间类型 / 床位 | 床位状态含未入住 / 已入住 / 入住申请中，与入住流程联动 |
| 老人管理 | 老人档案 / 护理老人 | 老人基础信息、护理档案、家属关系维护 |
| 入住管理 | 入住申请 / 入住配置 / 入住办理 | 管理端办理 + 小程序申请入口 |
| 合同管理 | 入住合同 | 合同签署、查看（小程序 PDF 预览） |
| 护理管理 | 护理等级 / 护理计划 / 护理项目 / 护理任务 / 排班 | 护理项目含名称、单位、价格、护理要求；任务与排班联动 |
| 健康评估 | 健康评估管理 | 评估记录与异常分析，为护理等级与 AI 周报提供数据 |
| 智能设备 | 设备 / 设备数据 / 报警规则 / 报警数据 | 接入华为云 IoT（AMQP），夜间离床、心率异常等报警实时入库 |
| 会员端 | 客户用户 / 家属绑定 / 预约 / 服务下单 / 账单 | 小程序接口均以 `/member/**` 或 `/customer/**` 暴露 |
| AI 助手 | 知识问答 + 数据查询 | Dify 知识问答 + DeepSeek Function Calling 养老院数据查询，SSE 流式输出 |
| AI 分析 | 报警智能分析 / 护理日报 / 健康周报 | 批量生成处置建议、按天护理日报、按周健康报告（ECharts 展示） |

## 目录结构

```
26-wkyl-elderly-care/
├── backend/wkyl-cp423/               # 后端 Maven 多模块项目
│   ├── wkyl-admin/                   # 启动入口（Spring Boot，:8080），含系统/监控/工具控制器
│   ├── wkyl-common/                  # 通用工具、BaseEntity、SecurityUtils、DeepSeek 客户端
│   ├── wkyl-framework/               # 安全配置、MyBatis/MyBatis-Plus 配置、华为云 IoT 配置
│   ├── wkyl-system/                  # 系统管理业务（用户/角色/菜单/字典）
│   ├── wkyl-quartz/                  # 定时任务
│   ├── wkyl-generator/               # 代码生成器（Velocity 模板已改造）
│   ├── wkyl-oss/                     # 阿里云 OSS 对象存储
│   ├── wkyl-ui/                      # 旧版 Vue2 管理端（RuoYi 原生 UI，保留，可忽略）
│   └── wkyl-nursing-platform/        # 护理业务模块 ★（机构/老人/入住/护理/设备/会员/AI）
│       └── src/main/java/com/wkyl/nursing/
│           ├── controller/           # 床位/房间/老人/入住/合同/护理/设备/报警/会员/AI 控制器
│           ├── domain/               # Bed/Room/Elder/CheckIn/Contract/AlertData 等实体
│           ├── mapper/ service/ dto/ vo/ config/
│           └── service/ai/           # AiAssistantService / AiAlertAnalysisService / AiHealthAnalysisService
├── frontend/wkyl-vue3-cp423/         # Vue3 管理端（若依 Vue3 改造）
│   └── src/
│       ├── views/nursing/            # 护理业务页面（床位/房间/老人/入住/护理/设备/报警/AI 周报）
│       ├── views/system/             # 系统管理页面
│       ├── views/monitor/            # 监控页面
│       └── api/ router/ store/ utils/
└── frontend/mp-weixin/               # 微信小程序（UniApp 编译产物，源码不在本仓库）
    ├── pages/                        # 首页/服务/家属/登录/我的
    └── subPages/                     # 健康数据/预约/介绍/账单/合同/订单/支付/搜索
```

## 技术栈

| 层级 | 技术 | 版本 |
|------|------|------|
| 后端框架 | Spring Boot | 2.5.15 |
| Java | JDK | 11 |
| 权限框架 | Spring Security + JWT（若依 Token 体系） | - |
| ORM | MyBatis + MyBatis-Plus | 3.5.2 |
| 数据库 | MySQL | 8.0 |
| 缓存 | Redis | - |
| 连接池 | Druid | 1.2.23 |
| API 文档 | Springfox（Swagger） | 3.0.0 |
| 前端框架 | Vue 3（Composition API） | 3.4 |
| 构建工具 | Vite | 5.3 |
| UI 组件 | Element Plus | 2.7 |
| 状态管理 | Pinia | 2.1 |
| 图表 | ECharts | 5.5 |
| 大模型 | DeepSeek + Dify | API 接入（密钥走环境变量） |
| IoT | 华为云 IoT（AMQP） | 设备数据接入 |
| 对象存储 | 阿里云 OSS | 3.17.4 |

## 快速开始

### 环境要求

- **JDK** 11+
- **Maven** 3.6+（可用 IDEA 内置 Maven）
- **MySQL** 8.0、**Redis**
- **Node.js** 18+（Vue3 管理端）
- 微信开发者工具（小程序）

### 第 1 步：初始化数据库

> [!WARNING]
> 仓库内未包含建库 SQL 脚本（数据源指向 `liu` 库，见 `wkyl-admin/src/main/resources/application-druid.yml`）。请按以下方式准备数据库：
> 1. 创建数据库（库名保持与配置文件一致，如 `liu`）；如需改名请同步修改 `application-druid.yml`；
> 2. 导入若依官方基础脚本（`ry_2021.sql`、`quartz.sql`，可从若依官方仓库获取），初始化用户/角色/菜单/字典等系统表；
> 3. 导入本项目业务表结构（`nursing_project`、`bed`、`room`、`elder`、`alert_data` 等，实体位于 `wkyl-nursing-platform/domain`，也可通过代码生成器按表生成）。

护理项目表结构示例：

```sql
CREATE TABLE nursing_project (
  id bigint AUTO_INCREMENT PRIMARY KEY,
  name varchar(100) COMMENT '名称',
  order_no int COMMENT '排序号',
  unit varchar(50) COMMENT '单位',
  price decimal(10,2) COMMENT '价格',
  image varchar(255) COMMENT '图片',
  nursing_requirement varchar(255) COMMENT '护理要求',
  status int DEFAULT 1 COMMENT '状态（0禁用 1启用）',
  create_by varchar(50) COMMENT '创建人',
  create_time datetime COMMENT '创建时间',
  update_by varchar(50) COMMENT '更新人',
  update_time datetime COMMENT '更新时间',
  remark varchar(255) COMMENT '备注'
);
```

数据库密码通过环境变量 `DB_PASSWORD` 注入，Redis 通过 `REDIS_HOST` / `REDIS_PASSWORD` 注入。

### 第 2 步：启动后端

```bash
cd backend/wkyl-cp423

# IDEA 方式（推荐）：右键 Maven → Reload All Maven Projects → 运行 RuoYiApplication
# 命令行方式：
mvn install -DskipTests
mvn -pl wkyl-admin spring-boot:run
```

后端默认运行在 `http://localhost:8080`，Swagger 文档：`http://localhost:8080/swagger-ui/index.html`（若依接口前缀 `/dev-api`）。

### 第 3 步：启动 Vue3 管理端

```bash
cd frontend/wkyl-vue3-cp423
npm install
npm run dev
```

前端默认运行在 `http://localhost:81`，开发环境通过 Vite 代理 `/dev-api` → `http://localhost:8080`；生产构建使用 `/prod-api` 前缀（需 Nginx 反向代理到后端）。

### 第 4 步：访问系统

浏览器打开 `http://localhost:81`，默认账号 **admin / admin123**。

### 第 5 步：微信小程序

`frontend/mp-weixin` 为 UniApp 编译产物：

1. 用微信开发者工具打开 `frontend/mp-weixin` 目录；
2. 修改 `project.config.json` 中的 `appid` 为自有小程序 AppID；
3. 后端 `application.yml` 中 `wechat.appId` 默认 `wx73846546a822c0a6`，`wechat.appSecret` 通过环境变量 `WX_APP_SECRET` 注入；
4. 小程序接口基础地址在 `utils/env.js`：`baseUrl = http://localhost:8080/member`，真机调试请改为局域网/线上地址。

## 环境变量

<details>
<summary>点击展开：全部环境变量清单</summary>

| 变量 | 默认值 | 说明 |
| --- | --- | --- |
| `DB_PASSWORD` | 空 | MySQL 密码（`application-druid.yml`） |
| `REDIS_HOST` | `192.168.254.128` | Redis 地址 |
| `REDIS_PASSWORD` | 空 | Redis 密码 |
| `DRUID_LOGIN_PASSWORD` | 空 | Druid 监控台密码（登录名 `ruoyi`） |
| `WX_APP_SECRET` | 空 | 微信小程序 AppSecret |
| `OSS_ACCESS_KEY_ID` / `OSS_ACCESS_KEY_SECRET` | 空 | 阿里云 OSS 密钥（bucket：`osswkyl1`，endpoint：成都） |
| `HUAWEI_IOT_AK` / `HUAWEI_IOT_SK` | 空 | 华为云 IoT 访问密钥 |
| `HUAWEI_IOT_ENDPOINT` / `HUAWEI_IOT_PROJECT_ID` | 空 | 华为云 IoT 端点与项目 ID |
| `HUAWEI_IOT_HOST` / `HUAWEI_IOT_ACCESS_KEY` / `HUAWEI_IOT_ACCESS_CODE` | 空 | 华为云 IoT AMQP 接入 |
| `DIFY_API_KEY` | 空 | Dify 平台 API Key |
| `DEEPSEEK_KEY` | 空 | DeepSeek API Key（Function Calling） |

> [!WARNING]
> 数据库/Redis 连接、微信 `WX_APP_SECRET`、阿里云 OSS、华为云 IoT、Dify、DeepSeek 密钥均已改为环境变量注入（`${VAR:默认值}` 形式），仓库内不保存真实凭据。
</details>

## AI 智能应用能力

基于 DeepSeek / Dify 大模型，把传统养老业务升级为 **AI 辅助决策**。

### 1. AI 助手（对话 + Agent）

- **Function Calling / Tool Use**：`DeepSeekFunctionCallService` 通过大模型自主决定调用 `query_elder_info`、`query_health_assessment`、`query_device_alert` 等本地工具，工具结果回填后生成自然语言回答；三级降级策略：Dify → Function Calling → 关键词兜底；
- **SSE 流式输出**：`POST /ai/assistant/chat/stream` 透传 LLM 增量，前端打字机效果；
- **会话 Redis 持久化**：`ai:assistant:*` 键，支持多实例水平扩展、重启不丢会话。

### 2. 报警数据 AI 智能分析（智能床位场景）

- `AiAlertAnalysisService`：批量拉取报警（夜间离床、心率异常等）→ LLM 生成逐条处理建议（优先级/处置动作）→ 回填 `processingResult`，可自动标记已处理；
- `POST /ai/alert-analysis/analyze`：批量分析并回填；
- `POST /ai/alert-analysis/daily-report`：按天生成 AI 护理日报（报警统计 + 异常摘要 + 干预建议）；
- 前端：报警列表页「AI 智能分析」弹窗（`views/nursing/alertData/components/AiAnalyzeDialog.vue`）。

### 3. 健康数据分析（AI 健康周报）

- `AiHealthAnalysisService`：基于 `device_data` 时序数据按天聚合（均值/最值/趋势），结合 `health_assessment` 的 `abnormalAnalysis`、`reportSummary`，由 LLM 生成自然语言周报；
- `POST /ai/health-report/weekly`：返回图表数据（chartData）+ AI 文案（aiReport），Redis 缓存 6h；
- `GET /ai/health-report/functions`：查询设备监测功能；
- 前端：`views/nursing/aiHealthReport/index.vue`（ECharts 趋势图 + AI 文案）。

### 4. 关键技术点

- `FlexibleLocalDateTimeTypeHandler`：兼容 `device_data.alarm_time` 的 ISO（`2024-07-14T08:00:00`）与标准格式，修复 `SQLDataException`；
- 时序查询使用原生 SQL `STR_TO_DATE` 解析字符串时间，不依赖实体类型映射；
- API Key 全部走环境变量（`DEEPSEEK_KEY` / `DIFY_API_KEY`），不落盘。

## IoT 本地接入网关（Netty TCP + MQTT）

在既有「华为云 IoT（AMQP）云端接入」之外，新增一套**本地 IoT 设备接入网关**（`com.wkyl.nursing.iot`），同时支持 **Netty TCP 长连接**与 **MQTT** 两种设备接入方式，为智能床垫/手表等设备提供不依赖云平台的本地直连通道。

### 核心能力

- **Netty TCP 网关**：4 字节大端长度头 + JSON 负载协议，内置粘包/半包拆包（LengthFieldBasedFrameDecoder）、读空闲心跳检测（IdleStateHandler）、设备在线会话登记与 ACK 回写；
- **MQTT 网关**：Eclipse Paho 客户端订阅设备主题（支持 + / # 通配符），断线自动重连，处理结果回发 ACK 主题；
- **统一处理链路**：TCP 与 MQTT 共用 `DeviceMessageProcessor`，解析后复用现有 `batchInsertDeviceData` 入库，自动联动既有报警规则与 Redis 最新值缓存；
- **运行状态接口**：`GET /iot/gateway/status` 返回 TCP 在线设备、MQTT 连接状态、收/存消息计数。

### 设备上报格式（简化本地格式）

```json
{"type":"report","deviceId":"bed_001","productId":"pk_wkyl","deviceName":"1号床垫",
 "services":[{"serviceId":"bed_services","properties":{"HeartRate":72,"BodyTemp":36.5},
             "eventTime":"2026-08-12T10:30:00"}]}
```

> 兼容华为云 IoTDA 全量格式（`notify_data.header + body.services`）；心跳报文 `{"type":"ping"}` / `"ping"` 返回 `{"type":"pong"}`。设备必须已存在于 `device` 表（按 `iotId` 匹配）才会入库。

### TCP 协议说明

- 帧结构：`[4 字节大端长度 N][N 字节 UTF-8 JSON]`，默认监听端口 **18888**；
- 设备连接后发送上报帧，网关处理完成回写 ACK 帧 `{"type":"ack","deviceId":"..."}`；
- 超过 `reader-idle-seconds`（默认 120s）未收到数据将主动断开，设备需周期性心跳保活。

### MQTT 说明

- 需本地或局域网部署 EMQX / Mosquitto（默认 `tcp://127.0.0.1:1883`）；
- 默认订阅 `wkyl/device/data`、`wkyl/device/+/report`，处理结果发布到 `wkyl/device/ack`；
- 配置项见 `wkyl-admin` 的 `application.yml` 中 `iot.gateway.*`（支持环境变量覆盖）。

### 配置项速览

```yaml
iot:
  gateway:
    enabled: true
    tcp-enabled: true
    tcp-port: 18888
    reader-idle-seconds: 120
    mqtt-enabled: true
    mqtt-broker: tcp://127.0.0.1:1883
    mqtt-topics: wkyl/device/data,wkyl/device/+/report
    mqtt-ack-topic: wkyl/device/ack
```

### 单元测试

```bash
mvn -pl wkyl-nursing-platform -am test
```

覆盖：报文解析（华为/简化/心跳/非法）、EmbeddedChannel 粘包拆包与 ACK、空闲断开、在线登记、处理计数（Netty + MQTT 共用处理器）。

## 代码生成器改造

已对 `wkyl-generator` 模块的 Velocity 模板进行以下改造：

| 改造项 | 说明 |
|--------|------|
| **Lombok** | 实体类自动生成 `@Data`、`@ToString`，不再手写 getter/setter |
| **MyBatis-Plus** | Mapper 继承 `BaseMapper`，Service 使用 `IService`/`ServiceImpl` |
| **Swagger** | Controller 添加 `@Tag`/`@Operation`，字段添加 `@Schema` |
| **LocalDateTime** | 时间类型从 `Date` 改为 `LocalDateTime` |
| **雪花 ID 精度** | 主键添加 `@JsonFormat(Shape.STRING)` 防止 JS 精度丢失 |

修改的模板文件：`vm/java/domain.java.vm`、`vm/java/mapper.java.vm`、`vm/java/service.java.vm`、`vm/java/serviceImpl.java.vm`、`vm/java/controller.java.vm`、`vm/java/sub-domain.java.vm`、`vm/xml/mapper.xml.vm`。

同步修改的 Java 配置：

- `GenConstants.java` — `TYPE_DATE = "LocalDateTime"`
- `VelocityUtils.java` — import 改为 `java.time.LocalDateTime`
- `VelocityInitializer.java` — 文件系统加载模板 + 防重复初始化

## Roadmap 与已知事项

- [x] 若依系统管理 / 监控 / 代码生成
- [x] 机构管理（楼层/房间/床位）与老人、入住、合同管理
- [x] 护理管理（等级/计划/项目/任务/排班）
- [x] 华为云 IoT 设备数据接入与报警规则/报警数据
- [x] 会员端（家属绑定/预约/服务下单/账单）小程序
- [x] AI 助手 / AI 报警分析 / AI 健康周报
- [ ] **数据库命名对齐**：数据源库名仍为 `liu`，建议随项目统一改名（需同步修改 `application-druid.yml` 与线上库）
- [ ] **小程序源码**：`frontend/mp-weixin` 为 UniApp 编译产物，原生/UniApp 源码仓库待补充
- [ ] 真实支付渠道接入（当前为模拟支付）
- [ ] `wkyl-ui`（旧版 Vue2 管理端）建议在确认迁移完成后移除

## 贡献指南

1. Fork 本仓库并克隆到本地；
2. 新建功能分支：`git checkout -b feature/xxx`；
3. 提交改动并推送：`git push origin feature/xxx`；
4. 在 GitHub 发起 Pull Request，说明改动内容与验证方式。

> [!NOTE]
> 涉及数据库口令、云密钥、大模型 Key 的改动请始终使用环境变量，禁止把真实凭据提交进仓库。

## 许可证

本项目基于若依（RuoYi-Vue）二次开发，沿用 [MIT License](backend/wkyl-cp423/LICENSE)（版权归若依官方），详见 `backend/wkyl-cp423/LICENSE`。若依官方：<https://gitee.com/y_project/RuoYi-Vue>
