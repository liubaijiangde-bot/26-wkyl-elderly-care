# 万科养老管理系统

基于 **若依 (RuoYi-Vue)** 框架开发的养老业务管理系统，采用前后端分离架构。

## 技术栈

| 层级 | 技术 | 版本 |
|------|------|------|
| 后端框架 | Spring Boot | 2.5.15 |
| Java | JDK | 11 |
| ORM | MyBatis + MyBatis-Plus | 3.5.2 |
| 数据库 | MySQL | 8.0 |
| 缓存 | Redis | - |
| 连接池 | Druid | 1.2.23 |
| 前端框架 | Vue 3 (Composition API) | 3.4 |
| 构建工具 | Vite | 5.3 |
| UI 组件 | Element Plus | 2.7 |
| 状态管理 | Pinia | 2.1 |
| API 文档 | Springfox (Swagger) | 3.0 |

## 项目结构

```
26-zhongzhou-elderly-care/
├── backend/zzyl-cp423/               # 后端 Maven 多模块项目
│   ├── zzyl-admin/                  # 启动入口 (Spring Boot)
│   ├── zzyl-common/                 # 通用工具、BaseEntity、SecurityUtils
│   ├── zzyl-framework/              # 安全配置、MyBatis/MyBatis-Plus 配置
│   ├── zzyl-system/                 # 系统管理（用户、角色、菜单、字典）
│   ├── zzyl-quartz/                 # 定时任务
│   ├── zzyl-generator/              # 代码生成器（Velocity 模板已改造）
│   ├── zzyl-oss/                     # 阿里云 OSS 对象存储
│   ├── zzyl-ui/                       # Vue2 管理端（旧版 RuoYi UI）
│   └── zzyl-nursing-platform/       # 护理业务模块 ★
│       └── src/main/java/com/zzyl/nursing/
│           ├── controller/          # NursingProjectController
│           ├── domain/              # NursingProject (MyBatis-Plus 实体)
│           ├── mapper/              # NursingProjectMapper
│           └── service/             # INursingProjectService + impl
├── frontend/zzyl-vue3-cp423/         # Vue3 管理端（若依 Vue3 改造）
│   └── src/
│       ├── api/nursing/             # 护理模块 API (project.js)
│       └── views/nursing/project/   # 护理项目页面 (index.vue)
└── frontend/mp-weixin/               # 微信小程序（UniApp 编译产物）
```

## 环境要求

- **JDK** 11+
- **Node.js** 18+
- **MySQL** 8.0
- **Redis**
- **Maven** 3.6+（可通过 IDEA 内置 Maven 使用）

## 快速开始

### 1. 后端

```bash
cd backend/zzyl-cp423

# IDEA 方式（推荐）：
# 右键 → Maven → Reload All Maven Projects
# 运行 RuoYiApplication.java

# 命令行方式：
mvn install -DskipTests
mvn -pl zzyl-admin spring-boot:run
```

后端默认运行在 `http://localhost:8080`

### 2. 前端

```bash
cd frontend/zzyl-vue3-cp423
npm install
npm run dev
```

前端默认运行在 `http://localhost:80`

### 3. 访问

浏览器打开 `http://localhost`，默认账号 `admin/admin123`
### 4. 微信小程序

```bash
1.后端配置 backend/zzyl-cp423/zzyl-admin/src/main/resources/application.yml：
  wechat.appId 默认为 wx73846546a822c0a6（如使用自己的小程序请替换）；
  wechat.appSecret 不落盘，通过环境变量 WX_APP_SECRET 注入。

2.修改 frontend/mp-weixin/project.config.json
 "appid": "修改成自己的"
```

## 代码生成器改造

已对 `zzyl-generator` 模块的 Velocity 模板进行以下改造：

| 改造项 | 说明 |
|--------|------|
| **Lombok** | 实体类自动生成 `@Data`、`@ToString`，不再手写 getter/setter |
| **MyBatis-Plus** | Mapper 继承 `BaseMapper`，Service 使用 `IService`/`ServiceImpl` |
| **Swagger** | Controller 添加 `@Tag`/`@Operation`，字段添加 `@Schema` |
| **LocalDateTime** | 时间类型从 `Date` 改为 `LocalDateTime` |
| **雪花 ID 精度** | 主键添加 `@JsonFormat(Shape.STRING)` 防止 JS 精度丢失 |

修改的模板文件：
- `vm/java/domain.java.vm`
- `vm/java/mapper.java.vm`
- `vm/java/service.java.vm`
- `vm/java/serviceImpl.java.vm`
- `vm/java/controller.java.vm`
- `vm/java/sub-domain.java.vm`
- `vm/xml/mapper.xml.vm`

同步修改的 Java 配置：
- `GenConstants.java` — `TYPE_DATE = "LocalDateTime"`
- `VelocityUtils.java` — import 改为 `java.time.LocalDateTime`
- `VelocityInitializer.java` — 文件系统加载模板 + 防重复初始化

## 护理项目模块

### 数据库表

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

### 菜单路径

系统工具 → 护理项目（菜单 SQL 在 `ruoyi_gen/projectMenu.sql`）

## AI 智能应用能力

基于 DeepSeek / Dify 大模型，把传统养老业务升级为 **AI 辅助决策**：

### 1. AI 助手（对话 + Agent）
- **Function Calling / Tool Use**：`DeepSeekFunctionCallService` 通过大模型自主决定调用 `query_elder_info`、`query_health_assessment`、`query_device_alert` 等本地工具，工具结果回填后生成自然语言回答（三级降级：Dify → Function Calling → 关键词兜底）
- **SSE 流式输出**：`POST /ai/assistant/chat/stream` 透传 LLM 增量，前端打字机效果
- **会话 Redis 持久化**：`ai:assistant:*` 键，多实例水平扩展、重启不丢

### 2. 报警数据 AI 智能分析（智能床位场景）
- `AiAlertAnalysisService`：批量拉取报警（夜间离床、心率异常等）→ LLM 生成逐条处理建议（优先级/处置动作）→ 回填 `processingResult`，可自动标记已处理
- `POST /ai/alert-analysis/analyze`：批量分析并回填
- `POST /ai/alert-analysis/daily-report`：按天生成 AI 护理日报（报警统计 + 异常摘要 + 干预建议）
- 前端：报警列表页「AI 智能分析」弹窗（`alertData/components/AiAnalyzeDialog.vue`）

### 3. 健康数据分析（AI 健康周报）
- `AiHealthAnalysisService`：基于 `device_data` 时序数据按天聚合（均值/最值/趋势），结合 `health_assessment` 的 `abnormalAnalysis`、`reportSummary`，由 LLM 生成自然语言周报
- `POST /ai/health-report/weekly`：返回图表数据（chartData）+ AI 文案（aiReport），Redis 缓存 6h
- `GET /ai/health-report/functions`：查询设备监测功能
- 前端：`views/nursing/aiHealthReport/index.vue`（ECharts 趋势图 + AI 文案）

### 4. 关键技术点
- `FlexibleLocalDateTimeTypeHandler`：兼容 `device_data.alarm_time` 的 ISO（`2024-07-14T08:00:00`）与标准格式，修复 `SQLDataException`
- 时序查询使用原生 SQL `STR_TO_DATE` 解析字符串时间，不依赖实体类型映射
- API Key 全部走环境变量 `DEEPSEEK_KEY`，不落盘
## 已知修复项

| 问题 | 修复 |
|------|------|
| `maven-compiler-plugin:4.0.0` 不存在 | 改为 `3.13.0` |
| `DataSourceAutoConfiguration` 被排除 | 移除 `exclude` |
| `SqlSessionFactoryBean` 不兼容 MyBatis-Plus | 改用 `MybatisSqlSessionFactoryBean` |
| 审计字段未自动填充 | Controller 手动设置 `createBy/createTime/updateBy/updateTime` |
| JS Long 精度丢失 | 主键 `@JsonFormat(Shape.STRING)` 序列化为字符串 |
| 前端 form 未定义导致页面崩溃 | 改用简单 `ref()` 替代 `toRefs` |
| device_data.alarm_time 为 VARCHAR 存 ISO 字符串，实体 LocalDateTime 读取报 SQLDataException | 新增 FlexibleLocalDateTimeTypeHandler 兼容两种格式 + 原生 SQL STR_TO_DATE 兜底 |
| 字典下拉不显示 | 改用 `useDict` 直接导入 + 设置 200px 宽度 |

## 注意事项

- 推送 Git 时**不要提交真实密钥与服务器 IP**：数据库/Redis 连接、微信 `WX_APP_SECRET`、阿里云 OSS `OSS_ACCESS_KEY_ID/SECRET`、华为云 IoT `HUAWEI_IOT_*`、Dify `DIFY_API_KEY`、DeepSeek `DEEPSEEK_KEY` 均已改为环境变量注入（`${VAR:默认值}` 形式），上传前请确认配置文件中无真实凭据
- 微信小程序 appid 请替换为自己的（`frontend/mp-weixin/project.config.json`）
- IDEA 点击 Run 前先确保 Maven 已编译（否则 `target/classes` 可能缺少配置文件）
- `devtools.restart.enabled` 已设为 `false`（避免与 MyBatis-Plus 类加载器冲突）
